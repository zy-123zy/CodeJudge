#!/usr/bin/env pwsh
<#
.SYNOPSIS
 Sub-Manifest Check Hook (Stop) - Optimized
 Ensures every Harness-managed .md document has a corresponding sub-manifest.json.
.DESCRIPTION
 Checks:
 1. All .md documents under Harness management have sub-manifest files
 2. All sub-manifest files are merged into manifest/harness-manifest.json
 3. Reports "missing" status to PM for merge action
 Note: Only active when stop_hook_active is true
 Perf: Single-pass .NET directory scan instead of N+1 Get-ChildItem -Recurse.
#>

# ========== Parse Stop hook input ==========
$raw = $input | Out-String
$stopHookActive = $false
if ($raw) { try {
 $payload = $raw | ConvertFrom-Json
 if ($payload.stop_hook_active) { $stopHookActive = [bool]$payload.stop_hook_active }
} catch {} }

$projectRoot = $env:CODEBUDDY_PROJECT_DIR
if (-not $projectRoot) { $projectRoot = $PWD.Path }

# ========== Helper: fast recursive file scan with directory exclusion ==========
$excludeDirNames = @('node_modules', '.git', 'target', 'dist', '.harness')

function Get-FilesFast($rootPath, $filter) {
    if (-not (Test-Path $rootPath)) { return @() }
    try {
        [System.IO.Directory]::GetFiles($rootPath, $filter, [System.IO.SearchOption]::AllDirectories) |
            Where-Object {
                $path = $_ -replace '\\', '/'
                foreach ($ed in $excludeDirNames) {
                    if ($path -match "/($ed)/") { return $false }
                }
                $true
            }
    } catch { return @() }
}

function Get-RelativePath($absolutePath) {
    return $absolutePath -replace [regex]::Escape($projectRoot + '\'), '' -replace '\\', '/'
}

# ========== Define Harness-managed document patterns ==========
$managedDocPatterns = @(
    @{ Pattern = 'docs/prd/.+\.md$'; Name = 'PRD' },
    @{ Pattern = 'docs/reviews/.+\.md$'; Name = 'Review' },
    @{ Pattern = 'docs/test-cases/.+\.md$'; Name = 'Test Cases' },
    @{ Pattern = 'docs/prototypes/.+\.html$'; Name = 'Prototype' },
    @{ Pattern = 'openspec/changes/[^/]+/design\.md$'; Name = 'Design' },
    @{ Pattern = 'openspec/changes/[^/]+/proposal\.md$'; Name = 'Proposal' },
    @{ Pattern = 'openspec/changes/[^/]+/boundaries\.md$';Name = 'Boundaries' },
    @{ Pattern = 'openspec/changes/[^/]+/tasks\.md$'; Name = 'Tasks' },
    @{ Pattern = 'openspec/changes/[^/]+/steps/.+\.md$'; Name = 'Step' }
)

$excludePatterns = @('specs/.*/spec\.md$', 'config\.yaml$', 'openspec/changes/archive/')
$missing = @()
$checkedCount = 0

# ========== Scan 1: Collect all managed docs in ONE pass ==========
# Only scan docs/ and openspec/ — not the whole project root
$scanRoots = @("$projectRoot/docs", "$projectRoot/openspec")

$allFiles = foreach ($root in $scanRoots) {
    if (Test-Path $root) { Get-FilesFast $root '*' }
}

# Build combined regex from all managed patterns (single pass, single regex)
$combinedPattern = '^(' + ($managedDocPatterns.Pattern -join '|') + ')'

foreach ($absolutePath in $allFiles) {
    $relativePath = Get-RelativePath $absolutePath

    # Quick reject: must match at least one managed pattern
    if ($relativePath -notmatch $combinedPattern) { continue }

    # Check exclude patterns
    $shouldExclude = $false
    foreach ($ex in $excludePatterns) {
        if ($relativePath -match $ex) { $shouldExclude = $true; break }
    }
    if ($shouldExclude) { continue }

    # Determine which pattern matched (for the Name in output)
    $matchedName = ''
    foreach ($dp in $managedDocPatterns) {
        if ($relativePath -match $dp.Pattern) { $matchedName = $dp.Name; break }
    }

    # Check sub-manifest existence
    $subPath = $absolutePath -replace '\.(md|html)$', '.sub-manifest.json'
    $relativeSub = $relativePath -replace '\.(md|html)$', '.sub-manifest.json'
    $checkedCount++

    if (-not (Test-Path $subPath)) {
        $missing += " - $matchedName`: $relativePath -> $relativeSub"
    }
}

# ========== Check manifest merge status ==========
$manifestPath = Join-Path $projectRoot 'manifest/harness-manifest.json'
$unmerged = @()
$mergedIndex = @{}
$manifestExists = Test-Path $manifestPath
if ($manifestExists) {
    try {
        $mf = Get-Content $manifestPath -Raw -Encoding UTF8 | ConvertFrom-Json
        if ($mf.documents) { $mf.documents.PSObject.Properties | ForEach-Object { $mergedIndex[$_.Name] = [int]$_.Value.version } }
    } catch {}
}

# ========== Scan 2: Collect sub-manifests (only from docs/ and openspec/) ==========
$allSubPaths = foreach ($root in $scanRoots) {
    if (Test-Path $root) { Get-FilesFast $root '*.sub-manifest.json' }
}

foreach ($subPath in $allSubPaths) {
    try {
        $relativeSub = Get-RelativePath $subPath
        if ($relativeSub -match '/changes/archive/') { continue }
        $s = Get-Content $subPath -Raw -Encoding UTF8 | ConvertFrom-Json
        $did = $s.doc_id; if (-not $did) { continue }
        $sver = if ($s.version) { [int]$s.version } else { 1 }
        if (-not $manifestExists) { $unmerged += " - $did (v$sver) -> manifest not found" }
        elseif (-not $mergedIndex.ContainsKey($did)) { $unmerged += " - $did (v$sver) -> not in manifest/harness-manifest.json" }
        elseif ($mergedIndex[$did] -lt $sver) { $unmerged += " - $did (sub v$sver > manifest v$($mergedIndex[$did])) -> version mismatch" }
    } catch {}
}

# ========== Build result ==========
$problems = @()
if ($missing.Count -gt 0) {
    $problems += "[Sub-Manifest Missing] Found $($missing.Count) missing sub-manifest(s) (checked $checkedCount docs):"
    $problems += $missing
}
if ($unmerged.Count -gt 0) {
    $problems += "[Action Required -> PM] Found $($unmerged.Count) sub-manifest(s) not merged to manifest:"
    $problems += $unmerged
    $problems += ""; $problems += "PM action:"
    $problems += " 1. Create marker: date +%s > .harness/pm-manifest-allowed"
    $problems += " 2. Update manifest/harness-manifest.json documents index with sub-manifest doc_id/status/version"
    $problems += " 3. Append to manifest/harness-chain.jsonl"
}

$result = @{ success = $true }
if ($problems.Count -gt 0) {
    $msg = ($problems -join "`n")
    if ($stopHookActive) {
        $result.warnings = @("[Sub-Manifest Warning (stop_hook_active, non-blocking)]", $msg)
        $result.hint = "PM should run merge before continuing."
    } else {
        $result = @{ success = $false; error = "[Sub-Manifest Warning - PM action needed]`n$msg" }
    }
}
Write-Output ($result | ConvertTo-Json -Compress -Depth 3)
exit 0
