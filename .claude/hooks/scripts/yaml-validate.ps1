#!/usr/bin/env pwsh
<#
.SYNOPSIS
 YAML Validation Hook (PostToolUse - Write|Edit)
 Validates that .md files have correct Harness YAML front matter headers.

 Harness 1.0 Spec: YAML header format enforcement

 v2 (2026-06-18):
 - Platform detection: Claude Code uses tool_name / tool_input.file_path; CodeBuddy uses tool / args.filePath.
 - Non-blocking: Uses Hook warn mode, Claude Code shows via systemMessage.
#>

# ========== Platform-aware output ==========
function Write-HookDecision {
 param(
 [ValidateSet('allow', 'warn')] [string]$Decision,
 [string[]]$Messages = @()
 )
 $cc = [bool]$env:CLAUDE_PROJECT_DIR
 if ($Decision -eq 'allow' -or $Messages.Count -eq 0) {
 if ($cc) { Write-Output (@{ continue = $true } | ConvertTo-Json -Compress) }
 else { Write-Output (@{ success = $true } | ConvertTo-Json -Compress) }
 exit 0
 }
 # warn
 if ($cc) {
 Write-Output (@{ continue = $true; systemMessage = ($Messages -join "`n") } | ConvertTo-Json -Compress -Depth 5)
 } else {
 Write-Output (@{ success = $true; warnings = $Messages } | ConvertTo-Json -Compress -Depth 5)
 }
 exit 0
}

$raw = $input | Out-String
try {
 $payload = $raw | ConvertFrom-Json
} catch {
 Write-HookDecision -Decision 'allow'
}

$toolName = $payload.tool_name
if (-not $toolName) { $toolName = $payload.tool }

if ($toolName -ne 'Write' -and $toolName -ne 'Edit') {
 Write-HookDecision -Decision 'allow'
}

# Platform detection: Claude Code uses tool_input.file_path, CodeBuddy uses args.filePath
$filePath = $payload.tool_input.file_path
if (-not $filePath) { $filePath = $payload.args.filePath }

if (-not $filePath -or $filePath -notmatch '\.md$') {
 Write-HookDecision -Decision 'allow'
}

# Read file content
$content = Get-Content $filePath -Raw -ErrorAction SilentlyContinue
if (-not $content) {
 Write-HookDecision -Decision 'allow'
}

$normalized = $filePath -replace '\\', '/'
$warnings = @()

# ========== Pure static documents (no YAML header allowed) ==========
$pureStaticPatterns = @(
 'docs/requirement/prd\.md$',
 'docs/requirement/test-cases\.md$',
 'openspec/.*/proposal\.md$',
 'docs/report\.md$',
 'docs/requirement/original-req/.*\.md$'
)

$isPureStatic = $false
foreach ($pattern in $pureStaticPatterns) {
 if ($normalized -match $pattern) {
 $isPureStatic = $true
 break
 }
}

if ($isPureStatic) {
 # Pure static: should NOT have YAML header
 if ($content -match '^---\s*\n') {
 $warnings += "[$normalized] Pure static document should not have YAML front matter header."
 }
 if ($warnings.Count -gt 0) { Write-HookDecision -Decision 'warn' -Messages $warnings }
 Write-HookDecision -Decision 'allow'
}

# ========== YAML header validation ==========
if ($content -match '(?s)^---\s*\n(.*?)\n---') {
 $yamlContent = $matches[1]
 
 # 1. Check doc_id field
 if ($yamlContent -notmatch 'doc_id:\s*"([^"]*)"') {
 $warnings += "[$normalized] YAML missing required field: doc_id"
 }
 
 # 2. Check status field
 if ($yamlContent -notmatch 'status:\s*"([^"]*)"') {
 $warnings += "[$normalized] YAML missing required field: status"
 } else {
 $statusValue = $matches[1]
 $validStatuses = @(
 'writing', 'reviewing', 'confirmed',  # prd/draft
 'drafting', 'approved',               # design / boundaries
 'pending', 'in_progress', 'completed', 'blocked',  # step
 'new', 'fixed', 'closed'              # review
 )
 if ($statusValue -notin $validStatuses) {
 $warnings += "[$normalized] Invalid status '$statusValue'. Valid: $($validStatuses -join ', ')"
 }
 }
 
 # 3. Check version (must be integer)
 if ($yamlContent -match 'version:\s*"?([^"\n]*)"?') {
 $versionValue = $matches[1].Trim()
 if ($versionValue -notmatch '^\d+$') {
 $warnings += "[$normalized] Version must be an integer, got: $versionValue"
 }
 }
 
 # 4. Document-specific field checks
 # tasks.md
 if ($normalized -match 'tasks\.md$') {
 if ($yamlContent -notmatch 'task_id:') {
 $warnings += "[$normalized] tasks.md YAML missing task_id field"
 }
 }
 
 # step documents
 if ($normalized -match 'docs/steps/') {
 if ($yamlContent -notmatch 'scope:') {
 $warnings += "[$normalized] step YAML missing scope field"
 }
 if ($yamlContent -notmatch 'todo_list:') {
 $warnings += "[$normalized] step YAML missing todo_list field"
 }
 if ($yamlContent -notmatch 'checkpoint:') {
 $warnings += "[$normalized] step YAML missing checkpoint field"
 }
 }
 
 # review documents
 if ($normalized -match 'docs/review/') {
 if ($yamlContent -notmatch 'review_status:') {
 $warnings += "[$normalized] review YAML missing review_status field"
 }
 if ($yamlContent -notmatch 'reviewed_files:') {
 $warnings += "[$normalized] review YAML missing reviewed_files field"
 }
 if ($yamlContent -notmatch 'issues:') {
 $warnings += "[$normalized] review YAML missing issues field"
 }
 }
} else {
 # No YAML header found
 $semiStaticPatterns = @(
 'docs/requirement/prd-demo\.md$',
 'openspec/.*/design\.md$',
 'openspec/.*/boundaries\.md$',
 'docs/steps/.*\.md$',
 'docs/review/.*\.md$'
 )
 
 $requiresYaml = $false
 foreach ($pattern in $semiStaticPatterns) {
 if ($normalized -match $pattern) {
 $requiresYaml = $true
 break
 }
 }
 
 if ($requiresYaml) {
 $warnings += "[$normalized] Harness-managed document missing required YAML header."
 }
}

if ($warnings.Count -gt 0) { Write-HookDecision -Decision 'warn' -Messages $warnings }
Write-HookDecision -Decision 'allow'
