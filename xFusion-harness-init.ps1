#!/usr/bin/env pwsh
<#
.SYNOPSIS
  xFusion Harness 1.0 Auto Init Script

.DESCRIPTION
  Automate: 1) CodeGraph  2) OpenSpec  3) Harness Plugin
  Supports CodeBuddy / Claude Code.

.PARAMETER Platform
  Target AI platform: codebuddy | claude

.PARAMETER Lang
  UI language: CN (default) | EN

.PARAMETER ProjectRoot
  Project root. Default: current directory

.PARAMETER SkipCodeGraph
  Skip CodeGraph

.PARAMETER SkipOpenSpec
  Skip OpenSpec

.PARAMETER SkipPlugin
  Skip Harness Plugin

.EXAMPLE
  .\xFusion-harness-init.ps1
  .\xFusion-harness-init.ps1 -Platform codebuddy
  .\xFusion-harness-init.ps1 -Platform claude -Lang EN
#>

#Requires -Version 5.1

param(
    [string]$Platform = "",

    [ValidateSet("CN", "EN")]
    [string]$Lang = "CN",

    [string]$ProjectRoot = $PWD,

    [switch]$SkipCodeGraph,

    [switch]$SkipOpenSpec,

    [switch]$SkipPlugin
)

# ============================================================
# Localization
# ============================================================
$msg = @{}
if ($Lang -eq "EN") {
    $msg = @{
        banner_title    = "xFusion Harness 1.0 Auto Init"
        banner_platform = "Platform"
        banner_project  = "Project"
        menu_title      = "xFusion Harness 1.0 Target Platform"
        menu_hint       = "[UP/DOWN] select  [ENTER] confirm"
        menu_exit       = "[ESC] Exit"
        menu_cancel     = "Cancelled."
        menu_selected   = "Selected"
        platform1_desc  = "CodeBuddy IDE / CLI (.codebuddy/)"
        platform2_desc  = "Claude Code CLI (.claude/)"
        invalid_plat    = "Invalid platform: {0} (valid: codebuddy, claude)"
        precheck        = "Pre-check: Environment"
        node_not_found  = "Node.js not found. Install Node.js >= {0}"
        node_too_old    = "Node.js {0} too old (need >= {1})"
        node_dl         = "Download: https://nodejs.org/en/download"
        node_ok         = "Node.js {0} (>= {1})"
        admin_yes       = "Admin rights: Yes"
        admin_no        = "Not running as admin, npm install -g may fail"
        cli_found       = "Platform CLI: {0} found"
        cli_not_found   = "{0} CLI not detected (not required, IDE can be used)"
        p1_title        = "Phase 1: CodeGraph"
        cg_skip         = "CodeGraph: skipped (-SkipCodeGraph)"
        cg_installed    = "CodeGraph CLI already installed"
        cg_installing   = "Installing CodeGraph CLI..."
        cg_install_ok   = "CodeGraph CLI installed"
        cg_install_fail = "CodeGraph CLI install failed"
        cg_mcp_reg      = "Registering MCP service..."
        cg_mcp_claude   = "CodeGraph MCP registered to Claude (~/.claude.json)"
        cg_mcp_fail     = "CodeGraph MCP registration failed"
        cg_mcp_exist    = ".mcp.json already has codegraph config, skip"
        cg_mcp_write    = "CodeGraph MCP config written to {0}"
        cg_idx_exist    = "CodeGraph project index exists, skip codegraph init"
        cg_idx_missing  = "CodeGraph index not found, run manually: codegraph init"
        p2_title        = "Phase 2: OpenSpec"
        os_skip         = "OpenSpec: skipped (-SkipOpenSpec)"
        os_installed    = "OpenSpec CLI already installed"
        os_installing   = "Installing OpenSpec CLI..."
        os_install_ok   = "OpenSpec CLI installed"
        os_install_fail = "OpenSpec CLI install failed"
        os_config       = "Pre-configuring OpenSpec expanded workflows..."
        os_config_skip  = "Config already has expanded workflows (profile=custom, 11 items), skip"
        os_config_ok    = "Global config: {0} (profile=custom, workflows=11)"
        os_exist        = "OpenSpec already initialized (openspec/ + skills), skip openspec init"
        os_extend       = "Skills missing, running openspec init (extend) to restore skills"
        os_extend_ok    = "OpenSpec extend done, skills restored"
        os_extend_fail  = "openspec init (extend) failed"
        os_first        = "First-time OpenSpec init (expanded workflows)"
        os_first_run    = "Running: openspec init --tools {0} --profile custom"
        os_first_ok     = "OpenSpec initialized (openspec/)"
        os_first_fail   = "openspec init failed"
        p3_title        = "Phase 3: Harness Plugin"
        pl_skip         = "Harness Plugin: skipped (-SkipPlugin)"
        pl_cfg_found    = "Found xFusion-harness-config/"
        pl_cfg_missing  = "xFusion-harness-config/ not found alongside the script"
        pl_cfg_hint     = "Please download the distribution zip and extract it"
        pl_target_new   = "Target {0}/ not present, deploying fresh..."
        pl_target_exist = "Target {0}/ already exists - choose how to proceed:"
        pl_opt_merge    = "[M]  Merge - add missing Harness files only (keep existing)"
        pl_opt_overwrite= "[O]  Overwrite - backup existing first, then full copy"
        pl_opt_skipconf = "[S]  Skip - keep existing, do nothing"
        pl_opt_abort    = "[A]  Abort - exit"
        pl_backup       = "Backing up existing {0}/ ..."
        pl_backup_ok    = "Backup created: {0}"
        pl_merge_res    = "Merge: {0} new, {1} existing skipped"
        pl_deploy_ok    = "Harness Plugin deployed to .{0}/"
        pl_agents_ok    = "Agents: installed"
        pl_agents_no    = "Agents: not found"
        pl_skills_ok    = "Skills: installed"
        pl_skills_no    = "Skills: not found"
        pl_settings_ok  = "settings.json: found"
        pl_settings_no  = "settings.json: not found"
        summary_title   = "Summary"
        s_complete      = "xFusion Harness 1.0 Init Complete!"
        s_platform      = "Platform"
        s_codegraph     = "CodeGraph"
        s_cg_index      = ".codegraph/ project index"
        s_cg_mcp_cb     = "MCP: .mcp.json"
        s_cg_mcp_cc     = "MCP: ~/.claude.json (auto-registered)"
        s_openspec      = "OpenSpec"
        s_os_wksp       = "openspec/ workspace"
        s_os_wf         = "workflows: 11 total (expanded)"
        s_plugin        = "Harness Plugin"
        s_next          = "Next Steps"
        s_step1         = "Restart CodeBuddy / Claude Code"
        s_step2         = "Run /xlink-harness:xfusion-pm to start PM"
        s_step3         = "Check .{0}/settings.json hooks config"
        s_ep_hint       = "Note: Ensure PowerShell ExecutionPolicy allows hook scripts"
        s_ep_cmd        = "You can run: Set-ExecutionPolicy -ExecutionPolicy RemoteSigned -Scope CurrentUser"
        script_fail     = "Script failed: {0}"
        script_stack    = "Stack: {0}"
        cmd_fail        = "Command failed"
    }
}
else {
    $msg = @{
        banner_title    = "xFusion Harness 1.0 一键初始化"
        banner_platform = "平台"
        banner_project  = "项目"
        menu_title      = "xFusion Harness 1.0 目标平台选择"
        menu_hint       = "[↑↓] 选择  [Enter] 确认"
        menu_exit       = "[ESC] 退出"
        menu_cancel     = "已取消。"
        menu_selected   = "已选择"
        platform1_desc  = "CodeBuddy IDE / CLI (.codebuddy/)"
        platform2_desc  = "Claude Code CLI (.claude/)"
        invalid_plat    = "无效的平台: {0}（可选值: codebuddy, claude）"
        precheck        = "预检: 环境校验"
        node_not_found  = "未检测到 Node.js，请安装 Node.js >= {0}"
        node_too_old    = "Node.js {0} 版本过低（需 >= {1}）"
        node_dl         = "下载: https://nodejs.org/zh-cn/download"
        node_ok         = "Node.js {0} (>= {1})"
        admin_yes       = "管理员权限: 是"
        admin_no        = "未以管理员身份运行，npm install -g 可能失败"
        cli_found       = "平台 CLI: {0} 已安装"
        cli_not_found   = "{0} CLI 未检测到（非必须，可通过 IDE 使用）"
        p1_title        = "阶段 1: CodeGraph 安装与配置"
        cg_skip         = "CodeGraph: 已跳过 (-SkipCodeGraph)"
        cg_installed    = "CodeGraph CLI 已安装"
        cg_installing   = "正在安装 CodeGraph CLI..."
        cg_install_ok   = "CodeGraph CLI 安装完成"
        cg_install_fail = "CodeGraph CLI 安装失败"
        cg_mcp_reg      = "正在注册 MCP 服务..."
        cg_mcp_claude   = "CodeGraph MCP 已注册到 Claude (~/.claude.json)"
        cg_mcp_fail     = "CodeGraph MCP 注册失败"
        cg_mcp_exist    = ".mcp.json 中已有 codegraph 配置，跳过"
        cg_mcp_write    = "CodeGraph MCP 配置已写入 {0}"
        cg_idx_exist    = "CodeGraph 项目索引已存在，跳过 codegraph init"
        cg_idx_missing  = "CodeGraph 项目索引不存在，请手动初始化: codegraph init"
        p2_title        = "阶段 2: OpenSpec 安装与初始化"
        os_skip         = "OpenSpec: 已跳过 (-SkipOpenSpec)"
        os_installed    = "OpenSpec CLI 已安装"
        os_installing   = "正在安装 OpenSpec CLI..."
        os_install_ok   = "OpenSpec CLI 安装完成"
        os_install_fail = "OpenSpec CLI 安装失败"
        os_config       = "正在预配置 OpenSpec expanded workflows..."
        os_config_skip  = "配置已有 expanded workflows (profile=custom, 11项)，跳过"
        os_config_ok    = "全局配置: {0} (profile=custom, workflows=11)"
        os_exist        = "OpenSpec 已初始化 (openspec/ + skills)，跳过 openspec init"
        os_extend       = "Skills 缺失，执行 openspec init (extend) 恢复 skills"
        os_extend_ok    = "OpenSpec extend 完成，skills 已恢复"
        os_extend_fail  = "openspec init (extend) 失败"
        os_first        = "首次初始化 OpenSpec (expanded workflows)"
        os_first_run    = "执行: openspec init --tools {0} --profile custom"
        os_first_ok     = "OpenSpec 初始化完成 (openspec/)"
        os_first_fail   = "openspec init 失败"
        p3_title        = "阶段 3: Harness Plugin 安装"
        pl_skip         = "Harness Plugin: 已跳过 (-SkipPlugin)"
        pl_cfg_found    = "已找到 xFusion-harness-config/"
        pl_cfg_missing  = "未找到 xFusion-harness-config/（脚本旁应存在此目录）"
        pl_cfg_hint     = "请重新下载分发 zip 并解压"
        pl_target_new   = "目标目录 {0}/ 不存在，开始全新部署..."
        pl_target_exist = "目标目录 {0}/ 已存在，请选择处理方式:"
        pl_opt_merge    = "[M]  合并 - 仅补充缺失的 Harness 文件（保留现有文件）"
        pl_opt_overwrite= "[O]  覆盖 - 先备份现有目录，再全量拷贝"
        pl_opt_skipconf = "[S]  跳过 - 保留现有配置，不做任何操作"
        pl_opt_abort    = "[A]  中止 - 退出"
        pl_backup       = "正在备份现有 {0}/ ..."
        pl_backup_ok    = "备份完成: {0}"
        pl_merge_res    = "合并结果: 新增 {0} 个，跳过 {1} 个（已存在）"
        pl_deploy_ok    = "Harness Plugin 已部署到 .{0}/"
        pl_agents_ok    = "Agents: 已安装"
        pl_agents_no    = "Agents: 未找到"
        pl_skills_ok    = "Skills: 已安装"
        pl_skills_no    = "Skills: 未找到"
        pl_settings_ok  = "settings.json: 已找到"
        pl_settings_no  = "settings.json: 未找到"
        summary_title   = "安装摘要"
        s_complete      = "xFusion Harness 1.0 初始化完成!"
        s_platform      = "平台"
        s_codegraph     = "CodeGraph"
        s_cg_index      = ".codegraph/ 项目索引"
        s_cg_mcp_cb     = "MCP: .mcp.json"
        s_cg_mcp_cc     = "MCP: ~/.claude.json（自动注册）"
        s_openspec      = "OpenSpec"
        s_os_wksp       = "openspec/ 工作空间"
        s_os_wf         = "workflows: 11 项全量 (expanded)"
        s_plugin        = "Harness Plugin"
        s_next          = "后续步骤"
        s_step1         = "重启 CodeBuddy / Claude Code"
        s_step2         = "输入 /xlink-harness:xfusion-pm 启动项目经理"
        s_step3         = "检查 .{0}/settings.json Hooks 配置"
        s_ep_hint       = "提示: 请确认 PowerShell ExecutionPolicy 允许运行 Hook 脚本"
        s_ep_cmd        = "可执行: Set-ExecutionPolicy -ExecutionPolicy RemoteSigned -Scope CurrentUser"
        script_fail     = "脚本执行出错: {0}"
        script_stack    = "堆栈: {0}"
        cmd_fail        = "命令执行失败"
    }
}

