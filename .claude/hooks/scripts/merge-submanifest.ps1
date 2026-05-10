#!/usr/bin/env pwsh
<#
.SYNOPSIS
 merge_sub_manifest -- PM Merging
 Read <doc_id>.sub-manifest.json and merge into manifest 5-file system
.PARAMETER DocId
 Document identifier, e.g. "docs/steps/xxx" or "docs/prd/xxx"
#>

param(
 [Parameter(Mandatory = $true)][string]$DocId,
 [string]$ProjectRoot = $PWD.Path
)

$ErrorActionPreference = "Stop"
$manifestDir = Join-Path $ProjectRoot "manifest"
$mainManifest = Join-Path $manifestDir "harness-manifest.json"
$stepsFile = Join-Path $manifestDir "steps.json"
$reviewsFile = Join-Path $manifestDir "reviews.json"
$metaFile = Join-Path $manifestDir "meta.json"
$chainFile = Join-Path $manifestDir "harness-chain.jsonl"

# 1. sub-manifest
$subFile = Join-Path $ProjectRoot "$DocId.sub-manifest.json"
if (-not (Test-Path $subFile)) { Write-Error "sub-manifest not found: $subFile"; exit 1 }
try { $sub = Get-Content $subFile -Raw -Encoding UTF8 | ConvertFrom-Json } catch { Write-Error "Invalid JSON in: $subFile"; exit 1 }
# Normalize DocId to lowercase to prevent case-variant duplicate keys in manifest
$DocId = $DocId.ToLowerInvariant()

Write-Host "[merge_sub_manifest] Merging: $DocId" -ForegroundColor Cyan

# 2. Ensure manifest directory exists
New-Item -ItemType Directory -Force -Path $manifestDir | Out-Null

# 3. Update main manifest
$main = $null; $chainSeq = 1
if (Test-Path $mainManifest) {
 $main = Get-Content $mainManifest -Raw -Encoding UTF8 | ConvertFrom-Json
 if (Test-Path $chainFile) {
 $lastLine = Get-Content $chainFile -Tail 1 -Encoding UTF8 -ErrorAction SilentlyContinue
 if ($lastLine) { try { $entry = $lastLine | ConvertFrom-Json; $chainSeq = $entry.seq + 1 } catch {} }
 }
} else {
 $main = [PSCustomObject]@{
 '$schema' = 'harness-manifest/v1'
 project = [PSCustomObject]@{ name = (Split-Path $ProjectRoot -Leaf); description = ''; version = '1.0'
 created_at = (Get-Date -Format 'yyyy-MM-ddTHH:mm:sszzz')
 updated_at = (Get-Date -Format 'yyyy-MM-ddTHH:mm:sszzz'); status = 'active' }
 phase_timeline = @(); documents = [PSCustomObject]@{}
 stats = [PSCustomObject]@{
 dev = [PSCustomObject]@{ total_tasks=0; completed_tasks=0; total_steps=0; completed_steps=0
 total_files_created=0; total_lines_written=0; total_unit_tests=0; overall_coverage_pct=0; abort_count=0 }
 review = [PSCustomObject]@{ total_review_docs=0; total_issues=0
 issues_by_severity = [PSCustomObject]@{ critical=0; high=0; medium=0; low=0 }
 review_rounds_total=0; reopen_count=0; final_closed=0 }
 }
 }
}
$main.project.updated_at = (Get-Date -Format 'yyyy-MM-ddTHH:mm:sszzz')

$docStatus = $sub.status; $docVersion = if ($sub.version) { $sub.version } else { 1 }
$docType = 'unknown'; $docPhase = $sub.meta.phase

# Infer doc_type
if ($DocId -match '^docs/steps/') { $docType = 'architecture/step' }
elseif ($DocId -match '^docs/reviews/') { $docType = 'review/report' }
elseif ($DocId -match '^docs/prd/') { $docType = 'prd/final' }
elseif ($DocId -match 'prd-demo') { $docType = 'prd/draft' }
elseif ($DocId -match 'test-cases') { $docType = 'test/functional' }
elseif ($DocId -match 'openspec/changes/.*proposal') { $docType = 'architecture/proposal' }
elseif ($DocId -match 'openspec/changes/.*design') { $docType = 'architecture/design' }
elseif ($DocId -match 'openspec/changes/.*boundaries') { $docType = 'architecture/boundaries' }
elseif ($DocId -match 'openspec/changes/.*tasks') { $docType = 'architecture/tasks' }
elseif ($DocId -match 'docs/report') { $docType = 'report/archive' }
elseif ($DocId -match 'original-req') { $docType = 'requirement/initial' }
elseif ($DocId -match 'docs/requirement') { $docType = 'requirement/prd' }

$docEntry = [PSCustomObject]@{
 file = "$DocId.md"; type = $docType; phase = $docPhase; status = $docStatus; version = $docVersion
 created_at = (Get-Date -Format 'yyyy-MM-ddTHH:mm:sszzz')
 updated_at = (Get-Date -Format 'yyyy-MM-ddTHH:mm:sszzz')
 dependencies = @(); depends_on_version = [PSCustomObject]@{}
}
if ($main.documents.PSObject.Properties[$DocId]) {
 $existing = $main.documents.PSObject.Properties[$DocId].Value
 $docEntry.created_at = $existing.created_at
 if ($existing.dependencies) { $docEntry.dependencies = $existing.dependencies }
 if ($existing.depends_on_version) { $docEntry.depends_on_version = $existing.depends_on_version }
}
if ($docType -eq 'architecture/tasks' -and $sub.tasks) {
 $docEntry | Add-Member -NotePropertyName 'tasks' -NotePropertyValue $sub.tasks -Force
}
$main.documents | Add-Member -NotePropertyName $DocId -NotePropertyValue $docEntry -Force

