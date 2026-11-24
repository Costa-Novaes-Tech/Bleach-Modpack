param(
    [string]$ProjectDir = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path,
    [ValidateSet("keep", "ultra", "light", "balanced", "high")]
    [string]$Profile = "keep"
)

$ErrorActionPreference = "Stop"
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)

$runDir = Join-Path $ProjectDir "run"
$shaderSrc = Join-Path $ProjectDir "render-lab\g2_5\shaderpack"
$shaderDst = Join-Path $runDir "shaderpacks\BleachPrototype-G2.5"
$shaderTxt = Join-Path $runDir "shaderpacks\BleachPrototype-G2.5.txt"
$configDir = Join-Path $runDir "config"
$oculusProps = Join-Path $configDir "oculus.properties"
$clientToml = Join-Path $configDir "bleachmod-client.toml"
$optionsPath = Join-Path $runDir "options.txt"

New-Item -ItemType Directory -Force -Path (Join-Path $runDir "shaderpacks") | Out-Null
New-Item -ItemType Directory -Force -Path $configDir | Out-Null

# 1. Apply requested shader profile (if specified)
switch ($Profile) {
    "ultra" {
        $profileLines = @(
            "BLEACH_SHADOWS=false",
            "BLEACH_BLOOM=false",
            "BLEACH_GODRAYS=false",
            "BLEACH_CLOUD_STEPS=3",
            "shadowMapResolution=512",
            "shadowDistance=48.0",
            "BLEACH_BLOOM_STRENGTH=0.00"
        )
        [System.IO.File]::WriteAllText($shaderTxt, ($profileLines -join "`n") + "`n", $utf8NoBom)
    }
    "light" {
        $profileLines = @(
            "BLEACH_SHADOWS=true",
            "BLEACH_BLOOM=false",
            "BLEACH_GODRAYS=false",
            "BLEACH_CLOUD_STEPS=3",
            "BLEACH_SHADOW_TAPS=1",
            "shadowMapResolution=512",
            "shadowDistance=48.0",
            "BLEACH_BLOOM_STRENGTH=0.00"
        )
        [System.IO.File]::WriteAllText($shaderTxt, ($profileLines -join "`n") + "`n", $utf8NoBom)
    }
    "balanced" {
        if (Test-Path $shaderTxt) { Remove-Item -Force $shaderTxt }
    }
    "high" {
        $profileLines = @(
            "BLEACH_SHADOWS=true",
            "BLEACH_CLOUD_STEPS=8",
            "BLEACH_SHADOW_TAPS=9",
            "shadowMapResolution=1536",
            "shadowDistance=96.0",
            "BLEACH_EXPOSURE=1.10",
            "BLEACH_SATURATION=1.15",
            "BLEACH_TINT_STRENGTH=0.50",
            "BLEACH_BLOOM_STRENGTH=0.65"
        )
        [System.IO.File]::WriteAllText($shaderTxt, ($profileLines -join "`n") + "`n", $utf8NoBom)
    }
}

# 2. Sync shaderpack cleanly from render-lab/g2_5/shaderpack
if (Test-Path $shaderDst) {
    Remove-Item -Recurse -Force $shaderDst
}
Copy-Item -Recurse -Force $shaderSrc $shaderDst

$txtContent = if (Test-Path $shaderTxt) { [System.IO.File]::ReadAllText($shaderTxt, $utf8NoBom) } else { "" }
$isUltra = $txtContent -match "(?m)^BLEACH_SHADOWS=false\s*$"
$isLight = (-not $isUltra) -and ($txtContent -match "(?m)^BLEACH_SHADOW_TAPS=1\s*$")

# In ULTRA-LEVE, remove shadow programs from the synced run/ copy so Oculus skips the entire shadow pass cleanly
if ($isUltra) {
    foreach ($sf in @("shadow.vsh", "shadow.fsh")) {
        $sp = Join-Path $shaderDst "shaders\$sf"
        if (Test-Path $sp) { Remove-Item -Force $sp }
    }
}

$maxShadowDist = if ($isUltra) { 4 } elseif ($isLight) { 8 } else { 12 }

