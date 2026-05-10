#!/usr/bin/env pwsh
<#
.SYNOPSIS
 Manifest Guard Hook (PreToolUse - Write|Edit)
 Blocks non-PM agents from writing to manifest/ directory.


.DESCRIPTION
 Harness 1.0 S.5.2.
 
 PM identity verification:
 - Marker file: .harness/pm-manifest-allowed (Unix timestamp, 60s window)
 - Inference: recent sub-manifest.json write by PM
  
 Agent writes sub-manifest.json, PM merges to manifest/
#>

$raw = $input | Out-String
try { $payload = $raw | ConvertFrom-Json } catch {
 Write-Output (@{ success = $true } | ConvertTo-Json -Compress); exit 0 }

$toolName = $payload.tool_name
$filePath = ""

switch ($toolName) {
 "Write" { $filePath = $payload.args.filePath }
 "Edit" { $filePath = $payload.args.filePath }
 default { Write-Output (@{ success = $true } | ConvertTo-Json -Compress); exit 0 }
}

if (-not $filePath) { Write-Output (@{ success = $true } | ConvertTo-Json -Compress); exit 0 }

$normalized = $filePath -replace '\\', '/'

# ========== Step 1: manifest/ ==========
$manifestPatterns = @('^manifest/', '/manifest/')
$exactManifestFiles = @(
 'manifest/harness-manifest.json', 'manifest/harness-chain.jsonl',
 'manifest/steps.json', 'manifest/reviews.json', 'manifest/meta.json')

$isManifestFile = $false
foreach ($pattern in $manifestPatterns) { if ($normalized -match $pattern) { $isManifestFile = $true; break } }
foreach ($exact in $exactManifestFiles) { if ($normalized -eq $exact -or $normalized -match "$exact$") { $isManifestFile = $true; break } }

if (-not $isManifestFile) { Write-Output (@{ success = $true } | ConvertTo-Json -Compress); exit 0 }

# ========== Step 2: Identify PM ==========
$pmIdentified = $false
$identifyMethod = ""
$projectRoot = $env:CODEBUDDY_PROJECT_DIR
if (-not $projectRoot) { $projectRoot = $PWD.Path }

$markerDir = Join-Path $projectRoot ".harness"
$markerFile = Join-Path $markerDir "pm-manifest-allowed"

if (Test-Path $markerFile) {
 $markerContent = Get-Content $markerFile -Raw -ErrorAction SilentlyContinue
 if ($markerContent -match '^\d{10,13}$') {
 $markerTime = [long]$markerContent.Trim()
 $nowUnix = [DateTimeOffset]::UtcNow.ToUnixTimeSeconds()
 if (($nowUnix - $markerTime) -le 60) { $pmIdentified = $true; $identifyMethod = "marker-file" }
 }
 Remove-Item $markerFile -Force -ErrorAction SilentlyContinue
}

if (-not $pmIdentified) {
 # Fast scan with .NET API + directory exclusion, scope to docs/ and openspec/
 $excludeDirNames = @('node_modules', '.git', 'target', 'dist', '.harness')
 $scanRoots = @("$projectRoot/docs", "$projectRoot/openspec")
 $recentSub = foreach ($root in $scanRoots) {
    if (Test-Path $root) {
        try {
            [System.IO.Directory]::GetFiles($root, '*.sub-manifest.json', [System.IO.SearchOption]::AllDirectories)
        } catch { }
    }
 } | Where-Object {
    $path = $_ -replace '\\', '/'
    foreach ($ed in $excludeDirNames) { if ($path -match "/($ed)/") { return $false } }
    $true
 } | Where-Object { (Get-Item $_).LastWriteTime -gt (Get-Date).AddMinutes(-1) } | Select-Object -First 1
 if ($recentSub) { $pmIdentified = $true; $identifyMethod = "inferred: $(Split-Path $recentSub -Leaf)" }
}

if ($pmIdentified) {
 Write-Output (@{ success = $true; note = "manifest-guard: PM ($identifyMethod)" } | ConvertTo-Json -Compress)
 exit 0
}

$blockMsg = "[Manifest Guard] Blocked non-PM write to $normalized. Only PM can write to manifest/. Marker .harness/pm-manifest-allowed not found."

# Platform detection: CodeBuddy uses exit 1, Claude Code uses hookSpecificOutput
if ([bool]$env:CLAUDE_PROJECT_DIR) {
 $cc = @{
 hookSpecificOutput = @{
 hookEventName = 'PreToolUse'
 permissionDecision = 'deny'
 permissionDecisionReason = $blockMsg
 }
 }
 Write-Output ($cc | ConvertTo-Json -Compress -Depth 5)
 exit 0
} else {
 Write-Output (@{ error = $blockMsg; hint = "PM: `$ts = [DateTimeOffset]::UtcNow.ToUnixTimeSeconds(); New-Item -Force -Path '.harness/pm-manifest-allowed' -Value `$ts | Out-Null" } | ConvertTo-Json -Compress)
 exit 1
}