function L { param([string]$Key, [Parameter(ValueFromRemainingArguments=$true)][object[]]$FmtArgs) $s = $msg[$Key]; for ($i = 0; $i -lt $FmtArgs.Count; $i++) { $s = $s.Replace("{$i}", $FmtArgs[$i]) }; return $s }

# ============================================================
# Encoding & Error handling
# ============================================================
$OutputEncoding = [System.Text.Encoding]::UTF8
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$ErrorActionPreference = "Stop"
$ProgressPreference = "SilentlyContinue"

# ============================================================
# Constants
# ============================================================
$NODE_MIN_VERSION = [Version]"20.19.0"
$CODEGRAPH_PACKAGE = "@colbymchenry/codegraph"
$OPENSPEC_PACKAGE = "@fission-ai/openspec"

# ============================================================
# Platform selection (interactive when no -Platform given)
# ============================================================
if (-not $PSBoundParameters.ContainsKey('Platform') -or $Platform -eq "") {
    $platformList = @("codebuddy", "claude")
    $platformDesc = @( (L "platform1_desc"), (L "platform2_desc") )

    $selectedIdx = 0
    Write-Host ""
    Write-Host "  +---------------------------------------------+" -ForegroundColor Cyan
    Write-Host "  |     $(L 'menu_title')".PadRight(48) + "|" -ForegroundColor Cyan
    Write-Host "  |     $(L 'menu_hint')".PadRight(48) + "|" -ForegroundColor DarkGray
    Write-Host "  +---------------------------------------------+" -ForegroundColor Cyan
    Write-Host ""

    $menuStartTop = [Console]::CursorTop

    function Draw-Menu {
        param([int]$Selected)
        [Console]::CursorTop = $menuStartTop
        for ($i = 0; $i -lt $platformList.Count; $i++) {
            $marker = if ($i -eq $Selected) { "  > " } else { "    " }
            $line = ($marker + $platformList[$i] + "  -  " + $platformDesc[$i]).PadRight(78)
            if ($i -eq $Selected) {
                Write-Host $line -ForegroundColor Black -BackgroundColor Cyan
            }
            else {
                Write-Host $line -ForegroundColor White
            }
        }
        Write-Host ""
        Write-Host "  $(L 'menu_exit')" -ForegroundColor DarkGray
        Write-Host ""
    }

    Draw-Menu -Selected $selectedIdx

    $done = $false; $result = $null
    while (-not $done) {
        $key = [Console]::ReadKey($true)
        switch ($key.Key) {
            UpArrow {
                $selectedIdx = if ($selectedIdx -gt 0) { $selectedIdx - 1 } else { $platformList.Count - 1 }
                Draw-Menu -Selected $selectedIdx
            }
            DownArrow {
                $selectedIdx = if ($selectedIdx -lt $platformList.Count - 1) { $selectedIdx + 1 } else { 0 }
                Draw-Menu -Selected $selectedIdx
            }
            Enter   { $result = $platformList[$selectedIdx]; $done = $true }
            Escape  { $done = $true }
            D1      { if ($key.Modifiers -eq 0) { $result = $platformList[0]; $done = $true } }
            D2      { if ($key.Modifiers -eq 0) { $result = $platformList[1]; $done = $true } }
            NumPad1 { $result = $platformList[0]; $done = $true }
            NumPad2 { $result = $platformList[1]; $done = $true }
        }
    }

    if ($null -eq $result) { Write-Host "  $(L 'menu_cancel')" -ForegroundColor Yellow; Write-Host ""; exit 0 }
    $Platform = $result
    Write-Host ""; Write-Host "  $(L 'menu_selected'): $Platform" -ForegroundColor Cyan; Write-Host ""
}

