param(
    [Parameter(Mandatory = $true)][string]$QueueDir,
    [Parameter(Mandatory = $true)][string]$RawDir,
    [int]$MaxRuntimeMinutes = 95
)

$ErrorActionPreference = "Stop"
$AllowedRoot = [System.IO.Path]::GetFullPath("C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab\render-lab\g3\presentmon_full")
$PresentMon = "C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack\build\visual-lab\tools\presentmon\2.6.0\PresentMon-2.6.0-x64.exe"

function Assert-NoReparsePointsInPrefix([string]$FullPath) {
    $root = [System.IO.Path]::GetPathRoot($FullPath)
    if ([string]::IsNullOrWhiteSpace($root)) {
        throw "Path has no drive root: $FullPath"
    }
    $rel = $FullPath.Substring($root.Length).TrimStart('\')
    $cur = $root.TrimEnd('\')
    foreach ($seg in $rel.Split('\', [System.StringSplitOptions]::RemoveEmptyEntries)) {
        $cur = Join-Path $cur $seg
        if (Test-Path -LiteralPath $cur) {
            $item = Get-Item -LiteralPath $cur -Force
            if (($item.Attributes -band [System.IO.FileAttributes]::ReparsePoint) -ne 0) {
                throw "ReparsePoint/link detected in path component: $cur"
            }
        } else {
            break
        }
    }
}

function Assert-SafeDirectory([string]$DirPath, [string]$BaseRoot) {
    if ([string]::IsNullOrWhiteSpace($DirPath)) {
        throw "Directory path cannot be empty"
    }
    if (-not [System.IO.Path]::IsPathRooted($DirPath)) {
        throw "Directory path must be rooted/absolute: '$DirPath'"
    }
    $resolved = [System.IO.Path]::GetFullPath($DirPath).TrimEnd('\')
    $baseClean = [System.IO.Path]::GetFullPath($BaseRoot).TrimEnd('\')
    $prefix = $baseClean + [System.IO.Path]::DirectorySeparatorChar
    if (-not $resolved.StartsWith($prefix, [System.StringComparison]::OrdinalIgnoreCase)) {
        throw "Directory '$resolved' escapes allowed root '$baseClean'"
    }
    if (-not (Test-Path -LiteralPath $baseClean)) {
        throw "Allowed root does not exist: '$baseClean'"
    }

    # Check every existing component from drive root down BEFORE creating any directory
    Assert-NoReparsePointsInPrefix -FullPath $resolved

    # Create missing leaf segments one by one while keeping reparse-point invariant
    $rel = $resolved.Substring($baseClean.Length).TrimStart('\')
    $cur = $baseClean
    foreach ($seg in $rel.Split('\', [System.StringSplitOptions]::RemoveEmptyEntries)) {
        if ($seg -eq "." -or $seg -eq "..") {
            throw "Invalid path segment '$seg' in '$DirPath'"
        }
        $cur = Join-Path $cur $seg
        if (Test-Path -LiteralPath $cur) {
            $item = Get-Item -LiteralPath $cur -Force
            if (($item.Attributes -band [System.IO.FileAttributes]::ReparsePoint) -ne 0) {
                throw "ReparsePoint/link detected in existing segment: $cur"
            }
            if (-not $item.PSIsContainer) {
                throw "Expected directory but found file at: $cur"
            }
        } else {
            $null = New-Item -ItemType Directory -Path $cur -ErrorAction Stop
        }
    }
    return $resolved
}

function Assert-SafeNewFile([string]$BaseDir, [string]$FileName) {
    $candidate = [System.IO.Path]::GetFullPath((Join-Path $BaseDir $FileName))
    $prefix = $BaseDir.TrimEnd('\') + [System.IO.Path]::DirectorySeparatorChar
    if (-not $candidate.StartsWith($prefix, [System.StringComparison]::OrdinalIgnoreCase)) {
        throw "Target path '$candidate' escapes RawDir '$BaseDir'"
    }
    if (Test-Path -LiteralPath $candidate) {
        throw "FILE_COLLISION: refusing to overwrite pre-existing file '$candidate'"
    }
    return $candidate
}

function Publish-AtomicJson([string]$TargetPath, [object]$Obj) {
    if (Test-Path -LiteralPath $TargetPath) {
        throw "IPC_RESPONSE_COLLISION: refusing to overwrite existing '$TargetPath'"
    }
    $dir = Split-Path -Parent $TargetPath
    $tmp = Join-Path $dir ("$(Split-Path -Leaf $TargetPath).tmp.$PID.$([Guid]::NewGuid().ToString('N').Substring(0,8))")
    $json = $Obj | ConvertTo-Json -Depth 6
    try {
        [System.IO.File]::WriteAllText($tmp, $json, [System.Text.UTF8Encoding]::new($false))
        # 2-argument File.Move is compatible with Windows PowerShell 5.1 (.NET Framework) and fails on collision
        [System.IO.File]::Move($tmp, $TargetPath)
    }
    catch {
        if (Test-Path -LiteralPath $tmp) {
            Remove-Item -LiteralPath $tmp -Force -ErrorAction SilentlyContinue
        }
        throw
    }
}

$SafeQueueDir = Assert-SafeDirectory -DirPath $QueueDir -BaseRoot $AllowedRoot
$SafeRawDir = Assert-SafeDirectory -DirPath $RawDir -BaseRoot $AllowedRoot

$ReqFile = Join-Path $SafeQueueDir "capture_request.json"
$RespFile = Join-Path $SafeQueueDir "capture_response.json"
$StopFlag = Join-Path $SafeQueueDir "suite_finished.flag"
$ReadyFlag = Join-Path $SafeQueueDir "helper_ready.flag"
$LogFile = Join-Path $SafeQueueDir "helper.log"

function Write-HLog([string]$msg) {
    $line = "$(Get-Date -Format o) | $msg"
    Add-Content -Path $LogFile -Value $line -Encoding UTF8
    Write-Host $line
}

function Validate-Csv([string]$CsvPath, [int]$TargetPid, [double]$MinDurS, [double]$MaxDurS) {
    $res = @{
        status         = "FAILED"
        reason         = $null
        csv_exists     = $false
        csv_bytes      = 0
        total_rows     = 0
        all_pid_match  = $false
        pid_mismatches = 0
        time_start_ms  = $null
        time_end_ms    = $null
        duration_s     = $null
        pres_valid     = 0
        pres_cov_pct   = 0.0
    }
    if (!(Test-Path -LiteralPath $CsvPath)) {
        $res.reason = "CSV_NOT_CREATED"
        return $res
    }
    $res.csv_exists = $true
    $res.csv_bytes = (Get-Item -LiteralPath $CsvPath).Length
    if ($res.csv_bytes -le 0) {
        $res.reason = "CSV_EMPTY"
        return $res
    }

    $Inv = [System.Globalization.CultureInfo]::InvariantCulture
    $reader = [System.IO.StreamReader]::new($CsvPath, [System.Text.Encoding]::UTF8)
    try {
        $hdr = $reader.ReadLine()
        $cols = if ($hdr) { $hdr.Split(",") } else { @() }
        $idxPid = [Array]::IndexOf($cols, "ProcessID")
        $idxTime = [Array]::IndexOf($cols, "TimeInMs")
        $idxPres = [Array]::IndexOf($cols, "MsBetweenPresents")
        $idxGpu = [Array]::IndexOf($cols, "MsGPUTime")
        if ($idxPid -lt 0 -or $idxTime -lt 0 -or $idxPres -lt 0 -or $idxGpu -lt 0) {
            $res.reason = "MISSING_REQUIRED_COLUMNS"
            return $res
        }
        $minT = [double]::PositiveInfinity
        $maxT = [double]::NegativeInfinity
        while ($null -ne ($ln = $reader.ReadLine())) {
            if ([string]::IsNullOrWhiteSpace($ln)) { continue }
            $parts = $ln.Split(",")
            if ($parts.Length -le [Math]::Max($idxPid, [Math]::Max($idxTime, $idxPres))) { continue }
            $res.total_rows++
            $rp = 0
            if (-not [int]::TryParse($parts[$idxPid], [ref]$rp) -or ($rp -ne $TargetPid)) {
                $res.pid_mismatches++
            }
            $tv = 0.0
            if ([double]::TryParse($parts[$idxTime], [System.Globalization.NumberStyles]::Float, $Inv, [ref]$tv)) {
                if ($tv -lt $minT) { $minT = $tv }
                if ($tv -gt $maxT) { $maxT = $tv }
            }
            $pv = 0.0
            if ([double]::TryParse($parts[$idxPres], [System.Globalization.NumberStyles]::Float, $Inv, [ref]$pv)) {
                $res.pres_valid++
            }
        }
        $res.all_pid_match = ($res.total_rows -gt 0) -and ($res.pid_mismatches -eq 0)
        if ($res.total_rows -gt 0 -and -not [double]::IsInfinity($minT) -and -not [double]::IsInfinity($maxT)) {
            $res.time_start_ms = [Math]::Round($minT, 4)
            $res.time_end_ms = [Math]::Round($maxT, 4)
            $res.duration_s = [Math]::Round(($maxT - $minT) / 1000.0, 3)
        }
        if ($res.total_rows -lt 10) {
            $res.reason = "TOO_FEW_ROWS ($($res.total_rows))"
        } elseif (-not $res.all_pid_match) {
            $res.reason = "PID_MISMATCH ($($res.pid_mismatches) rows)"
        } elseif ($null -eq $res.duration_s -or $res.duration_s -lt $MinDurS -or $res.duration_s -gt $MaxDurS) {
            $res.reason = "DURATION_OUT_OF_RANGE ($($res.duration_s)s not in [$MinDurS, $MaxDurS])"
        } else {
            $res.pres_cov_pct = [Math]::Round(100.0 * $res.pres_valid / $res.total_rows, 2)
            if ($res.pres_cov_pct -lt 95.0) {
                $res.reason = "LOW_PRESENT_COVERAGE ($($res.pres_cov_pct)%)"
            } else {
                $res.status = "SUCCESS"
            }
        }
        return $res
    }
    finally {
        $reader.Dispose()
    }
}

try {
    if (!(Test-Path -LiteralPath $PresentMon)) { throw "PresentMon not found: $PresentMon" }

    Set-Content -Path $ReadyFlag -Value "READY $(Get-Date -Format o)" -Encoding UTF8
    Write-HLog "Elevated PresentMon helper ready. Queue=$SafeQueueDir Raw=$SafeRawDir"

    $deadline = (Get-Date).AddMinutes($MaxRuntimeMinutes)
    while (-not (Test-Path -LiteralPath $StopFlag)) {
        if ((Get-Date) -gt $deadline) {
            Write-HLog "Max runtime reached ($MaxRuntimeMinutes min); exiting."
            break
        }
        if (Test-Path -LiteralPath $ReqFile) {
            $req = Get-Content -LiteralPath $ReqFile -Raw | ConvertFrom-Json
            $reqId = [string]$req.request_id
            $captureId = [string]$req.capture_id
            $sessionName = [string]$req.session_name
            $targetPid = [int]$req.pid
            $timedS = [int]$req.timed_s

            $resp = @{
                request_id     = $reqId
                capture_id     = $captureId
                pid            = $targetPid
                timed_s        = $timedS
                status         = "FAILED"
                reason         = $null
                exit_code      = $null
                effective_args = $null
                csv_path       = $null
                stdout_path    = $null
                stderr_path    = $null
                started_at     = (Get-Date -Format o)
                finished_at    = $null
            }

            try {
                # Reject arbitrary paths or invalid identifiers from queue
                if ($captureId -notmatch '^[A-Za-z0-9_]{3,80}$') {
                    throw "INVALID_CAPTURE_ID: '$captureId'"
                }
                if ($sessionName -notmatch '^[A-Za-z0-9_]{3,96}$') {
                    throw "INVALID_SESSION_NAME: '$sessionName'"
                }
                if ($timedS -notin @(10, 60)) {
                    throw "INVALID_TIMED_S: $timedS (allowed: 10, 60)"
                }

                $csvPath = Assert-SafeNewFile -BaseDir $SafeRawDir -FileName "${captureId}.csv"
                $outPath = Assert-SafeNewFile -BaseDir $SafeRawDir -FileName "${captureId}.stdout.txt"
                $errPath = Assert-SafeNewFile -BaseDir $SafeRawDir -FileName "${captureId}.stderr.txt"
                $resp.csv_path = $csvPath
                $resp.stdout_path = $outPath
                $resp.stderr_path = $errPath

                $ProcInfo = Get-CimInstance Win32_Process -Filter "ProcessId = $targetPid" -ErrorAction Stop
                if ($null -eq $ProcInfo -or $ProcInfo.Name -notin @("java.exe", "javaw.exe") -or ($ProcInfo.CommandLine -notmatch "g3-presentmon-profile")) {
                    throw "Invalid target PID $targetPid ($($ProcInfo.Name))"
                }

                $ArgsArray = @(
                    "--process_id", "$targetPid",
                    "--session_name", $sessionName,
                    "--timed", "$timedS",
                    "--terminate_after_timed",
                    "--no_console_stats",
                    "--output_file", $csvPath
                )
                $resp.effective_args = ($ArgsArray -join " ")
                Write-HLog "Capturing $captureId PID=$targetPid timed=${timedS}s"

                $p = Start-Process -FilePath $PresentMon -ArgumentList $ArgsArray -Wait -PassThru -NoNewWindow `
                    -RedirectStandardOutput $outPath -RedirectStandardError $errPath
                $resp.exit_code = $p.ExitCode
                $resp.finished_at = (Get-Date -Format o)

                if ($p.ExitCode -ne 0) {
                    $resp.reason = "PresentMon exit code $($p.ExitCode)"
                } else {
                    $minD = [double]$timedS - 5.0
                    $maxD = [double]$timedS + 5.0
                    $val = Validate-Csv -CsvPath $csvPath -TargetPid $targetPid -MinDurS $minD -MaxDurS $maxD
                    foreach ($k in $val.Keys) { $resp[$k] = $val[$k] }
                }
            }
            catch {
                $resp.status = "FAILED"
                $resp.reason = $_.Exception.Message
                $resp.finished_at = (Get-Date -Format o)
            }

            Remove-Item -LiteralPath $ReqFile -Force -ErrorAction SilentlyContinue
            Publish-AtomicJson -TargetPath $RespFile -Obj $resp
            Write-HLog "Response ${reqId}: status=$($resp.status) rows=$($resp.total_rows) dur=$($resp.duration_s)s reason=$($resp.reason)"
        }
        Start-Sleep -Milliseconds 350
    }
    Write-HLog "Helper stopping cleanly."
}
catch {
    Write-HLog "FATAL: $($_.Exception.Message)"
    throw
}
