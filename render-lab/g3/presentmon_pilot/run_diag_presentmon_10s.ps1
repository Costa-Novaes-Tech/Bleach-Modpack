$ErrorActionPreference = "Stop"
$PilotDir = "C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab\render-lab\g3\presentmon_pilot"
$DiagDir = Join-Path $PilotDir "diag_10s"
$Launcher = Join-Path $PilotDir "launch_pilot_mc.py"
$Helper = Join-Path $PilotDir "presentmon_helper_10s.ps1"
$PresentMon = "C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack\build\visual-lab\tools\presentmon\2.6.0\PresentMon-2.6.0-x64.exe"
$StateFile = Join-Path $PilotDir "pilot_state.json"
$DoneFlag = Join-Path $PilotDir "pilot_done.flag"
$ResultFile = Join-Path $DiagDir "diag_10s_result.json"

New-Item -ItemType Directory -Force -Path $DiagDir | Out-Null

$Status = "FAILED"
$FailureReason = $null
$TargetPid = $null
$LauncherProc = $null
$EffectiveArgs = @()
$ExitCode = $null
$CsvPath = Join-Path $DiagDir "diag_10s.csv"
$StdoutPath = Join-Path $DiagDir "diag_10s.stdout.txt"
$StderrPath = Join-Path $DiagDir "diag_10s.stderr.txt"
$ExitFile = Join-Path $DiagDir "diag_10s.exitcode.txt"
$CsvExists = $false
$CsvBytes = 0
$HeaderValid = $false
$SampleRows = 0
$AllPidMatch = $false
$DurationS = $null

