param(
    [string]$Session1Dir = "C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab\render-lab\g3\presentmon_full\g3_full_20261117_205330"
)

$ErrorActionPreference = "Stop"
$FullDir = "C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab\render-lab\g3\presentmon_full"
$Helper = Join-Path $FullDir "presentmon_helper_full.ps1"
$Launcher = Join-Path $FullDir "launch_g3_profile_mc.py"
$S2Analyzer = Join-Path $FullDir "analyze_g3_presentmon_full.py"
$CombinedAnalyzer = Join-Path $FullDir "analyze_g3_combined.py"

$isAdmin = ([Security.Principal.WindowsPrincipal][Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)
if ($isAdmin) {
    throw "Execute run_g3_presentmon_resume.ps1 no PowerShell normal (nao elevado) para manter Python/Minecraft sem elevacao."
}

if (-not (Test-Path -LiteralPath $Session1Dir)) {
    throw "Diretorio da Sessao 1 nao encontrado: $Session1Dir"
}
$Session1Raw = Join-Path $Session1Dir "raw"
$S1R1Csvs = @(Get-ChildItem -LiteralPath $Session1Raw -Filter "r1_*.csv" -ErrorAction Stop)
if ($S1R1Csvs.Count -ne 16) {
    throw "Esperados 16 CSVs de R1 na Sessao 1 ($Session1Raw), encontrados: $($S1R1Csvs.Count)"
}

# Preserve Session 1 and check no leftover g3-presentmon-profile Java process is alive
$strayJava = Get-CimInstance Win32_Process -Filter "Name='java.exe' OR Name='javaw.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -like "*g3-presentmon-profile*" }
if ($strayJava) {
    throw "Existe processo Java residual apontando para g3-presentmon-profile (PID: $($strayJava.ProcessId -join ', ')). Encerre antes de retomar."
}

$RunId = "g3_resume_" + (Get-Date -Format "yyyyMMdd_HHmmss")
$RunDir = Join-Path $FullDir $RunId
$QueueDir = Join-Path $RunDir "ipc"
$RawDir = Join-Path $RunDir "raw"
$ReadyFlag = Join-Path $QueueDir "helper_ready.flag"
$StopFlag = Join-Path $QueueDir "suite_finished.flag"
$StartedAt = Get-Date -Format o

New-Item -ItemType Directory -Force -Path $RunDir, $QueueDir, $RawDir | Out-Null
Write-Host "[$RunId] Output directory: $RunDir"
Write-Host "[$RunId] Preserving Session 1 (read-only): $Session1Dir ($($S1R1Csvs.Count) R1 CSVs intact)"
Write-Host "[$RunId] Requesting ONE UAC elevation for PresentMon helper (only PresentMon runs elevated)..."

$HelperArgs = "-NoProfile -ExecutionPolicy Bypass -File `"$Helper`" -QueueDir `"$QueueDir`" -RawDir `"$RawDir`" -MaxRuntimeMinutes 75"
$HelperProc = Start-Process -FilePath "powershell.exe" -Verb RunAs -ArgumentList $HelperArgs -PassThru
$SuiteStatus = "FAILED"
$SuiteError = $null
$PreflightPassed = $false

# Resumption schedule: ONLY remaining Rounds R2 and R3 in their exact planned counterbalanced order
$Schedule = @(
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

    # Mandatory fail-closed preflight gate + post-suspension re-warmup before starting R2/R3
    Write-Host "[$RunId] Re-warmup / Pre-flight gate 1/2: 01_vanilla_oculus_off (10s, A_vila_dia)..."
    & python $Launcher --run-dir $RunDir --profile "01_vanilla_oculus_off" --timed 10 --scenarios "A_vila_dia" --reps 1 --rep-start 1 --tag "preflight" --setup-campfires
    if ($LASTEXITCODE -ne 0) { throw "Pre-flight 01_vanilla_oculus_off failed (exit=$LASTEXITCODE); aborting resumption before R2/R3." }

    Start-Sleep -Seconds 3
    Write-Host "[$RunId] Re-warmup / Pre-flight gate 2/2: 04_g2_light (10s, A_vila_dia)..."
    & python $Launcher --run-dir $RunDir --profile "04_g2_light" --timed 10 --scenarios "A_vila_dia" --reps 1 --rep-start 1 --tag "preflight"
    if ($LASTEXITCODE -ne 0) { throw "Pre-flight 04_g2_light failed (exit=$LASTEXITCODE); aborting resumption before R2/R3." }
    $PreflightPassed = $true

    Write-Host "[$RunId] Pre-flight PASSED. Resuming ONLY Round 2 and Round 3 (32 x 60s captures; R2: 04->03->02->01, R3: 02->04->01->03)..."
    foreach ($blk in $Schedule) {
        $rNum = $blk.round
        $repNum = $blk.rep
        Write-Host "[$RunId] === Round $rNum / 3 [Session 2] (rep=$repNum, order=$($blk.order -join ' -> ')) ==="
        foreach ($prof in $blk.order) {
            Start-Sleep -Seconds 10  # Inter-profile pause (logged; does not eliminate session break vs Session 1)
            Write-Host "[$RunId] Round $rNum | Profile: $prof ..."
            & python $Launcher --run-dir $RunDir --profile $prof --round $rNum --timed 60 --reps 1 --rep-start $repNum
            if ($LASTEXITCODE -ne 0) {
                throw "Round $rNum / Profile $prof failed with exit code $LASTEXITCODE; aborting resumption."
            }
        }
    }

    $SuiteStatus = "SUCCESS"
    Write-Host "[$RunId] Resumption rounds R2 and R3 completed (32 x 60s captures)."
}
catch {
    $SuiteStatus = "FAILED"
    $SuiteError = $_.Exception.Message
    Write-Error "Resumption suite aborted: $SuiteError"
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
        run_id                        = $RunId
        session_role                  = "resumption_session_2_R2_R3"
        resumed_from_session1         = $Session1Dir
        interruption_note             = "Session 1 (g3_full_20261117_205330) completed R1 (16/16 valid) and suspended during R2/04_g2_light/A_vila_dia (2026-11-17T21:22:48->21:55:42-03:00; partial 37.656s CSV marked invalid). Session 2 re-ran preflight and R2/R3 only."
        started_at                    = $StartedAt
        finished_at                   = (Get-Date -Format o)
        rewarmup_preflight_passed     = $PreflightPassed
        suite_status                  = $SuiteStatus
        suite_error                   = $SuiteError
        orchestrator_is_elevated      = $false
        mc_launched_without_elevation = $true
        helper_closed_cleanly         = $HelperClosedCleanly
        schedule                      = $Schedule
    } | ConvertTo-Json -Depth 6 | Set-Content -Path (Join-Path $RunDir "suite_orchestrator_result.json") -Encoding UTF8

    if (Test-Path -LiteralPath $S2Analyzer) {
        & python $S2Analyzer $RunDir
    }
    if (Test-Path -LiteralPath $CombinedAnalyzer) {
        & python $CombinedAnalyzer --session1 $Session1Dir --session2 $RunDir
    }
    Write-Host "[$RunId] Finished ($SuiteStatus). Artifacts saved under $RunDir"
}