# Validate platform
if ($Platform -notin @("codebuddy", "claude")) {
    Write-Host (L "invalid_plat" $Platform) -ForegroundColor Red; exit 1
}

# ============================================================
# Helper Functions
# ============================================================
function Write-Banner {
    Write-Host ""
    Write-Host "+=====================================================+" -ForegroundColor Cyan
    Write-Host ("|  " + (L "banner_title").PadRight(52) + "|") -ForegroundColor Cyan
    Write-Host "+-----------------------------------------------------+" -ForegroundColor Cyan
    Write-Host ("|  " + (L "banner_platform") + ": " + $Platform.PadRight(42) + "|") -ForegroundColor Cyan
    Write-Host ("|  " + (L "banner_project") + ":  " + $ProjectRoot.PadRight(42) + "|") -ForegroundColor Cyan
    Write-Host "+=====================================================+" -ForegroundColor Cyan
    Write-Host ""
}

function Write-StepHeader { param([string]$Title)
    Write-Host ""; Write-Host "========================================================" -ForegroundColor DarkGray
    Write-Host "  $Title" -ForegroundColor Yellow
    Write-Host "========================================================" -ForegroundColor DarkGray
}

function Write-Ok   { param([string]$M) Write-Host "  [OK] $M" -ForegroundColor Green }
function Write-Warn { param([string]$M) Write-Host "  [!!] $M" -ForegroundColor Yellow }
function Write-Fail { param([string]$M) Write-Host "  [XX] $M" -ForegroundColor Red }
function Write-Info { param([string]$M) Write-Host "  [..] $M" -ForegroundColor Gray }

