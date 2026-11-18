$ErrorActionPreference = "Stop"
$FullDir = "C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab\render-lab\g3\presentmon_full"
$Helper = Join-Path $FullDir "presentmon_helper_full.ps1"
$Launcher = Join-Path $FullDir "launch_g3_profile_mc.py"
$Analyzer = Join-Path $FullDir "analyze_g3_presentmon_full.py"

$isAdmin = ([Security.Principal.WindowsPrincipal][Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)
if ($isAdmin) {
    throw "Execute run_g3_presentmon_full.ps1 no PowerShell normal (nao elevado) para manter Python/Minecraft sem elevacao."
}

$RunId = "g3_full_" + (Get-Date -Format "yyyyMMdd_HHmmss")
$RunDir = Join-Path $FullDir $RunId
$QueueDir = Join-Path $RunDir "ipc"
$RawDir = Join-Path $RunDir "raw"
$ReadyFlag = Join-Path $QueueDir "helper_ready.flag"
$StopFlag = Join-Path $QueueDir "suite_finished.flag"

New-Item -ItemType Directory -Force -Path $RunDir, $QueueDir, $RawDir | Out-Null
Write-Host "[$RunId] Output directory: $RunDir"
Write-Host "[$RunId] Requesting ONE UAC elevation for PresentMon helper (only PresentMon runs elevated)..."

$HelperArgs = "-NoProfile -ExecutionPolicy Bypass -File `"$Helper`" -QueueDir `"$QueueDir`" -RawDir `"$RawDir`" -MaxRuntimeMinutes 95"
$HelperProc = Start-Process -FilePath "powershell.exe" -Verb RunAs -ArgumentList $HelperArgs -PassThru
$SuiteStatus = "FAILED"
$SuiteError = $null

# Balanced 3-round counterbalanced schedule across the 4 profiles to track temporal drift
$Schedule = @(
    @{ round = 1; rep = 1; order = @("01_vanilla_oculus_off", "02_complementary_potato", "03_g2_minimum", "04_g2_light") },
    @{ round = 2; rep = 2; order = @("04_g2_light", "03_g2_minimum", "02_complementary_potato", "01_vanilla_oculus_off") },
    @{ round = 3; rep = 3; order = @("02_complementary_potato", "04_g2_light", "01_vanilla_oculus_off", "03_g2_minimum") }
)

try {
    $deadline = (Get-Date).AddSeconds(60)
    while (!(Test-Path -LiteralPath $ReadyFlag)) {
        if ($HelperProc.HasExited) { throw "PresentMon helper exited early with code $($HelperProc.ExitCode)" }
        if ((Get-Date) -gt $deadline) { throw "Timed out waiting for PresentMon helper ready flag" }
        Start-Sleep -Milliseconds 400
    }
    Write-Host "[$RunId] PresentMon helper ready."

    # Mandatory fail-closed pre-flight gate before starting the 48-capture suite
    Write-Host "[$RunId] Pre-flight gate 1/2: 01_vanilla_oculus_off (10s, A_vila_dia)..."
    & python "`"$Launcher`"" --run-dir "`"$RunDir`"" --profile "01_vanilla_oculus_off" --timed 10 --scenarios "A_vila_dia" --reps 1 --rep-start 1 --tag "preflight" --setup-campfires
    if ($LASTEXITCODE -ne 0) { throw "Pre-flight 01_vanilla_oculus_off failed (exit=$LASTEXITCODE); aborting before 48-capture suite." }

    Start-Sleep -Seconds 3
    Write-Host "[$RunId] Pre-flight gate 2/2: 04_g2_light (10s, A_vila_dia)..."
    & python "`"$Launcher`"" --run-dir "`"$RunDir`"" --profile "04_g2_light" --timed 10 --scenarios "A_vila_dia" --reps 1 --rep-start 1 --tag "preflight"
    if ($LASTEXITCODE -ne 0) { throw "Pre-flight 04_g2_light failed (exit=$LASTEXITCODE); aborting before 48-capture suite." }

    Write-Host "[$RunId] Pre-flight PASSED. Starting balanced 3-round x 4-profile x 4-scenario (48 x 60s) matrix..."
    foreach ($blk in $Schedule) {
        $rNum = $blk.round
        $repNum = $blk.rep
        Write-Host "[$RunId] === Round $rNum / 3 (rep=$repNum, order=$($blk.order -join ' -> ')) ==="
        foreach ($prof in $blk.order) {
            Start-Sleep -Seconds 10  # Inter-profile pause (logged; does not guarantee absence of thermal drift)
            Write-Host "[$RunId] Round $rNum | Profile: $prof ..."
            & python "`"$Launcher`"" --run-dir "`"$RunDir`"" --profile $prof --round $rNum --timed 60 --reps 1 --rep-start $repNum
            if ($LASTEXITCODE -ne 0) {
                throw "Round $rNum / Profile $prof failed with exit code $LASTEXITCODE; aborting suite."
            }
        }
    }

    $SuiteStatus = "SUCCESS"
    Write-Host "[$RunId] Balanced 48-capture suite completed."
}
catch {
    $SuiteStatus = "FAILED"
    $SuiteError = $_.Exception.Message
    Write-Error "Suite aborted: $SuiteError"
}
finally {
    Set-Content -Path $StopFlag -Value "DONE $(Get-Date -Format o)" -Encoding UTF8
    $HelperClosedCleanly = $false
    if ($null -ne $HelperProc -and -not $HelperProc.HasExited) {
        $HelperClosedCleanly = $HelperProc.WaitForExit(30000)
    } elseif ($null -ne $HelperProc) {
        $HelperClosedCleanly = ($HelperProc.ExitCode -eq 0)
    }

    [PSCustomObject]@{
        run_id                         = $RunId
        suite_status                   = $SuiteStatus
        suite_error                    = $SuiteError
        orchestrator_is_elevated       = $false
        mc_launched_without_elevation  = $true
        helper_closed_cleanly          = $HelperClosedCleanly
        schedule                       = $Schedule
        finished_at                    = (Get-Date -Format o)
    } | ConvertTo-Json -Depth 6 | Set-Content -Path (Join-Path $RunDir "suite_orchestrator_result.json") -Encoding UTF8

    & python "`"$Analyzer`"" "`"$RunDir`""
    Write-Host "[$RunId] Finished ($SuiteStatus). Artifacts saved under $RunDir"
}
