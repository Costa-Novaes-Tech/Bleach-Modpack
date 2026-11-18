$ErrorActionPreference = "Stop"
$PilotDir = "C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab\render-lab\g3\presentmon_pilot"
$RawDir = Join-Path $PilotDir "raw"
$PresentMon = "C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack\build\visual-lab\tools\presentmon\2.6.0\PresentMon-2.6.0-x64.exe"
$StateFile = Join-Path $PilotDir "pilot_state.json"
$ResultFile = Join-Path $PilotDir "pilot_result.json"
$DoneFlag = Join-Path $PilotDir "pilot_done.flag"

$MinDurationS = 55.0
$MaxDurationS = 65.0

$OverallStatus = "FAILED"
$FailureReason = $null
$TargetPid = $null
$RepResults = @()

try {
    if (!(Test-Path $PresentMon)) {
        throw "PresentMon 2.6.0 executable not found: $PresentMon"
    }
    if (!(Test-Path $StateFile)) {
        throw "pilot_state.json not found. Start launch_pilot_mc.py first."
    }

    $State = Get-Content $StateFile -Raw | ConvertFrom-Json
    $TargetPid = [int]$State.pid

    # Validate PID belongs to expected java/javaw process targeting build/g3-presentmon-profile
    $ProcInfo = Get-CimInstance Win32_Process -Filter "ProcessId = $TargetPid" -ErrorAction Stop
    if ($null -eq $ProcInfo) {
        throw "ProcessId $TargetPid is not running."
    }
    if ($ProcInfo.Name -notin @("java.exe", "javaw.exe")) {
        throw "ProcessId $TargetPid is '$($ProcInfo.Name)', expected java.exe or javaw.exe."
    }
    if ([string]::IsNullOrWhiteSpace($ProcInfo.CommandLine) -or ($ProcInfo.CommandLine -notmatch "g3-presentmon-profile")) {
        throw "ProcessId $TargetPid CommandLine does not target 'g3-presentmon-profile'. Aborting."
    }

    Write-Host "Validated Minecraft PID $TargetPid ($($ProcInfo.Name)) targeting g3-presentmon-profile."
    New-Item -ItemType Directory -Force -Path $RawDir | Out-Null

    $Inv = [System.Globalization.CultureInfo]::InvariantCulture
    $AllPassed = $true

    foreach ($rep in 1..3) {
        $csv = Join-Path $RawDir "pilot_04_g2_light__A_vila_dia__rep$rep.csv"
        $out = Join-Path $RawDir "pilot_rep$rep.stdout.txt"
        $err = Join-Path $RawDir "pilot_rep$rep.stderr.txt"
        $sessionName = "g3_pilot_rep${rep}_${TargetPid}_$(Get-Date -Format 'yyyyMMddHHmmss')"

        if (Test-Path $csv) { Remove-Item $csv -Force }

        Write-Host "Running PresentMon 2.6.0 rep $rep (60s, session=$sessionName)..."
        $argStr = "--process_id $TargetPid --session_name $sessionName --timed 60 --terminate_after_timed --no_console_stats --output_file `"$csv`""
        $p = Start-Process -FilePath $PresentMon `
            -ArgumentList $argStr `
            -Wait -PassThru -NoNewWindow -RedirectStandardOutput $out -RedirectStandardError $err

        $repStatus = "FAILED"
        $repReason = $null
        $csvBytes = 0
        $sampleRows = 0
        $headerOk = $false
        $allPidMatch = $false
        $mismatchedPidRows = 0
        $timeStartMs = $null
        $timeEndMs = $null
        $durationS = $null

        if ($p.ExitCode -ne 0) {
            $repReason = "PresentMon exited with code $($p.ExitCode)"
        } elseif (!(Test-Path $csv)) {
            $repReason = "CSV file was not created"
        } else {
            $csvBytes = (Get-Item $csv).Length
            if ($csvBytes -le 0) {
                $repReason = "CSV file is empty (0 bytes)"
            } else {
                $reader = [System.IO.StreamReader]::new($csv, [System.Text.Encoding]::UTF8)
                try {
                    $headerLine = $reader.ReadLine()
                    if ([string]::IsNullOrWhiteSpace($headerLine)) {
                        $repReason = "CSV header line is empty"
                    } else {
                        $cols = $headerLine.Split(",")
                        $idxPid = [Array]::IndexOf($cols, "ProcessID")
                        $idxTime = [Array]::IndexOf($cols, "TimeInMs")
                        $idxPres = [Array]::IndexOf($cols, "MsBetweenPresents")
                        $headerOk = ($idxPid -ge 0) -and ($idxTime -ge 0) -and ($idxPres -ge 0)

                        if (-not $headerOk) {
                            $repReason = "CSV header missing required columns (ProcessID, TimeInMs, MsBetweenPresents)"
                        } else {
                            $minT = [double]::PositiveInfinity
                            $maxT = [double]::NegativeInfinity
                            while ($null -ne ($line = $reader.ReadLine())) {
                                if ([string]::IsNullOrWhiteSpace($line)) { continue }
                                $parts = $line.Split(",")
                                if ($parts.Length -le [Math]::Max($idxPid, $idxTime)) { continue }
                                $sampleRows++

                                $rowPid = 0
                                if (-not [int]::TryParse($parts[$idxPid], [ref]$rowPid) -or ($rowPid -ne $TargetPid)) {
                                    $mismatchedPidRows++
                                }

                                $tVal = 0.0
                                if ([double]::TryParse($parts[$idxTime], [System.Globalization.NumberStyles]::Float, $Inv, [ref]$tVal)) {
                                    if ($tVal -lt $minT) { $minT = $tVal }
                                    if ($tVal -gt $maxT) { $maxT = $tVal }
                                }
                            }

                            $allPidMatch = ($sampleRows -gt 0) -and ($mismatchedPidRows -eq 0)
                            if ($sampleRows -gt 0 -and -not [double]::IsInfinity($minT) -and -not [double]::IsInfinity($maxT)) {
                                $timeStartMs = [Math]::Round($minT, 4)
                                $timeEndMs = [Math]::Round($maxT, 4)
                                $durationS = [Math]::Round(($maxT - $minT) / 1000.0, 3)
                            }

                            if ($sampleRows -lt 10) {
                                $repReason = "Insufficient sample rows ($sampleRows)"
                            } elseif (-not $allPidMatch) {
                                $repReason = "ProcessID mismatch on $mismatchedPidRows of $sampleRows rows (expected $TargetPid)"
                            } elseif ($null -eq $durationS) {
                                $repReason = "Could not compute duration from TimeInMs"
                            } elseif ($durationS -lt $MinDurationS -or $durationS -gt $MaxDurationS) {
                                $repReason = "Covered duration ${durationS}s outside expected [${MinDurationS}s, ${MaxDurationS}s]"
                            } else {
                                $repStatus = "PASS"
                            }
                        }
                    }
                }
                finally {
                    $reader.Dispose()
                }
            }
        }

        if ($repStatus -ne "PASS") {
            $AllPassed = $false
        }

        $RepResults += [PSCustomObject]@{
            repetition          = $rep
            session_name        = $sessionName
            status              = $repStatus
            exit_code           = $p.ExitCode
            csv_path            = $csv
            csv_bytes           = $csvBytes
            sample_rows         = $sampleRows
            header_valid        = $headerOk
            all_pid_match       = $allPidMatch
            mismatched_pid_rows = $mismatchedPidRows
            time_start_ms       = $timeStartMs
            time_end_ms         = $timeEndMs
            duration_s          = $durationS
            reason              = $repReason
        }
        Write-Host "Rep $rep result: $repStatus (exit=$($p.ExitCode), rows=$sampleRows, dur=${durationS}s, pid_match=$allPidMatch, reason=$repReason)"
        Start-Sleep -Seconds 3
    }

    if ($AllPassed -and ($RepResults.Count -eq 3)) {
        $OverallStatus = "SUCCESS"
    } else {
        $OverallStatus = "FAILED"
        $FailureReason = "One or more repetitions failed duration, PID, or CSV validation."
    }
}
catch {
    $OverallStatus = "FAILED"
    $FailureReason = $_.Exception.Message
    Write-Error "Pilot aborted: $FailureReason"
}
finally {
    $FinalResult = [PSCustomObject]@{
        overall_status = $OverallStatus
        failure_reason = $FailureReason
        target_pid     = $TargetPid
        duration_rule  = "TimeInMs span in [${MinDurationS}s, ${MaxDurationS}s] and 100% ProcessID == $TargetPid"
        finished_at    = (Get-Date -Format o)
        repetitions    = $RepResults
    }
    $FinalResult | ConvertTo-Json -Depth 5 | Set-Content -Path $ResultFile -Encoding UTF8
    # Signal launcher termination ONLY (capture outcome is recorded in pilot_result.json)
    Set-Content -Path $DoneFlag -Value "TERMINATED at=$(Get-Date -Format o)" -Encoding UTF8
    Write-Host "Explicit pilot result written to $ResultFile (overall_status=$OverallStatus)."
}
