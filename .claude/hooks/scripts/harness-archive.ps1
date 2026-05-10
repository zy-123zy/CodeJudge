#!/usr/bin/env pwsh
<#
.SYNOPSIS
 harness-archive -- Harness Archive Automation Script
 Replaces manual PM archiving, performs complete directory move + manifest finalization + report generation

.DESCRIPTION
 Full archive workflow:
 1. Scan sub-manifest -> Batch merge to manifest
 2. Update manifest Status -> archived
 3. Generate Archive Report
 4. Move openspec/changes/<change>/ -> openspec/archive/<change>-<date>/
 5. Append experiences to AGENTS.md
 6. Run integrity-check for post-archive verification
 7. Optionally clean steps/ directory

.MODE
 archive (default): Full archive workflow
 fixup: Only merge sub-manifest without moving directories (for mid-flow error recovery)
 dry-run: Preview operations without making changes

.EXAMPLE
 .\harness-archive.ps1 -ProjectRoot "d:\workspace\my-project" -ChangeName "ai-gateway"
 .\harness-archive.ps1 -Mode fixup
 .\harness-archive.ps1 -Mode dry-run
#>
param(
 [string]$ProjectRoot = $PWD.Path,
 [string]$ChangeName = "",
 [ValidateSet("archive", "fixup", "dry-run")]
 [string]$Mode = "archive",
 [string]$ReportPath = "docs\report.md",
 [switch]$CleanSteps,
 [switch]$ArchiveDocs = $true,
 [switch]$CleanSource,
 [string[]]$ExperienceEntries = @(),
 [hashtable]$PhaseTimeline = @{}
)

$ErrorActionPreference = "Continue"
$now = Get-Date
$dateStr = $now.ToString('yyyy-MM-dd')
$timeStr = $now.ToString('yyyy-MM-ddTHH:mm:sszzz')

$destName = if ($ChangeName) { "$ChangeName-$dateStr" } else { "change-$dateStr" }
$projectArchiveDir = Join-Path $ProjectRoot "openspec\archive\$destName"

$manifestDir = Join-Path $ProjectRoot "manifest"

$mainManifest = Join-Path $manifestDir "harness-manifest.json"
$chainFile = Join-Path $manifestDir "harness-chain.jsonl"
$agentsMd = Join-Path $ProjectRoot "AGENTS.md"
$mergeScript = Join-Path $ProjectRoot "hooks\scripts\merge-submanifest.ps1"
$integrityScript = Join-Path $ProjectRoot "hooks\scripts\integrity-check.ps1"

Write-Host "`n=== Harness Archive ===" -ForegroundColor Cyan
Write-Host "Mode: $Mode | Project: $ProjectRoot"
Write-Host "Time: $timeStr`n"

