$ErrorActionPreference = "Stop"
$PilotDir = "C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab\render-lab\g3\presentmon_pilot"
$ProfileDir = "C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab\build\g3-presentmon-profile"
$Launcher = Join-Path $PilotDir "launch_pilot_mc.py"
$Helper = Join-Path $PilotDir "presentmon_helper_3x60.ps1"
$Analyzer = Join-Path $PilotDir "analyze_pilot_3x60.py"
$StateFile = Join-Path $PilotDir "pilot_state.json"
$DoneFlag = Join-Path $PilotDir "pilot_done.flag"

$RunId = "pilot3x60_" + (Get-Date -Format "yyyyMMdd_HHmmss")
$RunDir = Join-Path $PilotDir $RunId
$RawDir = Join-Path $RunDir "raw"
$LogsDir = Join-Path $RunDir "logs"
$HelperMetaFile = Join-Path $RunDir "helper_meta.json"
$OrchMetaFile = Join-Path $RunDir "orchestrator_meta.json"

New-Item -ItemType Directory -Force -Path $RawDir, $LogsDir | Out-Null

$isAdmin = ([Security.Principal.WindowsPrincipal][Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)
if ($isAdmin) {
    throw "Execute run_pilot_3x60.ps1 no PowerShell normal (nao elevado) para manter Python/Minecraft sem elevacao."
}

$LauncherProc = $null
$TargetPid = $null
$McClosedCleanly = $false
$McExitCode = $null

try {
    foreach ($f in @($StateFile, $DoneFlag)) {
        if (Test-Path $f) { Remove-Item $f -Force }
    }

    Write-Host "[$RunId] Starting Minecraft pilot as standard user on interactive desktop..."
    $LauncherOut = Join-Path $LogsDir "launcher.stdout.txt"
    $LauncherErr = Join-Path $LogsDir "launcher.stderr.txt"
    $LauncherProc = Start-Process -FilePath "python" -ArgumentList "`"$Launcher`"" -PassThru -NoNewWindow `
        -RedirectStandardOutput $LauncherOut -RedirectStandardError $LauncherErr

    $deadline = (Get-Date).AddSeconds(180)
    while (!(Test-Path $StateFile)) {
        if ($LauncherProc.HasExited) {
            throw "launch_pilot_mc.py exited early with code $($LauncherProc.ExitCode)"
        }
        if ((Get-Date) -gt $deadline) {
            throw "Timed out waiting for MINECRAFT_READY (pilot_state.json)"
        }
        Start-Sleep -Seconds 1
    }

    $State = Get-Content $StateFile -Raw | ConvertFrom-Json
    $TargetPid = [int]$State.pid

    $ProcInfo = Get-CimInstance Win32_Process -Filter "ProcessId = $TargetPid" -ErrorAction Stop
    if ($null -eq $ProcInfo -or $ProcInfo.Name -notin @("java.exe", "javaw.exe") -or ($ProcInfo.CommandLine -notmatch "g3-presentmon-profile")) {
        throw "PID validation failed for $TargetPid ($($ProcInfo.Name))"
    }

    Write-Host "[$RunId] MINECRAFT_READY pid=$TargetPid. Requesting ONE temporary UAC prompt for PresentMon 3x60s helper..."
    $HelperArgs = "-NoProfile -ExecutionPolicy Bypass -File `"$Helper`" -TargetPid $TargetPid -RunId `"$RunId`" -RawDir `"$RawDir`" -HelperMetaFile `"$HelperMetaFile`""
    Start-Process -FilePath "powershell.exe" -Verb RunAs -ArgumentList $HelperArgs -Wait
}
finally {
    Set-Content -Path $DoneFlag -Value "TERMINATED run_id=$RunId at=$(Get-Date -Format o)" -Encoding UTF8
    if ($null -ne $LauncherProc) {
        if (-not $LauncherProc.HasExited) {
            $McClosedCleanly = $LauncherProc.WaitForExit(30000)
        } else {
            $McClosedCleanly = $true
        }
        if ($LauncherProc.HasExited) {
            $McExitCode = $LauncherProc.ExitCode
        }
    }

    foreach ($cfg in @(
        @{ src = (Join-Path $ProfileDir "logs\latest.log"); dst = (Join-Path $LogsDir "minecraft.latest.log") },
        @{ src = (Join-Path $ProfileDir "config\oculus.properties"); dst = (Join-Path $LogsDir "oculus.properties") },
        @{ src = (Join-Path $ProfileDir "shaderpacks\BleachGraphicsLab-G2.txt"); dst = (Join-Path $LogsDir "BleachGraphicsLab-G2.txt") },
        @{ src = (Join-Path $ProfileDir "options.txt"); dst = (Join-Path $LogsDir "options.txt") }
    )) {
        if (Test-Path $cfg.src) { Copy-Item $cfg.src $cfg.dst -Force }
    }

    [PSCustomObject]@{
        run_id                         = $RunId
        orchestrator_is_elevated       = $false
        mc_launched_without_elevation  = $true
        target_pid                     = $TargetPid
        mc_closed_cleanly              = $McClosedCleanly
        mc_exit_code                   = $McExitCode
        finished_at                    = (Get-Date -Format o)
    } | ConvertTo-Json -Depth 4 | Set-Content -Path $OrchMetaFile -Encoding UTF8

    if (Test-Path $HelperMetaFile) {
        & python "`"$Analyzer`"" "`"$RunDir`""
    } else {
        Write-Warning "helper_meta.json was not created; skipping analysis."
    }
    Write-Host "[$RunId] Finished. Artifacts in $RunDir"
}
