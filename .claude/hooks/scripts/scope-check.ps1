#!/usr/bin/env pwsh
<#
.SYNOPSIS
 Scope Hook (PostToolUse - Write|Edit)
 Enforces step-level file write scope: each step can only write to its allowed directories.

 Note: This Hook validates file writes against step definitions.
 Git diff-based scope enforcement is handled by PM merge_sub_manifest workflow.

.DESCRIPTION
 v2 (2026-06-18):
 - Platform detection: Claude Code uses tool_input.file_path, CodeBuddy uses args.filePath.
 - PostToolUse block: returns {"decision":"block","reason":...} exit 0
   (exit 1 causes Claude Code to show generic error).

 Harness 1.0 S.2.5
#>

param(
 [switch]$QuickCheck
)

# ========== Platform-aware output ==========
function Write-HookDecision {
 param(
 [ValidateSet('allow', 'warn', 'block')] [string]$Decision,
 [string]$Message = "",
 [string]$Event = ""
 )
 $cc = [bool]$env:CLAUDE_PROJECT_DIR
 switch ($Decision) {
 'allow' {
 if ($cc) { Write-Output (@{ continue = $true } | ConvertTo-Json -Compress) }
 else { Write-Output (@{ success = $true } | ConvertTo-Json -Compress) }
 exit 0
 }
 'warn' {
 if ($cc) {
 $o = @{ continue = $true }; if ($Message) { $o.systemMessage = $Message }
 } else {
 $o = @{ success = $true }; if ($Message) { $o.warnings = @($Message) }
 }
 Write-Output ($o | ConvertTo-Json -Compress -Depth 5); exit 0
 }
 'block' {
 if ($cc) {
 if ($Event -eq 'PreToolUse') {
 $o = @{ hookSpecificOutput = @{ hookEventName = 'PreToolUse'; permissionDecision = 'deny'; permissionDecisionReason = $Message } }
 } else {
 $o = @{ decision = 'block'; reason = $Message }
 }
 Write-Output ($o | ConvertTo-Json -Compress -Depth 5); exit 0
 } else {
 Write-Output (@{ success = $false; error = $Message } | ConvertTo-Json -Compress); exit 1
 }
 }
 }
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

if (-not $filePath) {
 Write-HookDecision -Decision 'allow'
}

$normalized = $filePath -replace '\\', '/'

# ========== Unrestricted directories ==========
# These directories bypass scope enforcement (Harness infrastructure)
$unrestrictedDirs = @(
 '.claude/',
 'manifest/',
 'docs/requirement/',
 'docs/report',
 '.git/'
)
foreach ($dir in $unrestrictedDirs) {
 if ($normalized -match "^.*$([regex]::Escape($dir))") {
 Write-HookDecision -Decision 'allow'
 }
}

# ========== Globally forbidden directories ==========
$globalForbiddenDirs = @(
 'openspec/specs/',
 'openspec/changes/archive/',
 'node_modules/',
 '.git/'
)
foreach ($dir in $globalForbiddenDirs) {
 if ($normalized -match "$([regex]::Escape($dir))") {
 Write-HookDecision -Decision 'block' -Event 'PostToolUse' -Message "[Scope Block] Cannot write to $filePath (forbidden dir: $dir)`nThis is a Harness protected directory, scope enforcement in effect."
 }
}

# ========== Step-level scope enforcement ==========
$projectRoot = $env:CLAUDE_PROJECT_DIR
if (-not $projectRoot) {
 $projectRoot = $PWD.Path
}

$stepsDir = Join-Path $projectRoot "docs/steps"
$stepFiles = @()
if (Test-Path $stepsDir) {
 $stepFiles = Get-ChildItem $stepsDir -Filter "*.md" -File | Select-Object -First 20
}

foreach ($stepFile in $stepFiles) {
 $stepContent = Get-Content $stepFile.FullName -Raw -ErrorAction SilentlyContinue
 if (-not $stepContent) { continue }

 if ($stepContent -match '(?s)^---\s*\n(.*?)\n---') {
 $yamlContent = $matches[1]
 $allowedDirsPattern = '(?s)allowed_dirs:\s*\n((?:\s*-\s*"[^"]*"\s*\n?)*)'

 if ($yamlContent -match $allowedDirsPattern) {
 $dirsBlock = $matches[1]
 $allowedDirs = [regex]::Matches($dirsBlock, '"([^"]*)"') | ForEach-Object { $_.Groups[1].Value }

 $isAllowed = $false
 foreach ($dir in $allowedDirs) {
 $dirPattern = $dir -replace '\\', '/'
 if ($normalized -match "$([regex]::Escape($dirPattern))") {
 $isAllowed = $true
 break
 }
 }

 if (-not $isAllowed) {
 Write-HookDecision -Decision 'warn' -Message "[Scope Warning] $normalized outside step allowed_dirs (allowed: $($allowedDirs -join ', ')). Check step scope definition or ask PM to adjust scope-hook settings."
 }

 break
 }
 }
}

# No active step scope definition found, allow
Write-HookDecision -Decision 'allow'
