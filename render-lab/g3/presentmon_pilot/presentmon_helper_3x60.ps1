param(
    [Parameter(Mandatory = $true)][int]$TargetPid,
    [Parameter(Mandatory = $true)][string]$RunId,
    [Parameter(Mandatory = $true)][string]$RawDir,
    [Parameter(Mandatory = $true)][string]$HelperMetaFile
)

$ErrorActionPreference = "Stop"
$PresentMon = "C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack\build\visual-lab\tools\presentmon\2.6.0\PresentMon-2.6.0-x64.exe"
$RepMeta = @()
$HelperStatus = "FAILED"
$HelperError = $null

try {
    if (!(Test-Path $PresentMon)) { throw "PresentMon not found: $PresentMon" }

    $ProcInfo = Get-CimInstance Win32_Process -Filter "ProcessId = $TargetPid" -ErrorAction Stop
    if ($null -eq $ProcInfo -or $ProcInfo.Name -notin @("java.exe", "javaw.exe") -or ($ProcInfo.CommandLine -notmatch "g3-presentmon-profile")) {
        throw "Invalid target PID $TargetPid ($($ProcInfo.Name))"
    }

    New-Item -ItemType Directory -Force -Path $RawDir | Out-Null

    foreach ($rep in 1..3) {
        $csv = Join-Path $RawDir "pilot_04_g2_light__A_vila_dia__rep$rep.csv"
        $out = Join-Path $RawDir "rep$rep.stdout.txt"
        $err = Join-Path $RawDir "rep$rep.stderr.txt"
        $sessionName = "${RunId}_rep${rep}_${TargetPid}"
        $tStart = (Get-Date -Format o)

        if (Test-Path $csv) { Remove-Item $csv -Force }

        $ArgsArray = @(
            "--process_id", "$TargetPid",
            "--session_name", $sessionName,
            "--timed", "60",
            "--terminate_after_timed",
            "--no_console_stats",
            "--output_file", $csv
        )

        Write-Host "[$RunId] Running PresentMon 2.6.0 rep $rep/3 (60s, PID=$TargetPid, session=$sessionName)..."
        $p = Start-Process -FilePath $PresentMon -ArgumentList $ArgsArray -Wait -PassThru -NoNewWindow `
            -RedirectStandardOutput $out -RedirectStandardError $err
        $tEnd = (Get-Date -Format o)
        $exitCode = $p.ExitCode
        $csvExists = Test-Path $csv
        $csvBytes = if ($csvExists) { (Get-Item $csv).Length } else { 0 }

        $RepMeta += [PSCustomObject]@{
            repetition     = $rep
            session_name   = $sessionName
            started_at     = $tStart
            finished_at    = $tEnd
            effective_args = ($ArgsArray -join " ")
            exit_code      = $exitCode
            csv_path       = $csv
            csv_exists     = $csvExists
            csv_bytes      = $csvBytes
            stdout_path    = $out
            stderr_path    = $err
        }

        Write-Host "[$RunId] Rep $rep finished: exit=$exitCode, csv_exists=$csvExists, bytes=$csvBytes"
        if ($exitCode -ne 0 -or -not $csvExists -or $csvBytes -le 0) {
            throw "Repetition $rep failed (exit=$exitCode, csv_exists=$csvExists, bytes=$csvBytes); aborting remaining repetitions."
        }

        if ($rep -lt 3) {
            Start-Sleep -Seconds 3
        }
    }

    $HelperStatus = "COMPLETED"
}
catch {
    $HelperStatus = "FAILED"
    $HelperError = $_.Exception.Message
    Write-Error "Helper error: $HelperError"
}
finally {
    [PSCustomObject]@{
        run_id        = $RunId
        helper_status = $HelperStatus
        helper_error  = $HelperError
        target_pid    = $TargetPid
        executable    = $PresentMon
        repetitions   = $RepMeta
        finished_at   = (Get-Date -Format o)
    } | ConvertTo-Json -Depth 5 | Set-Content -Path $HelperMetaFile -Encoding UTF8
}
