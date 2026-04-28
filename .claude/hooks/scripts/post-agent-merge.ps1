#!/usr/bin/env pwsh
<#
.SYNOPSIS
 post-agent-merge -- PM Assistant:Agent Hint merge
 Solve PM forgetting to run merge under high cognitive load

.DESCRIPTION
 Scan new .sub-manifest.json → List pending merge items → Optional auto-merge
 Should run after each Agent returns, before PM enters next dispatch

.EXAMPLE
 .\post-agent-merge.ps1
 .\post-agent-merge.ps1 -AutoMerge
#>
param(
 [string]$ProjectRoot = $PWD.Path,
 [switch]$AutoMerge
)

$ErrorActionPreference = "Continue"
$mergeScript = Join-Path $ProjectRoot "hooks\scripts\merge-submanifest.ps1"

Write-Host "`n=== Post-Agent Merge Check ===" -ForegroundColor Cyan

$subFiles = Get-ChildItem -Path $ProjectRoot -Recurse -Filter "*.sub-manifest.json" -ErrorAction SilentlyContinue |
 Where-Object { $_.FullName -notmatch '\\(node_modules|\.git|archive)\\' }

if (-not $subFiles) {
 Write-Host " ✅ No pending sub-manifests" -ForegroundColor Green
 exit 0
}

Write-Host " ⚠ Found $($subFiles.Count) pending sub-manifest(s):`n" -ForegroundColor Yellow

$pending = @()
foreach ($sf in $subFiles) {
 $docId = $sf.FullName.Replace("$ProjectRoot\", '').Replace('\', '/') -replace '\.sub-manifest\.json$', ''
 $pending += $docId
 $type = "unknown"
 if ($docId -match 'steps/') { $type = "Step" }
 elseif ($docId -match 'review/') { $type = "Review" }
 elseif ($docId -match 'requirement/') { $type = "PRD" }
 elseif ($docId -match 'openspec/') { $type = "Arch" }
 Write-Host " [$type] $docId" -ForegroundColor DarkGray
}

if ($AutoMerge) {
 Write-Host "`n [AutoMerge] Batch merging..." -ForegroundColor Yellow
 $ok = 0; $fail = 0
 foreach ($docId in $pending) {
 try {
 & $mergeScript -DocId $docId -ProjectRoot $ProjectRoot *>$null
 # Note: $LASTEXITCODE unreliable with PowerShell & call,
 # check side-effect: merge success = sub-manifest deleted
 $subFile = Join-Path $ProjectRoot "$DocId.sub-manifest.json"
 if (-not (Test-Path $subFile)) { $ok++ } else { $fail++ }
 } catch { $fail++ }
 }
 Write-Host " ✅ Done: $ok / $($pending.Count) | Failed: $fail" -ForegroundColor $(if ($fail -eq 0) { "Green" } else { "Red" })
} else {
 Write-Host "`n 💡 Merging:" -ForegroundColor Yellow
 foreach ($docId in $pending) {
 Write-Host " pwsh -File `"hooks\scripts\merge-submanifest.ps1`" -DocId '$docId'" -ForegroundColor DarkGray
 }
 Write-Host "`n 💡 Or merge all at once: pwsh -File `"hooks\scripts\harness-archive.ps1`" -Mode fixup" -ForegroundColor Yellow
 
 # Non-zero exit to alert PM
 exit 2
}
