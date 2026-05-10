#!/usr/bin/env pwsh
<#
.SYNOPSIS
 Safety Hook (PreToolUse - Bash)
 Blocks dangerous commands like force push, hard reset, rm -rf on system dirs.

.DESCRIPTION
 v2 (2026-06-18):
 - Platform detection: Claude Code uses tool_input.command, CodeBuddy uses args.command.
 - Claude Code responds with hookSpecificOutput deny, exit 0.
   (exit 1 causes Claude Code to show generic "Error" message)
 - CodeBuddy responds with error object and exit 1.
#>

# Global error trap: any unexpected script failure -> allow, never block
trap { Write-HookDecision -Decision 'allow' }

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

# ========== Parse stdin JSON (force UTF-8 to handle emoji/non-ASCII) ==========
try {
    $enc = [Console]::InputEncoding
    [Console]::InputEncoding = [System.Text.Encoding]::UTF8
    $raw = [Console]::In.ReadToEnd()
    [Console]::InputEncoding = $enc
} catch {
    # Fallback: PowerShell 5.1 console-less environments
    $raw = $input | Out-String
}
try {
 $payload = $raw | ConvertFrom-Json
} catch {
 Write-HookDecision -Decision 'allow'
}

# Platform detection: Claude Code uses tool_input.command, CodeBuddy uses args.command
$commandStr = $payload.tool_input.command
if (-not $commandStr) { $commandStr = $payload.args.command }

if (-not $commandStr) {
 Write-HookDecision -Decision 'allow'
}

# ========== Forbidden patterns (block) ==========
$forbidden = @(
 @{ pattern = 'git push.*--force'; reason = 'Blocked: git push --force is destructive, use git push --force-with-lease instead' }
 @{ pattern = 'git commit.*--no-verify'; reason = 'Blocked: git commit --no-verify skips hooks' }
 @{ pattern = 'git reset.*--hard'; reason = 'Blocked: git reset --hard discards uncommitted changes' }
 @{ pattern = 'git checkout.*--\s*\.'; reason = 'Blocked: git checkout -- . discards all local changes' }
 @{ pattern = 'rm\s+(-rf?)\s+.*(?:etc|bin|boot|dev|proc|sys|Windows|System32)'; reason = 'Blocked: rm on system directories' }
 @{ pattern = 'rm\s+(-rf?)\s+\.git'; reason = 'Blocked: rm -rf .git destroys repository' }
 @{ pattern = 'npm publish'; reason = 'Blocked: npm publish should only be done manually' }
)

foreach ($rule in $forbidden) {
 if ($commandStr -match $rule.pattern) {
 Write-HookDecision -Decision 'block' -Event 'PreToolUse' -Message "[Safety Block] $($rule.reason)`nTo override, disable this Hook in settings.json."
 }
}

# ========== Platform compatibility (block - CMD/Linux mismatch, P0) ==========
# Linux commands on Windows CMD pollute the filesystem:
#   "2>$null" → CMD creates a literal file named "$null"
#   "mkdir -p" → CMD creates a directory named "-p"
$platformMismatch = @(
 @{
  pattern = '[12]?\s*>\s*\$null'
  reason = 'Windows CMD does not recognize $null. Redirect "2>$null" creates a literal file named "$null". Use "2>nul" (CMD) or "2>&1 | Out-Null" (PowerShell) instead.'
  fixCmd = 'nul'
 }
 @{
  pattern = '>\s*\$null\b'
  reason = 'Windows CMD redirect to $null creates a literal file. Use ">nul" instead.'
  fixCmd = 'nul'
 }
 @{
  pattern = 'mkdir\s+-p\b'
  reason = 'Windows CMD mkdir does not support -p flag. It creates a directory literally named "-p". CMD mkdir creates parent dirs automatically — just remove "-p".'
  fixNoFlag = $true
 }
 @{
  pattern = 'mkdir\s+--parents\b'
  reason = 'Windows CMD mkdir does not support --parents flag. CMD mkdir creates parent dirs by default.'
  fixNoFlag = $true
 }
)

foreach ($rule in $platformMismatch) {
 if ($commandStr -match $rule.pattern) {
  $suggestion = "Fix: "
  if ($rule.fixCmd) {
   $corrected = $commandStr -replace '\$null', $rule.fixCmd
   $suggestion += """$corrected"""
  } elseif ($rule.fixNoFlag) {
   $corrected = $commandStr -replace '\s+-p\b', '' -replace '\s+--parents\b', ''
   $suggestion += """$corrected"""
  }
  Write-HookDecision -Decision 'block' -Event 'PreToolUse' -Message "[Platform Mismatch — P0] $($rule.reason)`n$suggestion"
 }
}

# ========== Warning patterns (warn but allow) ==========
$warnings = @()
$warnPatterns = @(
 @{ pattern = '^\s*rm\s+(-rf?)'; reason = 'Warning: rm -rf detected' }
 @{ pattern = 'git push.*-f\b'; reason = 'Warning: git push with -f flag detected' }
 @{ pattern = 'npm (uninstall|remove)'; reason = 'Warning: npm package removal detected' }
 @{ pattern = 'mvn (clean|deploy).*-U\b'; reason = 'Warning: Maven with force update flag' }
)

foreach ($rule in $warnPatterns) {
 if ($commandStr -match $rule.pattern) { $warnings += $rule.reason }
}

if ($warnings.Count -gt 0) {
 Write-HookDecision -Decision 'warn' -Message ("[Safety Warning] " + ($warnings -join '; '))
}

Write-HookDecision -Decision 'allow'
