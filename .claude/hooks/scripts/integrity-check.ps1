#!/usr/bin/env pwsh
<#
.SYNOPSIS
 integrity-check -- Harness Flow integrity scanner
 Scan entire project for time-missing / submanifest-unmerged / archive-state anomalies

.DESCRIPTION
 Use current project error site as validation target.
 This script is for demo: protect error site, output detailed report without auto-fix.

.EXAMPLE
 .\integrity-check.ps1 -ProjectRoot "d:\workspace\my-project" -OutputReport "docs\integrity-report.md"
#>
param(
 [string]$ProjectRoot = $PWD.Path,
 [string]$OutputReport = $null,
 [switch]$Verbose
)

$ErrorActionPreference = "Continue"

$issues = @()
$stats = @{ total = 0; time_missing = 0; submanifest_unmerged = 0; archive_missing = 0; chain_empty = 0; yaml_incomplete = 0 }

function Add-Issue { param($severity, $category, $location, $detail)
 $stats.total++
 if ($category -eq "time_missing") { $stats.time_missing++ }
 if ($category -eq "submanifest_unmerged") { $stats.submanifest_unmerged++ }
 if ($category -eq "archive_missing") { $stats.archive_missing++ }
 if ($category -eq "chain_empty") { $stats.chain_empty++ }
 if ($category -eq "yaml_incomplete") { $stats.yaml_incomplete++ }
 
 $issues += [PSCustomObject]@{
 severity = $severity
 category = $category
 location = $location
 detail = $detail
 }
}

Write-Host "`n=== Harness Integrity Scanner ===" -ForegroundColor Cyan
Write-Host "Project: $ProjectRoot"
Write-Host "Mode: Report Only (Do not modify any files)`n"

# ====== 1. Scan Step YAML time fields ======
Write-Host "[1/6] Step YAML time fields" -ForegroundColor Cyan
$stepFiles = foreach ($root in @("$ProjectRoot/docs", "$ProjectRoot/openspec")) {
    if (Test-Path $root) {
        try { [System.IO.Directory]::GetFiles($root, 'step-*.md', [System.IO.SearchOption]::AllDirectories) } catch { }
    }
} | Where-Object { $_ -replace '\\', '/' -notmatch '/(node_modules|\.git|target|dist|\.harness)/' }

