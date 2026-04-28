#!/usr/bin/env pwsh
<#
.SYNOPSIS
 preflight-check -- Harness Preflight Check
 Run by PM at Step 0 to verify environment readiness before dispatching agents.

.DESCRIPTION
 Checks:
 1. Agent definition files exist and are properly located
 2. Agent tool permissions are configured correctly
 3. Build environment (JDK/Maven) is available
 4. manifest/ directory status
 5. Sub-manifest leftovers (should merge before starting)

.EXAMPLE
 .\preflight-check.ps1 -ProjectRoot "d:\workspace\my-project"
#>
param(
 [string]$ProjectRoot = $PWD.Path,
 [switch]$SkipCompileCheck
)

$ErrorActionPreference = "Continue"
$pass = 0; $warn = 0; $fail = 0

function Write-Check { param($label, $status, $detail)
 $c = switch($status) { "PASS" { "Green" } "WARN" { "Yellow" } "FAIL" { "Red" } default { "White" } }
 Write-Host " [$status] $label" -ForegroundColor $c
 if ($detail) { Write-Host " $detail" -ForegroundColor DarkGray }
}

Write-Host "`n=== Harness Preflight Check ===" -ForegroundColor Cyan
Write-Host "Project: $ProjectRoot`n"

# ====== 1. Agent definitions ======
Write-Host "[1/5] Agent definitions" -ForegroundColor Cyan

$configDir = $null
$configDirName = $null
if (Test-Path (Join-Path $ProjectRoot ".codebuddy")) {
 $configDir = Join-Path $ProjectRoot ".codebuddy"
 $configDirName = ".codebuddy"
} elseif (Test-Path (Join-Path $ProjectRoot ".claude")) {
 $configDir = Join-Path $ProjectRoot ".claude"
 $configDirName = ".claude"
} elseif (Test-Path (Join-Path $ProjectRoot ".codex")) {
 $configDir = Join-Path $ProjectRoot ".codex"
 $configDirName = ".codex"
}

$agentDir = $null
if ($configDir) {
 $agentDir = Join-Path $configDir "agents"
}

if ($agentDir -and (Test-Path $agentDir)) {
 $agentFiles = Get-ChildItem "$agentDir\*.md" -ErrorAction SilentlyContinue
 if ($agentFiles) {
 Write-Check "Agents ($configDirName/agents/)" "PASS" " $($agentFiles.Count) agent(s) found"
 $pass++
 } else {
 Write-Check "Agents ($configDirName/agents/)" "FAIL" " No .md agent files found"
 $fail++
 }
} elseif ($configDir) {
 # Check for legacy agent locations
 $legacyFiles = Get-ChildItem "$configDir\xlink-*.md" -ErrorAction SilentlyContinue
 if ($legacyFiles) {
 Write-Check "Agents ($configDirName/)" "FAIL" " $($legacyFiles.Count) agents in legacy location, move to $configDirName/agents/"
 $fail++
 } else {
 Write-Check "Agents not found" "FAIL" " Create agent files in $configDirName/agents/"
 $fail++
 }
} else {
 Write-Check "Config dir not found" "FAIL" " No .codebuddy / .claude / .codex directory"
 $fail++
}

# ====== 2. Agent tool permissions ======
Write-Host "`n[2/5] Agent tool permissions" -ForegroundColor Cyan
$requiredTools = @{
 "xfusion-code-reviewer" = @("Read", "Write", "Edit", "Glob", "Grep", "Bash", "TaskList")
 "xfusion-dev-engineer" = @("Read", "Write", "Edit", "Glob", "Grep", "Bash", "TaskList")
 "xfusion-solution-architect" = @("Read", "Write", "Edit", "Glob", "Grep", "Bash", "TaskList")
 "xfusion-product-expert" = @("Read", "Write", "Edit", "Glob", "Grep", "WebSearch", "WebFetch", "Skill", "TaskList")
 "xfusion-test-reviewer" = @("Read", "Write", "Edit", "Glob", "Grep", "TaskList")
}