function Test-CommandExists { param([string]$C) return (Get-Command $C -ErrorAction SilentlyContinue) -ne $null }

function Test-Admin {
    $id = [Security.Principal.WindowsIdentity]::GetCurrent()
    return (New-Object Security.Principal.WindowsPrincipal($id)).IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)
}

function Invoke-NodeCommand { param([string]$Command, [string]$ErrorMsg = (L "cmd_fail"))
    $prevEAP = $ErrorActionPreference; $ErrorActionPreference = "Continue"
    try { $null = Invoke-Expression $Command 2>&1; if ($LASTEXITCODE -ne 0) { Write-Fail "$ErrorMsg (exit: $LASTEXITCODE)"; exit 1 } }
    finally { $ErrorActionPreference = $prevEAP }
}

function Test-NodeVersion {
    try { $out = node --version 2>&1; if ($LASTEXITCODE -ne 0) { return $false, $null }
          $v = [Version]($out -replace 'v',''); return ($v -ge $NODE_MIN_VERSION), $v }
    catch { return $false, $null }
}

function Test-McpJsonHasCodegraph { param([string]$Path)
    if (-not (Test-Path $Path)) { return $false }
    try { $raw = Get-Content $Path -Raw -Encoding UTF8; $s = $raw -replace '(?m)//.*$','' -replace '(?s)/\*.*?\*/',''
          $c = $s | ConvertFrom-Json
          return ($c.PSObject.Properties.Name -contains "mcpServers") -and ($c.mcpServers.PSObject.Properties.Name -contains "codegraph")
    } catch { return $false }
}