# 3. Write oculus.properties (UTF-8 without BOM)
$oculusLines = @(
    "#Bleach Modpack - Oculus 1.8.0 Shader Config (G3-Proto v7)",
    "colorSpace=SRGB",
    "disableUpdateMessage=false",
    "enableDebugOptions=false",
    "maxShadowRenderDistance=$maxShadowDist",
    "shaderPack=BleachPrototype-G2.5",
    "enableShaders=true"
)
[System.IO.File]::WriteAllText($oculusProps, ($oculusLines -join "`n") + "`n", $utf8NoBom)

# 4. Ensure Photon 1 is enabled in bleachmod-client.toml
if (Test-Path $clientToml) {
    $tomlText = [System.IO.File]::ReadAllText($clientToml, $utf8NoBom)
    if ($tomlText -match "(?m)^experimentalPhoton\s*=\s*false\s*$") {
        $tomlText = [regex]::Replace($tomlText, "(?m)^experimentalPhoton\s*=\s*false\s*$", "experimentalPhoton = true")
        [System.IO.File]::WriteAllText($clientToml, $tomlText, $utf8NoBom)
    }
}

# 5. Repair and update run/options.txt strictly in UTF-8 WITHOUT BOM
$requiredPacks = @(
    "file/RyujinSunV16Full.zip",
    "file/RyujinAudio15Local.zip",
    "file/RyujinAudio15HeavyMusicLocal.zip"
)

$lines = New-Object System.Collections.Generic.List[string]
if (Test-Path $optionsPath) {
    $raw = [System.IO.File]::ReadAllText($optionsPath, $utf8NoBom)
    if ($raw.Length -gt 0 -and $raw[0] -eq [char]0xFEFF) {
        $raw = $raw.Substring(1)
    }
    foreach ($line in ($raw -split "`r?`n")) {
        if ($line -eq "" -and $lines.Count -gt 0) { continue }
        $lines.Add($line)
    }
}

$updated = New-Object System.Collections.Generic.List[string]
$sawPacks = $false
$sawRenderDist = $false
$targetRenderDist = if ($isUltra) { 6 } else { 8 }

foreach ($line in $lines) {
    if ($line -match "^key_iris\.keybind\.") {
        continue
    }
    if ($line -match "^resourcePacks:(.*)$") {
        $sawPacks = $true
        $existing = @()
        try {
            $parsed = $Matches[1] | ConvertFrom-Json
            if ($parsed -is [System.Array]) { $existing = @($parsed) }
            elseif ($parsed -is [string] -and $parsed -ne "") { $existing = @($parsed) }
        } catch {
            $existing = @()
        }
        $merged = New-Object System.Collections.Generic.List[string]
        foreach ($item in $existing) {
            if ($requiredPacks -notcontains $item) { $merged.Add([string]$item) }
        }
        foreach ($req in $requiredPacks) {
            $merged.Add($req)
        }
        $json = "[" + (($merged | ForEach-Object { '"' + ($_ -replace '\\', '\\' -replace '"', '\"') + '"' }) -join ",") + "]"
        $updated.Add("resourcePacks:$json")
        continue
    }
    if ($line -match "^renderDistance:(\d+)$") {
        $sawRenderDist = $true
        $cur = [int]$Matches[1]
        if ($Profile -ne "keep") {
            $updated.Add("renderDistance:$targetRenderDist")
        } elseif ($cur -gt $targetRenderDist) {
            $updated.Add("renderDistance:$targetRenderDist")
        } else {
            $updated.Add($line)
        }
        continue
    }
    $updated.Add($line)
}

if (-not $sawPacks) {
    $json = "[" + (($requiredPacks | ForEach-Object { '"' + $_ + '"' }) -join ",") + "]"
    $updated.Add("resourcePacks:$json")
}
if (-not $sawRenderDist) {
    $updated.Add("renderDistance:$targetRenderDist")
}

$updated.Add("key_iris.keybind.toggleShaders:key.keyboard.f7")
$updated.Add("key_iris.keybind.reload:key.keyboard.f8")
$updated.Add("key_iris.keybind.shaderPackSelection:key.keyboard.f9")

[System.IO.File]::WriteAllText($optionsPath, ($updated -join "`n") + "`n", $utf8NoBom)
