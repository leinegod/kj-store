param(
    [string]$OutputDir = "C:\Users\lenovo\Desktop\手机共享文件夹"
)

$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSScriptRoot
Push-Location $projectRoot

try {
    $env:JAVA_TOOL_OPTIONS = ""
    Write-Host "正在编译 KJ Store Release APK ..."
    & .\gradlew.bat assembleRelease --no-daemon
    if ($LASTEXITCODE -ne 0) {
        throw "Gradle Release 构建失败"
    }

    $apkPath = Join-Path $projectRoot "app\build\outputs\apk\release\app-release.apk"
    if (-not (Test-Path $apkPath)) {
        throw "未找到输出 APK: $apkPath"
    }

    $sdkRoot = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { Join-Path $env:LOCALAPPDATA "Android\Sdk" }
    $aapt2 = Get-ChildItem (Join-Path $sdkRoot "build-tools") -Recurse -Filter "aapt2.exe" |
        Sort-Object FullName -Descending | Select-Object -First 1 -ExpandProperty FullName

    $versionName = "1.0.0"
    if ($aapt2) {
        $badging = & $aapt2 dump badging $apkPath | Select-Object -First 1
        if ($badging -match "versionName='([^']+)'") {
            $versionName = $Matches[1]
        }
    }

    if (-not (Test-Path $OutputDir)) {
        New-Item -ItemType Directory -Path $OutputDir -Force | Out-Null
    }
    $targetPath = Join-Path $OutputDir "KJStore-v$versionName.apk"
    Copy-Item -Path $apkPath -Destination $targetPath -Force
    Write-Host "已生成并复制 APK 到: $targetPath"
}
finally {
    Pop-Location
}