# 4. Route to detail files
Write-Host "[merge_sub_manifest] doc_type: $docType → routing..." -ForegroundColor Yellow

# steps.json
if ($docType -eq 'architecture/step') {
 $steps = if (Test-Path $stepsFile) { Get-Content $stepsFile -Raw -Encoding UTF8 | ConvertFrom-Json } else { [PSCustomObject]@{} }
 $entry = [PSCustomObject]@{}
 if ($sub.checkpoint) { $entry | Add-Member -NotePropertyName 'checkpoint' -NotePropertyValue $sub.checkpoint }
 if ($sub.meta) { $entry | Add-Member -NotePropertyName 'meta' -NotePropertyValue $sub.meta }
 $steps | Add-Member -NotePropertyName $DocId -NotePropertyValue $entry -Force
 $steps | ConvertTo-Json -Depth 10 | Set-Content $stepsFile -Encoding UTF8
 Write-Host " → manifest/steps.json" -ForegroundColor Green
}
# reviews.json
if ($docType -eq 'review/report') {
 $reviews = if (Test-Path $reviewsFile) { Get-Content $reviewsFile -Raw -Encoding UTF8 | ConvertFrom-Json } else { [PSCustomObject]@{} }
 $entry = [PSCustomObject]@{}
 if ($sub.checkpoint) { $entry | Add-Member -NotePropertyName 'checkpoint' -NotePropertyValue $sub.checkpoint }
 if ($sub.meta) { $entry | Add-Member -NotePropertyName 'meta' -NotePropertyValue $sub.meta }
 $reviews | Add-Member -NotePropertyName $DocId -NotePropertyValue $entry -Force
 $reviews | ConvertTo-Json -Depth 10 | Set-Content $reviewsFile -Encoding UTF8
 Write-Host " → manifest/reviews.json" -ForegroundColor Green
}
# meta.json
$staticTypes = @('requirement/initial', 'prd/draft', 'prd/final', 'test/functional',
 'architecture/design', 'architecture/proposal', 'architecture/boundaries', 'report/archive')
if ($staticTypes -contains $docType) {
 $meta = if (Test-Path $metaFile) { Get-Content $metaFile -Raw -Encoding UTF8 | ConvertFrom-Json } else { [PSCustomObject]@{} }
 $md = [PSCustomObject]@{}
 if ($sub.meta) { foreach ($p in $sub.meta.PSObject.Properties) { $md | Add-Member -NotePropertyName $p.Name -NotePropertyValue $p.Value } }
 $meta | Add-Member -NotePropertyName $DocId -NotePropertyValue $md -Force
 $meta | ConvertTo-Json -Depth 10 | Set-Content $metaFile -Encoding UTF8
 Write-Host " → manifest/meta.json" -ForegroundColor Green
}

# 5. Append chain.jsonl
$chainEntry = [PSCustomObject]@{
 seq = $chainSeq; phase = $docPhase; node = $DocId; status = $docStatus
 start = (Get-Date).AddMinutes(-1).ToString('yyyy-MM-ddTHH:mm')
 end = (Get-Date).ToString('yyyy-MM-ddTHH:mm')
 duration_minutes = 1; retry = 0
}
$chainJson = $chainEntry | ConvertTo-Json -Compress
$utf8NoBom = New-Object System.Text.UTF8Encoding $false
if (Test-Path $chainFile) {
    [System.IO.File]::AppendAllText($chainFile, "`n$chainJson", $utf8NoBom)
} else {
    [System.IO.File]::WriteAllText($chainFile, $chainJson, $utf8NoBom)
}
Write-Host " → manifest/harness-chain.jsonl (seq:$chainSeq)" -ForegroundColor Green

# 6. Incremental update stats
if ($sub.metrics) {
 $m = $sub.metrics
 if ($m.actual_files_added) { $main.stats.dev.total_files_created += $m.actual_files_added }
 if ($m.actual_lines_added) { $main.stats.dev.total_lines_written += $m.actual_lines_added }
 if ($m.unit_tests_count) { $main.stats.dev.total_unit_tests += $m.unit_tests_count }
 if ($m.unit_test_coverage_pct) {
 $n = ([int]$main.stats.dev.completed_steps + 1)
 $oldCov = [double]$main.stats.dev.overall_coverage_pct
 $main.stats.dev.overall_coverage_pct = [math]::Round(($oldCov * ($n - 1) + $m.unit_test_coverage_pct) / $n, 1)
 }
 if ($docType -eq 'architecture/step') { $main.stats.dev.total_steps += 1; if ($docStatus -eq 'completed') { $main.stats.dev.completed_steps += 1 } }
}
if ($docType -eq 'review/report') {
 $main.stats.review.total_review_docs += 1
 if ($sub.meta.total_issues) { $main.stats.review.total_issues += $sub.meta.total_issues }
 if ($docStatus -eq 'closed') { $main.stats.review.final_closed += 1 }
}

# 7. Write back main manifest
$main | ConvertTo-Json -Depth 15 | Set-Content $mainManifest -Encoding UTF8
Write-Host " → manifest/harness-manifest.json (updated)" -ForegroundColor Green

# 8. Remove sub-manifest
Remove-Item $subFile -Force
Write-Host "[merge_sub_manifest] Done -- sub-manifest removed" -ForegroundColor Green
