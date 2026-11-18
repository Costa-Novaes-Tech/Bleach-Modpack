$ErrorActionPreference = "Stop"
Write-Host "PSVersion: $($PSVersionTable.PSVersion)"

$helperPath = "C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab\render-lab\g3\presentmon_full\presentmon_helper_full.ps1"
$err = $null
$ast = [System.Management.Automation.Language.Parser]::ParseFile($helperPath, [ref]$null, [ref]$err)
if ($err -and $err.Count -gt 0) { $err; exit 1 }
Write-Host "PS_PARSE OK: presentmon_helper_full.ps1"

$AllowedRoot = [System.IO.Path]::GetFullPath("C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab\render-lab\g3\presentmon_full")
foreach ($fn in $ast.FindAll({ param($n) $n -is [System.Management.Automation.Language.FunctionDefinitionAst] -and $n.Name -in @("Assert-NoReparsePointsInPrefix","Assert-SafeDirectory","Assert-SafeNewFile","Publish-AtomicJson") }, $false)) {
    Invoke-Expression $fn.Extent.Text
}

$testRoot = Join-Path $AllowedRoot "_ps51_ipc_test"
try {
    $escapeDir = "C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab\render-lab\g3\_should_not_exist"
    $escapedRejected = $false
    try { $null = Assert-SafeDirectory -DirPath $escapeDir -BaseRoot $AllowedRoot } catch { $escapedRejected = $true }
    if (-not $escapedRejected -or (Test-Path $escapeDir)) { throw "Escape directory test failed!" }
    Write-Host "TEST_PASS: Assert-SafeDirectory rejected outside path before creation"

    $relRejected = $false
    try { $null = Assert-SafeDirectory -DirPath "relative\dir" -BaseRoot $AllowedRoot } catch { $relRejected = $true }
    if (-not $relRejected) { throw "Relative path test failed!" }
    Write-Host "TEST_PASS: Assert-SafeDirectory rejected relative path"

    $safeQ = Assert-SafeDirectory -DirPath (Join-Path $testRoot "ipc") -BaseRoot $AllowedRoot
    Write-Host "TEST_PASS: Assert-SafeDirectory created valid path $safeQ"

    $respPath = Join-Path $safeQ "capture_response.json"
    Publish-AtomicJson -TargetPath $respPath -Obj @{ request_id = "req_123"; capture_id = "cap_123"; pid = 9999; timed_s = 60; status = "SUCCESS" }
    $loaded = Get-Content -LiteralPath $respPath -Raw | ConvertFrom-Json
    if ($loaded.request_id -ne "req_123" -or $loaded.capture_id -ne "cap_123" -or [int]$loaded.pid -ne 9999 -or [int]$loaded.timed_s -ne 60) {
        throw "Correlated response read mismatch!"
    }
    Write-Host "TEST_PASS: Atomic publish + correlation read succeeded in PS 5.1"

    $collisionRejected = $false
    try {
        Publish-AtomicJson -TargetPath $respPath -Obj @{ request_id = "req_overwrite"; status = "FAILED" }
    } catch {
        $collisionRejected = ($_.Exception.Message -match "IPC_RESPONSE_COLLISION")
    }
    $after = Get-Content -LiteralPath $respPath -Raw | ConvertFrom-Json
    if (-not $collisionRejected -or $after.request_id -ne "req_123") {
        throw "Collision test failed! collisionRejected=$collisionRejected request_id=$($after.request_id)"
    }
    Write-Host "TEST_PASS: Collision failed cleanly and preserved original response"

    # Also test reading & correlating from Python side
    python -c "import json, pathlib; d=json.loads(pathlib.Path(r'$respPath').read_text(encoding='utf-8-sig')); assert d['request_id']=='req_123' and d['capture_id']=='cap_123' and d['pid']==9999 and d['timed_s']==60; print('TEST_PASS: Python read & correlated PS 5.1 atomic JSON')"
}
finally {
    if (Test-Path -LiteralPath $testRoot) { Remove-Item -LiteralPath $testRoot -Recurse -Force }
}
