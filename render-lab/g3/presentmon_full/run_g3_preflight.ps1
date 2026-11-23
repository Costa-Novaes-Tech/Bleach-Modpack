$ErrorActionPreference = "Stop"
$FullDir = "C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab\render-lab\g3\presentmon_full"
$Helper = Join-Path $FullDir "presentmon_helper_full.ps1"
$Launcher = Join-Path $FullDir "launch_g3_profile_mc.py"

$isAdmin = ([Security.Principal.WindowsPrincipal][Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)
if ($isAdmin) {
    throw "Execute run_g3_preflight.ps1 no PowerShell normal (nao elevado) para manter Python/Minecraft sem elevacao."
}

$RunId = "preflight_" + (Get-Date -Format "yyyyMMdd_HHmmss")
$RunDir = Join-Path $FullDir $RunId
$QueueDir = Join-Path $RunDir "ipc"
$RawDir = Join-Path $RunDir "raw"
$ReadyFlag = Join-Path $QueueDir "helper_ready.flag"
$StopFlag = Join-Path $QueueDir "suite_finished.flag"

New-Item -ItemType Directory -Force -Path $RunDir, $QueueDir, $RawDir | Out-Null
Write-Host "[$RunId] Pre-flight output: $RunDir"

$HelperArgs = "-NoProfile -ExecutionPolicy Bypass -File `"$Helper`" -QueueDir `"$QueueDir`" -RawDir `"$RawDir`" -MaxRuntimeMinutes 15"
$HelperProc = Start-Process -FilePath "powershell.exe" -Verb RunAs -ArgumentList $HelperArgs -PassThru
$Status = "FAILED"
$Reason = $null
$HelperClosedCleanly = $false

try {
    $deadline = (Get-Date).AddSeconds(60)
    while (!(Test-Path -LiteralPath $ReadyFlag)) {
        if ($HelperProc.HasExited) { throw "PresentMon helper exited early ($($HelperProc.ExitCode))" }
        if ((Get-Date) -gt $deadline) { throw "Timed out waiting for PresentMon helper ready flag" }
        Start-Sleep -Milliseconds 400
    }

    Write-Host "[$RunId] Check 1/2: 01_vanilla_oculus_off (10s, A_vila_dia)..."
    & python "`"$Launcher`"" --run-dir "`"$RunDir`"" --profile "01_vanilla_oculus_off" --timed 10 --scenarios "A_vila_dia" --reps 1 --rep-start 1 --tag "preflight"
    if ($LASTEXITCODE -ne 0) { throw "Pre-flight 01_vanilla_oculus_off failed (exit=$LASTEXITCODE)" }

    Start-Sleep -Seconds 3
    Write-Host "[$RunId] Check 2/2: 04_g2_light (10s, A_vila_dia)..."
    & python "`"$Launcher`"" --run-dir "`"$RunDir`"" --profile "04_g2_light" --timed 10 --scenarios "A_vila_dia" --reps 1 --rep-start 1 --tag "preflight"
    if ($LASTEXITCODE -ne 0) { throw "Pre-flight 04_g2_light failed (exit=$LASTEXITCODE)" }

    $Status = "SUCCESS"
}
catch {
    $Status = "FAILED"
    $Reason = $_.Exception.Message
    Write-Error "Preflight failed: $Reason"
}
finally {
    Set-Content -Path $StopFlag -Value "DONE $(Get-Date -Format o)" -Encoding UTF8
    if ($null -ne $HelperProc -and -not $HelperProc.HasExited) {
        $HelperClosedCleanly = $HelperProc.WaitForExit(30000)
    } elseif ($null -ne $HelperProc) {
        $HelperClosedCleanly = ($HelperProc.ExitCode -eq 0)
    }
    [PSCustomObject]@{
        run_id                = $RunId
        status                = $Status
        reason                = $Reason
        helper_closed_cleanly = $HelperClosedCleanly
        finished_at           = (Get-Date -Format o)
    } | ConvertTo-Json -Depth 4 | Set-Content -Path (Join-Path $RunDir "preflight_result.json") -Encoding UTF8
    Write-Host "[$RunId] Pre-flight status=$Status helper_closed_cleanly=$HelperClosedCleanly"
}