try {
    $isAdmin = ([Security.Principal.WindowsPrincipal][Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)
    if ($isAdmin) {
        throw "Run this orchestrator in normal (non-elevated) PowerShell so Python/Minecraft do not run as Administrator."
    }
    if (!(Test-Path $PresentMon)) { throw "PresentMon not found: $PresentMon" }
    if (!(Test-Path $Launcher)) { throw "Launcher not found: $Launcher" }
    if (!(Test-Path $Helper)) { throw "Helper not found: $Helper" }

    foreach ($f in @($StateFile, $DoneFlag, $CsvPath, $ExitFile)) {
        if (Test-Path $f) { Remove-Item $f -Force }
    }

    Write-Host "Starting isolated pilot Minecraft as standard user on interactive desktop..."
    $LauncherOut = Join-Path $DiagDir "launcher.stdout.txt"
    $LauncherErr = Join-Path $DiagDir "launcher.stderr.txt"
    $LauncherProc = Start-Process -FilePath "python" -ArgumentList "`"$Launcher`"" -PassThru -NoNewWindow `
        -RedirectStandardOutput $LauncherOut -RedirectStandardError $LauncherErr

    $deadline = (Get-Date).AddSeconds(180)
    while (!(Test-Path $StateFile)) {
        if ($LauncherProc.HasExited) {
            throw "launch_pilot_mc.py exited early with code $($LauncherProc.ExitCode)"
        }
        if ((Get-Date) -gt $deadline) {
            throw "Timed out waiting for pilot_state.json"
        }
        Start-Sleep -Seconds 1
    }

    $State = Get-Content $StateFile -Raw | ConvertFrom-Json
    $TargetPid = [int]$State.pid

    $ProcInfo = Get-CimInstance Win32_Process -Filter "ProcessId = $TargetPid" -ErrorAction Stop
    if ($null -eq $ProcInfo -or $ProcInfo.Name -notin @("java.exe", "javaw.exe") -or ($ProcInfo.CommandLine -notmatch "g3-presentmon-profile")) {
        throw "Invalid target PID $TargetPid ($($ProcInfo.Name))"
    }

    $sessionName = "g3_diag10s_${TargetPid}_$(Get-Date -Format 'yyyyMMddHHmmss')"
    $EffectiveArgs = @(
        "--process_id", "$TargetPid",
        "--session_name", $sessionName,
        "--timed", "10",
        "--terminate_after_timed",
        "--no_console_stats",
        "--output_file", $CsvPath
    )

    Write-Host "MINECRAFT_READY pid=$TargetPid. Requesting temporary UAC ONLY for PresentMon helper (10s)..."
    $HelperArgStr = "-NoProfile -ExecutionPolicy Bypass -File `"$Helper`" -TargetPid $TargetPid -SessionName `"$sessionName`" -CsvPath `"$CsvPath`" -StdoutPath `"$StdoutPath`" -StderrPath `"$StderrPath`" -ExitFile `"$ExitFile`""
    Start-Process -FilePath "powershell.exe" -Verb RunAs -ArgumentList $HelperArgStr -Wait

    if (Test-Path $ExitFile) {
        $ExitCode = [int]((Get-Content $ExitFile -Raw).Trim())
    }

    $CsvExists = Test-Path $CsvPath
    if ($null -eq $ExitCode) {
        $FailureReason = "PresentMon helper did not write exit code"
    } elseif ($ExitCode -ne 0) {
        $FailureReason = "PresentMon exited with code $ExitCode"
    } elseif (-not $CsvExists) {
        $FailureReason = "CSV_NOT_CREATED at $CsvPath"
    } else {
        $CsvBytes = (Get-Item $CsvPath).Length
        if ($CsvBytes -le 0) {
            $FailureReason = "CSV is empty (0 bytes)"
        } else {
            $Inv = [System.Globalization.CultureInfo]::InvariantCulture
            $reader = [System.IO.StreamReader]::new($CsvPath, [System.Text.Encoding]::UTF8)
            try {
                $hdr = $reader.ReadLine()
                $cols = if ($hdr) { $hdr.Split(",") } else { @() }
                $idxPid = [Array]::IndexOf($cols, "ProcessID")
                $idxTime = [Array]::IndexOf($cols, "TimeInMs")
                $idxPres = [Array]::IndexOf($cols, "MsBetweenPresents")
                $HeaderValid = ($idxPid -ge 0) -and ($idxTime -ge 0) -and ($idxPres -ge 0)

                if (-not $HeaderValid) {
                    $FailureReason = "CSV header missing required columns (ProcessID, TimeInMs, MsBetweenPresents)"
                } else {
                    $minT = [double]::PositiveInfinity
                    $maxT = [double]::NegativeInfinity
                    $mismatch = 0
                    while ($null -ne ($ln = $reader.ReadLine())) {
                        if ([string]::IsNullOrWhiteSpace($ln)) { continue }
                        $parts = $ln.Split(",")
                        if ($parts.Length -le [Math]::Max($idxPid, $idxTime)) { continue }
                        $SampleRows++
                        $rp = 0
                        if (-not [int]::TryParse($parts[$idxPid], [ref]$rp) -or ($rp -ne $TargetPid)) { $mismatch++ }
                        $tv = 0.0
                        if ([double]::TryParse($parts[$idxTime], [System.Globalization.NumberStyles]::Float, $Inv, [ref]$tv)) {
                            if ($tv -lt $minT) { $minT = $tv }
                            if ($tv -gt $maxT) { $maxT = $tv }
                        }
                    }
                    $AllPidMatch = ($SampleRows -gt 0) -and ($mismatch -eq 0)
                    if ($SampleRows -gt 0 -and -not [double]::IsInfinity($minT) -and -not [double]::IsInfinity($maxT)) {
                        $DurationS = [Math]::Round(($maxT - $minT) / 1000.0, 3)
                    }
                    if ($SampleRows -lt 10) {
                        $FailureReason = "Too few rows ($SampleRows)"
                    } elseif (-not $AllPidMatch) {
                        $FailureReason = "ProcessID mismatch on $mismatch rows"
                    } else {
                        $Status = "SUCCESS"
                    }
                }
            }
            finally {
                $reader.Dispose()
            }
        }
    }
}
catch {
    $Status = "FAILED"
    $FailureReason = $_.Exception.Message
}
finally {
    Set-Content -Path $DoneFlag -Value "TERMINATED at=$(Get-Date -Format o)" -Encoding UTF8
    if ($null -ne $LauncherProc -and -not $LauncherProc.HasExited) {
        $null = $LauncherProc.WaitForExit(25000)
    }
    $OutObj = [PSCustomObject]@{
        status         = $Status
        failure_reason = $FailureReason
        target_pid     = $TargetPid
        executable     = $PresentMon
        effective_args = ($EffectiveArgs -join " ")
        exit_code      = $ExitCode
        csv_path       = $CsvPath
        csv_exists     = $CsvExists
        csv_bytes      = $CsvBytes
        header_valid   = $HeaderValid
        sample_rows    = $SampleRows
        all_pid_match  = $AllPidMatch
        duration_s     = $DurationS
        stdout_path    = $StdoutPath
        stderr_path    = $StderrPath
        finished_at    = (Get-Date -Format o)
    }
    $OutObj | ConvertTo-Json -Depth 4 | Set-Content -Path $ResultFile -Encoding UTF8
    Write-Host "DIAG_10S status=$Status csv_exists=$CsvExists bytes=$CsvBytes rows=$SampleRows dur=${DurationS}s reason=$FailureReason"
}