# ====== Step 0: Dry-run ======
if ($Mode -eq "dry-run") {
 Write-Host "[DRY RUN] Operations to be executed:`n" -ForegroundColor Yellow
 
 $subFilesRaw = foreach ($root in @("$ProjectRoot/docs", "$ProjectRoot/openspec")) {
    if (Test-Path $root) {
        try { [System.IO.Directory]::GetFiles($root, '*.sub-manifest.json', [System.IO.SearchOption]::AllDirectories) } catch { }
    }
 }
 $subFiles = $subFilesRaw | Where-Object { $_ -replace '\\', '/' -notmatch '/(node_modules|\.git|target|dist|\.harness)/' }

 
 if ($subFiles) {
 Write-Host " 1. $($subFiles.Count) sub-manifest(s)" -ForegroundColor White
 foreach ($sf in $subFiles | Select-Object -First 5) {
 $rel = $sf.Replace($ProjectRoot, '.').Replace('\', '/')
 Write-Host " - $rel" -ForegroundColor DarkGray
 }
 if ($subFiles.Count -gt 5) { Write-Host " ... $($subFiles.Count - 5) " -ForegroundColor DarkGray }
 } else {
 Write-Host " 1. No sub-manifests need merging" -ForegroundColor DarkGray
 }
 
 Write-Host " 2. Update manifest status -> archived" -ForegroundColor White
 
 if ($ArchiveDocs) {
  Write-Host " 3. Archive to $projectArchiveDir" -ForegroundColor White
  foreach ($src in @("docs/prd", "docs/prototype", "docs/reviews", "manifest", "docs/steps", "docs/test-cases")) {
   $srcFull = Join-Path $ProjectRoot $src
   if (Test-Path $srcFull) { Write-Host "    cp $src -> openspec/archive/$destName/$src" -ForegroundColor DarkGray }
  }
 }

 $changesDir = Join-Path $ProjectRoot "openspec\changes"
 if (Test-Path $changesDir) {
 $changes = Get-ChildItem $changesDir -Directory | Where-Object { $_.Name -ne 'archive' }
 foreach ($c in $changes) {
 Write-Host "    mv openspec/changes/$($c.Name) -> $projectArchiveDir (into archive root)" -ForegroundColor White
 }
 }


 Write-Host " 4. Generating report: $ReportPath" -ForegroundColor White
Write-Host " 5. Appending experiences to AGENTS.md" -ForegroundColor White
Write-Host " 6. Post-archive integrity check + optional source cleanup" -ForegroundColor White
if ($CleanSource) { Write-Host "    + remove source dirs after archive" -ForegroundColor Yellow }
else { Write-Host "    (pass --CleanSource to remove source dirs)" -ForegroundColor DarkGray }


 
 exit 0
}

# ====== Step 1: Batch merging sub-manifest ======
Write-Host "[1/6] Batch merging sub-manifest" -ForegroundColor Cyan
$subFilesRaw = foreach ($root in @("$ProjectRoot/docs", "$ProjectRoot/openspec")) {
    if (Test-Path $root) {
        try { [System.IO.Directory]::GetFiles($root, '*.sub-manifest.json', [System.IO.SearchOption]::AllDirectories) } catch { }
    }
}
$subFiles = $subFilesRaw | Where-Object { $_ -replace '\\', '/' -notmatch '/(node_modules|\.git|target|dist|\.harness)/' }


$mergedCount = 0
if ($subFiles) {
 Write-Host " Found $($subFiles.Count) sub-manifest(s)"
 foreach ($sf in $subFiles) {
 # Compute doc_id: remove .sub-manifest.json suffix, convert to relative path
 $absPath = $sf -replace '\.sub-manifest\.json$',''
 $relPath = $absPath.Replace($ProjectRoot, '').TrimStart('\').Replace('\', '/')
 
 Write-Host " Merging: $relPath" -ForegroundColor DarkGray
 
 if (Test-Path $mergeScript) {
 try {
 $null = & $mergeScript -DocId $relPath -ProjectRoot $ProjectRoot *>&1
 if ($LASTEXITCODE -eq 0) { $mergedCount++ } else { Write-Host " exit=$LASTEXITCODE" -ForegroundColor DarkGray }
 } catch {
 Write-Host " ❌ Failed: $_" -ForegroundColor Red
 }
 } else {
 Write-Host " ❌ merge-submanifest.ps1 not found" -ForegroundColor Red
 break
 }
 }
 Write-Host " Done: $mergedCount / $($subFiles.Count)" -ForegroundColor Green
} else {
 Write-Host " ℹ No sub-manifests need merging" -ForegroundColor DarkGray
}

# ====== Step 2: Update manifest Status ======
Write-Host "`n[2/6] Update manifest Status" -ForegroundColor Cyan
if (Test-Path $mainManifest) {
 $manifest = Get-Content $mainManifest -Raw -Encoding UTF8 | ConvertFrom-Json
 $manifest.project.status = "archived"
 $manifest.project.updated_at = $timeStr
 
 # If phase_timeline provided
 if ($PhaseTimeline.Count -gt 0) {
 $tl = @()
 foreach ($key in $PhaseTimeline.Keys) {
 $v = $PhaseTimeline[$key]
 $tl += [PSCustomObject]@{
 phase = $key
 start = $v.start
 end = $v.end
 duration_min = if ($v.duration_min) { $v.duration_min } else { ($script:null.length) }
 }
 }
 $manifest.phase_timeline = $tl
 }
 
 $manifest | ConvertTo-Json -Depth 15 | Set-Content $mainManifest -Encoding UTF8
 Write-Host " ✅ status -> archived | updated_at -> $timeStr" -ForegroundColor Green
} else {
 Write-Host " ⚠ harness-manifest.json not found" -ForegroundColor Yellow
}

# ====== Step 3: Move openspec/changes/ -> openspec/archive/ + archive Harness artifacts ======
if ($Mode -eq "archive") {
 Write-Host "`n[3/6] Archiving to openspec/archive/$destName" -ForegroundColor Cyan

 # Sub-step A: Move openspec/changes/<change>/ -> openspec/archive/<destName>/
 $changesDir = Join-Path $ProjectRoot "openspec\changes"
 if (Test-Path $changesDir) {
  $changes = Get-ChildItem $changesDir -Directory -ErrorAction SilentlyContinue | Where-Object { $_.Name -ne 'archive' }
  if ($changes) {
   New-Item -ItemType Directory -Force -Path $projectArchiveDir | Out-Null
   foreach ($c in $changes) {
    Write-Host " Moving: openspec/changes/$($c.Name) -> openspec/archive/$destName" -ForegroundColor DarkGray
    try {
     Move-Item $c.FullName $projectArchiveDir -Force
     Write-Host " ✅ Change moved into archive" -ForegroundColor Green
    } catch {
     Write-Host " ❌ Move failed: $_" -ForegroundColor Red
    }
   }
  } else {
   Write-Host " ℹ openspec/changes/ has no active changes" -ForegroundColor DarkGray
  }
 } else {
  Write-Host " ℹ openspec/changes/ not found" -ForegroundColor DarkGray
 }

 # Sub-step B: Copy Harness artifacts into same archive directory
 if ($ArchiveDocs) {
  New-Item -ItemType Directory -Force -Path $projectArchiveDir | Out-Null

  $artifactPaths = @(
   @{ Source = "docs\prd";          Dest = "docs\prd" },
   @{ Source = "docs\prototype";     Dest = "docs\prototype" },
   @{ Source = "docs\reviews";       Dest = "docs\reviews" },
   @{ Source = "manifest";           Dest = "manifest" },
   @{ Source = "docs\steps";         Dest = "docs\steps" },
   @{ Source = "docs\test-cases";    Dest = "docs\test-cases" }
  )

  foreach ($art in $artifactPaths) {
   $src = Join-Path $ProjectRoot $art.Source
   if (Test-Path $src) {
    $dst = Join-Path $projectArchiveDir $art.Dest
    New-Item -ItemType Directory -Force -Path (Split-Path $dst -Parent) | Out-Null
    try {
     Copy-Item -Path $src -Destination $dst -Recurse -Force
     Write-Host " ✅ Archived: $($art.Source) -> openspec/archive/$destName/$($art.Dest)" -ForegroundColor Green
    } catch {
     Write-Host " ❌ Failed to archive $($art.Source): $_" -ForegroundColor Red
    }
   } else {
    Write-Host " ℹ Not found: $($art.Source)" -ForegroundColor DarkGray
   }
  }
 }
}


# ====== Step 4: Generating report ======
Write-Host "`n[4/6] Archive Report" -ForegroundColor Cyan

$reportFullPath = Join-Path $ProjectRoot $ReportPath
$reportDir = Split-Path $reportFullPath -Parent
if (-not (Test-Path $reportDir)) { New-Item -ItemType Directory -Force -Path $reportDir | Out-Null }

# Generate if report not found
if (-not (Test-Path $reportFullPath)) {
 $lines = @()
 $lines += "# Harness Archive Report"
 $lines += ""
 $lines += "> Archive time: $timeStr | Project: $(Split-Path $ProjectRoot -Leaf)"
 $lines += ""
 $lines += "## Process Status"
 $lines += ""
 
 if (Test-Path $mainManifest) {
 $m = Get-Content $mainManifest -Raw | ConvertFrom-Json
 $lines += "- **Status**: $($m.project.status)"
 $lines += "- **Tasks**: $($m.stats.dev.total_tasks)"
 $lines += "- **Files**: $($m.stats.dev.total_files_created)"
 $lines += "- **Tests**: $($m.stats.dev.total_unit_tests)"
 $lines += "- **CR Issues**: $($m.stats.review.total_issues)"
 }
 
 $lines += ""
 $lines += "---"
 $lines += "> Generated by: harness-archive.ps1 | Mode: $Mode"
 $lines -join "`n" | Set-Content $reportFullPath -Encoding UTF8
}
Write-Host " ✅ $reportFullPath" -ForegroundColor Green

# ====== Step 5: Appending experiences to AGENTS.md ======
Write-Host "`n[5/6] Appending experiences to AGENTS.md" -ForegroundColor Cyan

if (Test-Path $agentsMd) {
 $content = Get-Content $agentsMd -Raw -Encoding UTF8
 
 if ($ExperienceEntries.Count -gt 0) {
 $section = "`n### $dateStr -- $(Split-Path $ProjectRoot -Leaf)`n`n"
 foreach ($entry in $ExperienceEntries) { $section += "- $entry`n" }
 $section += "`n"
 
 # Find Harness experience section, append new entry
 if ($content -match '(## Harness [^\n]*\n)') {
 $insertPos = $content.IndexOf($matches[1]) + $matches[1].Length
 # Skip comment lines
 $commentPos = $content.IndexOf('-->', $insertPos)
 if ($commentPos -gt $insertPos) { $insertPos = $commentPos + 4 }
 $newContent = $content.Substring(0, $insertPos) + $section + $content.Substring($insertPos)
 $newContent | Set-Content $agentsMd -Encoding UTF8 -NoNewline
 Write-Host " ✅ $($ExperienceEntries.Count) experience(s) appended" -ForegroundColor Green
 } else {
 Write-Host " ⚠ Experience section not found in AGENTS.md" -ForegroundColor Yellow
 }
 } else {
 Write-Host " ℹ No experience entries, skipping" -ForegroundColor DarkGray
 }
} else {
 Write-Host " ⚠ AGENTS.md not found" -ForegroundColor Yellow
}

# ====== Step 6: Post-archive integrity check + optional source cleanup ======
Write-Host "`n[6/6] Post-Archive Integrity Check" -ForegroundColor Cyan
if (Test-Path $integrityScript) {
 & $integrityScript -ProjectRoot $ProjectRoot
} else {
 Write-Host " ⚠ integrity-check.ps1 not found,Skipping verification" -ForegroundColor Yellow
}

# Optional: remove source directories after user-confirmed archive
if ($Mode -eq "archive" -and $CleanSource -and $ArchiveDocs) {
 Write-Host "`n=== Source Cleanup (-CleanSource) ===" -ForegroundColor Cyan

 if (-not (Test-Path $projectArchiveDir)) {
  Write-Host " ❌ Archive directory not found, skipping source cleanup" -ForegroundColor Red
 } else {
 $sourceDirs = @(
  @{ Source = "docs\prd";        Archive = "docs\prd" },
  @{ Source = "docs\prototype";   Archive = "docs\prototype" },
  @{ Source = "docs\test-cases";  Archive = "docs\test-cases" },
  @{ Source = "docs\reviews";     Archive = "docs\reviews" },
  @{ Source = "manifest";         Archive = "manifest" }
 )

  foreach ($item in $sourceDirs) {
   $src = Join-Path $ProjectRoot $item.Source
   $arch = Join-Path $projectArchiveDir $item.Archive
   if ((Test-Path $src) -and (Test-Path $arch)) {
    try {
     Remove-Item -Path $src -Recurse -Force
     Write-Host " ✅ Removed source: $($item.Source)" -ForegroundColor Green
    } catch {
     Write-Host " ❌ Failed to remove $($item.Source): $_" -ForegroundColor Red
    }
   } else {
    Write-Host " ℹ Skipped $($item.Source) (source or archive missing)" -ForegroundColor DarkGray
   }
  }

  # docs/steps/<change>/ or whole docs/steps/
  $stepsSource = if ($ChangeName) { "docs\steps\$ChangeName" } else { "docs\steps" }
  $stepsArchive = if ($ChangeName) { "docs\steps\$ChangeName" } else { "docs\steps" }
  $src = Join-Path $ProjectRoot $stepsSource
  $arch = Join-Path $projectArchiveDir $stepsArchive
  if ((Test-Path $src) -and (Test-Path $arch)) {
   try {
    Remove-Item -Path $src -Recurse -Force
    Write-Host " ✅ Removed source: $stepsSource" -ForegroundColor Green
   } catch {
    Write-Host " ❌ Failed to remove $stepsSource`: $_" -ForegroundColor Red
   }
  }

  # Log cleanup to chain.jsonl
  if (Test-Path $chainFile) {
   $logJson = @{ phase = "archive-source-cleanup"; timestamp = $timeStr; archive_dir = $projectArchiveDir } | ConvertTo-Json -Compress
   $utf8NoBom = New-Object System.Text.UTF8Encoding $false
   [System.IO.File]::AppendAllText($chainFile, "`n$logJson", $utf8NoBom)
   Write-Host " 📝 Logged cleanup to chain.jsonl" -ForegroundColor DarkGray
  }
 }
}

Write-Host "`n=== Archive Complete ===`n" -ForegroundColor Green
Write-Host " End time: $timeStr" -ForegroundColor White

