param(
    [Parameter(Mandatory = $true)][int]$TargetPid,
    [Parameter(Mandatory = $true)][string]$SessionName,
    [Parameter(Mandatory = $true)][string]$CsvPath,
    [Parameter(Mandatory = $true)][string]$StdoutPath,
    [Parameter(Mandatory = $true)][string]$StderrPath,
    [Parameter(Mandatory = $true)][string]$ExitFile
)

$ErrorActionPreference = "Stop"
$PresentMon = "C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack\build\visual-lab\tools\presentmon\2.6.0\PresentMon-2.6.0-x64.exe"
$ExitCode = 1

try {
    if (!(Test-Path $PresentMon)) { throw "PresentMon not found: $PresentMon" }

    $ProcInfo = Get-CimInstance Win32_Process -Filter "ProcessId = $TargetPid" -ErrorAction Stop
    if ($null -eq $ProcInfo -or $ProcInfo.Name -notin @("java.exe", "javaw.exe") -or ($ProcInfo.CommandLine -notmatch "g3-presentmon-profile")) {
        throw "Invalid target PID $TargetPid ($($ProcInfo.Name))"
    }

    $ArgsArray = @(
        "--process_id", "$TargetPid",
        "--session_name", $SessionName,
        "--timed", "10",
        "--terminate_after_timed",
        "--no_console_stats",
        "--output_file", $CsvPath
    )

    $p = Start-Process -FilePath $PresentMon -ArgumentList $ArgsArray -Wait -PassThru -NoNewWindow `
        -RedirectStandardOutput $StdoutPath -RedirectStandardError $StderrPath
    $ExitCode = $p.ExitCode
}
catch {
    $_.Exception.Message | Set-Content -Path $StderrPath -Encoding UTF8
    $ExitCode = 99
}
finally {
    Set-Content -Path $ExitFile -Value "$ExitCode" -Encoding UTF8
}