$stepCount = 0; $stepTimeMissing = 0
foreach ($f in $stepFiles) {
 $stepCount++
 $yaml = Get-Content $f -Raw
 $hasCreatedAt = $yaml -match '(?m)^\s{2}created_at:'
 $hasUpdatedAt = $yaml -match '(?m)^\s{2}updated_at:'
 $hasCompletedAt = $yaml -match '(?m)^\s{2}completed_at:'

 $relPath = $f.Replace($ProjectRoot, '.').Replace('\', '/')
 
 if (-not $hasCreatedAt) {
 Add-Issue "ERROR" "time_missing" $relPath "Missing created_at field"
 $stepTimeMissing++
 }
 if (-not $hasUpdatedAt) {
 Add-Issue "ERROR" "time_missing" $relPath "Missing updated_at field"
 $stepTimeMissing++
 }
 if ($Verbose) { Write-Host " $relPath : created=$hasCreatedAt updated=$hasUpdatedAt" -ForegroundColor DarkGray }
}
Write-Host " Step Total: $stepCount | missing time: $stepTimeMissing field(s)" -ForegroundColor $(if ($stepTimeMissing -gt 0) { "Red" } else { "Green" })

# ====== 2. Review YAML time fields ======
Write-Host "`n[2/6] Review YAML time fields" -ForegroundColor Cyan
$reviewFiles = foreach ($root in @("$ProjectRoot/docs", "$ProjectRoot/openspec")) {
    if (Test-Path $root) {
        try { [System.IO.Directory]::GetFiles($root, '*-review-*.md', [System.IO.SearchOption]::AllDirectories) } catch { }
    }
} | Where-Object { $_ -replace '\\', '/' -notmatch '/(node_modules|\.git|target|dist|\.harness)/' }

$reviewCount = 0; $reviewTimeMissing = 0
foreach ($f in $reviewFiles) {
 $reviewCount++
 $yaml = Get-Content $f -Raw
 $hasCreatedAt = $yaml -match '(?m)^\s{2}created_at:'

 $relPath = $f.Replace($ProjectRoot, '.').Replace('\', '/')
 if (-not $hasCreatedAt) {
 Add-Issue "ERROR" "time_missing" $relPath "Missing created_at field"
 $reviewTimeMissing++
 }
}
Write-Host " Review Total: $reviewCount | missing time: $reviewTimeMissing" -ForegroundColor $(if ($reviewTimeMissing -gt 0) { "Red" } else { "Green" })

# ====== 3. Scan sub-manifest leftovers ======
Write-Host "`n[3/6] Sub-manifest leftovers" -ForegroundColor Cyan
$subFiles = foreach ($root in @("$ProjectRoot/docs", "$ProjectRoot/openspec")) {
    if (Test-Path $root) {
        try { [System.IO.Directory]::GetFiles($root, '*.sub-manifest.json', [System.IO.SearchOption]::AllDirectories) } catch { }
    }
} | Where-Object { $_ -replace '\\', '/' -notmatch '/(node_modules|\.git|target|dist|\.harness)/' }

if ($subFiles) {
 Write-Host " Found $($subFiles.Count) unmerged sub-manifest(s):" -ForegroundColor Red
 foreach ($sf in $subFiles) {
 $relPath = $sf.Replace($ProjectRoot, '.').Replace('\', '/')

 # Check sub-manifest created_at 
 $content = Get-Content $sf -Raw | ConvertFrom-Json
 $hasCreatedAt = $null -ne $content.created_at
 if (-not $hasCreatedAt) {
 Add-Issue "ERROR" "time_missing" $relPath "sub-manifest itself missing created_at"
 }
 Add-Issue "ERROR" "submanifest_unmerged" $relPath "Not merged to manifest, chain.jsonl empty"
 Write-Host " $relPath (created_at=$hasCreatedAt)" -ForegroundColor DarkGray
 }
} else {
 Write-Host " ✅ No leftovers" -ForegroundColor Green
}

# ====== 4. Check harness-chain.jsonl ======
Write-Host "`n[4/6] harness-chain.jsonl" -ForegroundColor Cyan
$chainFile = Join-Path $ProjectRoot "manifest\harness-chain.jsonl"
if (Test-Path $chainFile) {
 $chainSize = (Get-Item $chainFile).Length
 if ($chainSize -eq 0) {
 Add-Issue "CRITICAL" "chain_empty" "manifest/harness-chain.jsonl" "Empty file (0 bytes) -- no merge exec records"
 Write-Host " ❌ Empty file -- no merge exec found" -ForegroundColor Red
 } else {
 $lines = (Get-Content $chainFile).Count
 Write-Host " ✅ $lines record(s)" -ForegroundColor Green
 }
} else {
 Add-Issue "CRITICAL" "chain_empty" "manifest/harness-chain.jsonl" "File not found"
 Write-Host " ❌ File not found" -ForegroundColor Red
}

# ====== 5. Check archive dir ======
Write-Host "`n[5/6] Archive dir status" -ForegroundColor Cyan
$changesDir = Join-Path $ProjectRoot "openspec\changes"
$archiveDir = Join-Path $ProjectRoot "openspec\archive"

if (Test-Path $changesDir) {
 $changes = Get-ChildItem $changesDir -Directory -ErrorAction SilentlyContinue | Where-Object { $_.Name -ne 'archive' }
 if ($changes) {
 Add-Issue "ERROR" "archive_missing" "openspec/changes/" "Active change dirs remain: $($changes.Name -join ', ') -- should move to openspec/archive/"
 Write-Host " ❌ Active changes not archived: $($changes.Name -join ', ')" -ForegroundColor Red
 } else {
 Write-Host " ✅ Active changes cleared" -ForegroundColor Green
 }
}

if (Test-Path $archiveDir) {
 $archives = Get-ChildItem $archiveDir -Directory -ErrorAction SilentlyContinue
 if ($archives) {
 Write-Host " ✅ Archive dir exists: $($archives.Name -join ', ')" -ForegroundColor Green
 } else {
 Add-Issue "WARN" "archive_missing" "openspec/archive/" "Archive dir empty"
 Write-Host " ⚠ Archive dir empty" -ForegroundColor Yellow
 }
} else {
 Add-Issue "CRITICAL" "archive_missing" "openspec/archive/" "dir not found -- archive not executed"
 Write-Host " ❌ openspec/archive/ dir not found" -ForegroundColor Red
}

# ====== 6. Check manifest docs time fields ======
Write-Host "`n[6/6] Manifest documents time fields" -ForegroundColor Cyan
$manifestFile = Join-Path $ProjectRoot "manifest\harness-manifest.json"
if (Test-Path $manifestFile) {
 $manifest = Get-Content $manifestFile -Raw | ConvertFrom-Json
 $docCount = 0; $docTimeMissing = 0
 
 if ($manifest.documents.PSObject.Properties) {
 foreach ($prop in $manifest.documents.PSObject.Properties) {
 $docCount++
 $doc = $prop.Value
 if (-not $doc.created_at) {
 Add-Issue "ERROR" "time_missing" "manifest.documents.$($prop.Name)" "Missing created_at field"
 $docTimeMissing++
 }
 if (-not $doc.updated_at) {
 Add-Issue "ERROR" "time_missing" "manifest.documents.$($prop.Name)" "Missing updated_at field"
 $docTimeMissing++
 }
 }
 }
 Write-Host " Doc total: $docCount | missing time: $docTimeMissing" -ForegroundColor $(if ($docTimeMissing -gt 0) { "Red" } else { "Green" })
}

# ====== Summary ======
Write-Host "`n=== Integrity Report ===" -ForegroundColor Cyan
Write-Host " Total issues: $($stats.total)" -ForegroundColor $(if ($stats.total -gt 0) { "Red" } else { "Green" })
Write-Host " Time fields missing: $($stats.time_missing)" -ForegroundColor Red
Write-Host " sub-manifest unmerged: $($stats.submanifest_unmerged)" -ForegroundColor Red
Write-Host " Archive dir anomaly: $($stats.archive_missing)" -ForegroundColor Red
Write-Host " chain.jsonl empty: $($stats.chain_empty)" -ForegroundColor Red
Write-Host " YAML incomplete: $($stats.yaml_incomplete)" -ForegroundColor Yellow

# ====== Output Markdown report ======
if ($OutputReport) {
 $reportPath = Join-Path $ProjectRoot $OutputReport
 $reportDir = Split-Path $reportPath -Parent
 if (-not (Test-Path $reportDir)) { New-Item -ItemType Directory -Force -Path $reportDir | Out-Null }
 
 $lines = @()
 $lines += "# Harness Integrity Scan Report"
 $lines += ""
 $lines += "> Scan time: $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss') | Project: $(Split-Path $ProjectRoot -Leaf)"
 $lines += ""
 $lines += "## Summary"
 $lines += ""
 $lines += "| Category | Count |"
 $lines += "|----------|------|"
 $lines += "| time_missing | $($stats.time_missing) |"
 $lines += "| submanifest_unmerged | $($stats.submanifest_unmerged) |"
 $lines += "| archive_missing | $($stats.archive_missing) |"
 $lines += "| chain_empty | $($stats.chain_empty) |"
 $lines += "| yaml_incomplete | $($stats.yaml_incomplete) |"
 $lines += "| **Total** | **$($stats.total)** |"
 $lines += ""
 $lines += "## Issues Detail"
 $lines += ""
 
 $grouped = $issues | Group-Object category
 foreach ($g in $grouped) {
 $lines += "### $($g.Name) ($($g.Count) issues)"
 $lines += ""
 $lines += "| Severity | Location | Detail |"
 $lines += "|----------|----------|--------|"
 foreach ($i in $g.Group) {
 $lines += "| $($i.severity) | $($i.location) | $($i.detail) |"
 }
 $lines += ""
 }
 
 $lines -join "`n" | Set-Content $reportPath -Encoding UTF8
 Write-Host "`nReport output: $reportPath" -ForegroundColor Green
}

# 
if ($stats.total -gt 0) { exit 1 } else { exit 0 }