function Write-McpJson { param([string]$Path)
    $snip = @'
{
  "mcpServers": {
    "codegraph": {
      "type": "stdio",
      "command": "codegraph",
      "args": ["serve", "--mcp"]
    }
  }
}
'@
    if (Test-Path $Path) {
        $raw = Get-Content $Path -Raw -Encoding UTF8; $s = $raw -replace '(?m)//.*$','' -replace '(?s)/\*.*?\*/',''
        $ex = $s | ConvertFrom-Json
        $ex.mcpServers | Add-Member -Name "codegraph" -Value @{type="stdio";command="codegraph";args=@("serve","--mcp")} -MemberType NoteProperty -Force
        $ex | ConvertTo-Json -Depth 3 | Set-Content $Path -Encoding UTF8
    } else { Set-Content $Path -Value $snip -Encoding UTF8 }
}

# ============================================================
# Main
# ============================================================
Push-Location $ProjectRoot
try {
    Write-Banner

    # --------------------- Pre-checks ----------------------
    Write-StepHeader (L "precheck")

    $nodeOk, $nodeVersion = Test-NodeVersion
    if (-not $nodeOk) {
        if ($null -eq $nodeVersion) { Write-Fail (L "node_not_found" $NODE_MIN_VERSION) }
        else { Write-Fail (L "node_too_old" $nodeVersion $NODE_MIN_VERSION) }
        Write-Info (L "node_dl"); exit 1
    }
    Write-Ok (L "node_ok" $nodeVersion $NODE_MIN_VERSION)

    if (Test-Admin) { Write-Ok (L "admin_yes") } else { Write-Warn (L "admin_no") }

    $cliName = if ($Platform -eq "codebuddy") { "codebuddy" } else { "claude" }
    if (Test-CommandExists $cliName) { Write-Ok (L "cli_found" $cliName) } else { Write-Warn (L "cli_not_found" $cliName) }

    # --------------------- Phase 1: CodeGraph --------------
    Write-StepHeader (L "p1_title")
    if ($SkipCodeGraph) { Write-Warn (L "cg_skip") }
    else {
        if (Test-CommandExists "codegraph") { Write-Ok (L "cg_installed") }
        else {
            Write-Info (L "cg_installing")
            Invoke-NodeCommand "npm install -g $CODEGRAPH_PACKAGE" (L "cg_install_fail")
            Write-Ok (L "cg_install_ok")
        }
        Write-Info (L "cg_mcp_reg")
        if ($Platform -eq "claude") {
            Invoke-NodeCommand "codegraph install -t claude -l global -y --no-permissions" (L "cg_mcp_fail")
            Write-Ok (L "cg_mcp_claude")
        }
        elseif ($Platform -eq "codebuddy") {
            $mcpPath = Join-Path $ProjectRoot ".mcp.json"
            if (Test-McpJsonHasCodegraph $mcpPath) { Write-Ok (L "cg_mcp_exist") }
            else { Write-McpJson $mcpPath; Write-Ok (L "cg_mcp_write" $mcpPath) }
        }
        $dbPath = Join-Path $ProjectRoot ".codegraph/codegraph.db"
        if (Test-Path $dbPath) { Write-Ok (L "cg_idx_exist") }
        else { Write-Info (L "cg_idx_missing") }
    }

    # --------------------- Phase 2: OpenSpec ---------------
    Write-StepHeader (L "p2_title")
    if ($SkipOpenSpec) { Write-Warn (L "os_skip") }
    else {
        if (Test-CommandExists "openspec") { Write-Ok (L "os_installed") }
        else {
            Write-Info (L "os_installing")
            Invoke-NodeCommand "npm install -g $OPENSPEC_PACKAGE" (L "os_install_fail")
            Write-Ok (L "os_install_ok")
        }
        Write-Info (L "os_config")
        $osCfgDir = Join-Path $env:APPDATA "openspec"; $osCfgFile = Join-Path $osCfgDir "config.json"
        New-Item -ItemType Directory -Force -Path $osCfgDir | Out-Null
        $needWrite = $true
        if (Test-Path $osCfgFile) {
            try {
                $ex = [System.IO.File]::ReadAllText($osCfgFile) | ConvertFrom-Json
                if ($ex.profile -eq "custom" -and $ex.workflows.Count -eq 11 -and ($ex.workflows -contains "onboard")) {
                    Write-Ok (L "os_config_skip"); $needWrite = $false
                }
            } catch {}
        }
        if ($needWrite) {
            @{profile="custom";workflows=@("propose","explore","apply","sync","archive","new","continue","ff","verify","bulk-archive","onboard");delivery="both"} | ConvertTo-Json -Depth 4 | Set-Content $osCfgFile -Encoding UTF8 -Force
            Write-Ok (L "os_config_ok" $osCfgFile)
        }
        $osConfig = Join-Path $ProjectRoot "openspec\config.yaml"
        $osSkillDir = Join-Path $ProjectRoot ".$Platform\skills\openspec-new-change"
        if (Test-Path $osConfig) {
            if (Test-Path $osSkillDir) { Write-Ok (L "os_exist") }
            else {
                Write-Ok (L "os_extend")
                Invoke-NodeCommand "openspec init --tools $Platform" (L "os_extend_fail")
                Write-Ok (L "os_extend_ok")
            }
        }
        else {
            Write-Info (L "os_first"); Write-Info (L "os_first_run" $Platform)
            Invoke-NodeCommand "openspec init --tools $Platform --profile custom" (L "os_first_fail")
            Write-Ok (L "os_first_ok")
        }
    }

    # --------------------- Phase 3: Harness Plugin ---------
    Write-StepHeader (L "p3_title")
    if ($SkipPlugin) { Write-Warn (L "pl_skip") }
    else {
        # Find config source alongside the script
        $scriptDir = Split-Path $PSCommandPath -Parent
        $configDir = Join-Path $scriptDir "xFusion-harness-config"
        Write-Info (L "pl_cfg_found")
        if (-not (Test-Path $configDir)) {
            Write-Fail (L "pl_cfg_missing")
            Write-Info (L "pl_cfg_hint")
            exit 1
        }

        $srcDir   = Join-Path $configDir ".$Platform"
        $targetDir = Join-Path $ProjectRoot ".$Platform"

        # 检测 Harness 专属标记，区分"已有 Harness"和"首次安装/空壳"
        $hasHarnessAgents = Test-Path (Join-Path $targetDir "agents")
        $hasHarnessPm     = Test-Path (Join-Path $targetDir "skills\xfusion-pm\SKILL.md")
        $hasHarnessConfig = $hasHarnessAgents -and $hasHarnessPm

        if (-not $hasHarnessConfig) {
            # 首次安装或 OpenSpec 已创建的空目录 → 直接拷贝，不弹菜单
            Write-Info (L "pl_target_new" ".$Platform")
            Copy-Item -Path $srcDir -Destination $ProjectRoot -Recurse -Force
            Write-Ok (L "pl_deploy_ok" $Platform)
        }
        else {
            # 已有 Harness 配置 → 交互式菜单
            Write-Host ""
            Write-Host "  $(L 'pl_target_exist' ".$Platform")" -ForegroundColor Cyan
            Write-Host "    $(L 'pl_opt_merge')" -ForegroundColor White
            Write-Host "    $(L 'pl_opt_overwrite')" -ForegroundColor White
            Write-Host "    $(L 'pl_opt_skipconf')" -ForegroundColor White
            Write-Host "    $(L 'pl_opt_abort')" -ForegroundColor White
            Write-Host ""

            $choiceDone = $false
            while (-not $choiceDone) {
                $k = [Console]::ReadKey($true)
                switch ($k.Key) {
                    ([ConsoleKey]::M) {
                        # Merge: add missing files only
                        $added = 0; $skipped = 0
                        $srcItems = Get-ChildItem $srcDir -Recurse
                        foreach ($item in $srcItems) {
                            $relPath = $item.FullName.Substring($srcDir.Length + 1)
                            $targetItem = Join-Path $targetDir $relPath
                            if (-not (Test-Path $targetItem)) {
                                if ($item.PSIsContainer) {
                                    $null = New-Item -ItemType Directory -Path $targetItem -Force
                                } else {
                                    $parentDir = Split-Path $targetItem -Parent
                                    $null = New-Item -ItemType Directory -Path $parentDir -Force
                                    Copy-Item -Path $item.FullName -Destination $targetItem -Force
                                }
                                $added++
                            } else { $skipped++ }
                        }
                        Write-Ok (L "pl_merge_res" $added $skipped)
                        $choiceDone = $true
                    }
                    ([ConsoleKey]::O) {
                        # Overwrite: 直接覆盖写入，不备份
                        Copy-Item -Path $srcDir -Destination $ProjectRoot -Recurse -Force
                        Write-Ok (L "pl_deploy_ok" $Platform)
                        $choiceDone = $true
                    }
                    ([ConsoleKey]::S) {
                        Write-Warn (L "pl_opt_skipconf")
                        $choiceDone = $true
                    }
                    ([ConsoleKey]::A) {
                        Write-Host "  $(L 'menu_cancel')" -ForegroundColor Yellow
                        exit 0
                    }
                }
            }
        }

        # Post-deploy validation
        $vr = Join-Path $ProjectRoot ".$Platform"
        if (Test-Path (Join-Path $vr "agents"))       { Write-Ok (L "pl_agents_ok") }   else { Write-Warn (L "pl_agents_no") }
        if (Test-Path (Join-Path $vr "skills"))       { Write-Ok (L "pl_skills_ok") }   else { Write-Warn (L "pl_skills_no") }
        if (Test-Path (Join-Path $vr "settings.json")) { Write-Ok (L "pl_settings_ok") } else { Write-Warn (L "pl_settings_no") }

        # 清理已部署完成的配置源目录
        if (Test-Path $configDir) {
            Remove-Item $configDir -Recurse -Force -ErrorAction SilentlyContinue
            Write-Info "已清理 xFusion-harness-config/"
        }
    }

    # --------------------- Summary -------------------------
    Write-StepHeader (L "summary_title")
    Write-Host ""
    $W = 52  # inner width between borders
    function P { param($s, $w=$W) $vw = 0; foreach($c in $s.ToCharArray()) { $vw += if ([int]$c -gt 127) { 2 } else { 1 } }; return $s + (" " * ($w - $vw)) }
    Write-Host "+=====================================================+" -ForegroundColor Green
    Write-Host ("|  " + (P (L "s_complete")) + " |") -ForegroundColor Green
    Write-Host "+=====================================================+" -ForegroundColor Green
    Write-Host ("|  " + (P ((L "s_platform") + ": " + $Platform)) + " |") -ForegroundColor Green
    Write-Host "|                                                      |" -ForegroundColor Green
    Write-Host ("|  " + (P (L "s_codegraph")) + " |") -ForegroundColor Green
    Write-Host ("|    " + (P (L "s_cg_index") 50) + " |") -ForegroundColor Green
    $mcpLine = if ($Platform -eq "claude") { (L "s_cg_mcp_cc") } else { (L "s_cg_mcp_cb") }
    Write-Host ("|    " + (P $mcpLine 50) + " |") -ForegroundColor Green
    Write-Host "|                                                      |" -ForegroundColor Green
    Write-Host ("|  " + (P (L "s_openspec")) + " |") -ForegroundColor Green
    Write-Host ("|    " + (P (L "s_os_wksp") 50) + " |") -ForegroundColor Green
    Write-Host ("|    " + (P (L "s_os_wf") 50) + " |") -ForegroundColor Green
    Write-Host "|                                                      |" -ForegroundColor Green
    Write-Host ("|  " + (P (L "s_plugin")) + " |") -ForegroundColor Green
    $pf = ".$Platform"
    Write-Host ("|    " + (P "$pf/agents/ (5)" 50) + " |") -ForegroundColor Green
    Write-Host ("|    " + (P "$pf/skills/ (xfusion-pm)" 50) + " |") -ForegroundColor Green
    Write-Host ("|    " + (P "$pf/rules/ (6)" 50) + " |") -ForegroundColor Green
    Write-Host ("|    " + (P "$pf/hooks/scripts/ (10)" 50) + " |") -ForegroundColor Green
    Write-Host "+=====================================================+" -ForegroundColor Green
    Write-Host ("|  " + (P (L "s_next")) + " |") -ForegroundColor Green
    Write-Host ("|  1. " + (P (L "s_step1") 48) + " |") -ForegroundColor Green
    Write-Host ("|  2. " + (P (L "s_step2") 48) + " |") -ForegroundColor Green
    Write-Host ("|  3. " + (P ((L "s_step3" $Platform)) 48) + " |") -ForegroundColor Green
    Write-Host "+=====================================================+" -ForegroundColor Green
    Write-Host ""
    Write-Warn (L "s_ep_hint"); Write-Info (L "s_ep_cmd")
}
catch {
    Write-Fail "$($msg['script_fail']) $_"
    Write-Info "$($msg['script_stack']) $($_.ScriptStackTrace)"
    exit 1
}
finally { Pop-Location }