if ($agentDir -and (Test-Path $agentDir)) {
 Get-ChildItem "$agentDir\*.md" | ForEach-Object {
 $agentName = $_.BaseName
 $content = Get-Content $_.FullName -Raw
 $required = $requiredTools[$agentName]
 if (-not $required) { return }
 
 if ($content -match 'tools:\s*(.+?)(?:\r?\n|$)') {
 $actualTools = $matches[1] -split ',' | ForEach-Object { $_.Trim() }
 $missing = $required | Where-Object { $_ -notin $actualTools }
 
 if ($missing) {
 Write-Check "$agentName" "FAIL" "Missing tools: $($missing -join ', ')"
 $fail++
 } else {
 Write-Check "$agentName" "PASS" " All required tools ($($actualTools.Count))"
 $pass++
 }
 } else {
 Write-Check "$agentName" "FAIL" "tools declaration not found"
 $fail++
 }
 }
} else {
 Write-Check "" "WARN" "Agent dir not found, skipping"
 $warn++
}

# ====== 3. Build environment ======
Write-Host "`n[3/5] Build environment" -ForegroundColor Cyan
if ($SkipCompileCheck) {
 Write-Check "" "WARN" "Skipped via --SkipCompileCheck"
 $warn++
} else {
 $javaOk = $false; $mvnOk = $false
 try { $v = & java -version 2>&1; if ($LASTEXITCODE -eq 0 -and $v -match 'version "17') { $javaOk = $true } } catch {}
 try { $v = & mvn --version 2>&1; if ($LASTEXITCODE -eq 0) { $mvnOk = $true } } catch {}
 
 if ($javaOk) { Write-Check "JDK 17+" "PASS" ""; $pass++ } else { Write-Check "JDK 17+" "WARN" "Not detected"; $warn++ }
 if ($mvnOk) { Write-Check "Maven" "PASS" ""; $pass++ } else { Write-Check "Maven" "WARN" "Not detected"; $warn++ }
}

# ====== 4. Manifest status ======
Write-Host "`n[4/5] Manifest status" -ForegroundColor Cyan
$manifestDir = Join-Path $ProjectRoot "manifest"
$neededFiles = @("harness-manifest.json", "harness-chain.jsonl", "steps.json", "reviews.json", "meta.json")

if (Test-Path $manifestDir) {
 $present = 0
 foreach ($f in $neededFiles) {
 if (Test-Path (Join-Path $manifestDir $f)) { $present++ }
 }
 if ($present -eq 5) {
 Write-Check "Manifest files" "PASS" "5/5 present"
 $pass++
 
 # Check project status
 $manifest = Get-Content (Join-Path $manifestDir "harness-manifest.json") -Raw | ConvertFrom-Json
 if ($manifest.project.status -eq "active") {
 Write-Check "Project status" "WARN" "status=active, in-progress flow"
 $warn++
 } else {
 Write-Check "Project status" "PASS" "status=$($manifest.project.status)"
 $pass++
 }
 } else {
 Write-Check "Manifest files" "WARN" "$present/5 present"
 $warn++
 }
} else {
 Write-Check "Manifest not found" "PASS" "First run, will create at Step 0"
 $pass++
}

# ====== 5. Sub-manifest leftovers ======
Write-Host "`n[5/5] Sub-manifest leftovers" -ForegroundColor Cyan
$subFiles = Get-ChildItem -Path $ProjectRoot -Recurse -Filter "*.sub-manifest.json" -ErrorAction SilentlyContinue |
 Where-Object { $_.FullName -notmatch '\\(node_modules|\.git|archive)\\' }

if ($subFiles) {
 Write-Check "" "FAIL" "$($subFiles.Count) unmerged sub-manifest(s), run merge first"
 $fail++
 Write-Host " Files:" -ForegroundColor DarkGray
 $subFiles | Select-Object -First 5 | ForEach-Object {
 $relPath = $_.FullName.Replace($ProjectRoot, '.').Replace('\', '/')
 Write-Host " $relPath" -ForegroundColor DarkGray
 }
} else {
 Write-Check "No leftovers" "PASS" " All sub-manifests merged"
 $pass++
}

# ====== Summary ======
Write-Host "`n=== Preflight Summary ===" -ForegroundColor Cyan
Write-Host " PASS: $pass | WARN: $warn | FAIL: $fail" -ForegroundColor White

if ($fail -gt 0) {
 Write-Host "`n ⚠ Preflight FAILED -- Fix issues before starting Harness flow" -ForegroundColor Red
 Write-Host " Hint: Run .\harness-archive.ps1 -Mode fixup to merge leftovers" -ForegroundColor Yellow
 exit 1
} elseif ($warn -gt 0) {
 Write-Host "`n ⚡ Preflight WARNING -- $warn warnings, can proceed" -ForegroundColor Yellow
 exit 0
} else {
 Write-Host "`n ✅ Preflight ALL PASS -- Ready to start" -ForegroundColor Green
 exit 0
}
