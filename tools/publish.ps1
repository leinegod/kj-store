param(
    [Parameter(Mandatory = $true)]
    [string]$AppId,

    [string]$ApkPath = "",
    [string]$Notes = "",
    [string]$Tag = "",
    [string]$Repo = "",
    [switch]$DryRun,
    [switch]$Push
)

$ErrorActionPreference = "Stop"
$scriptPath = Join-Path $PSScriptRoot "publish.mjs"

$argsList = @($scriptPath, "--app-id", $AppId)
if ($ApkPath) { $argsList += @("--apk", $ApkPath) }
if ($Notes) { $argsList += @("--notes", $Notes) }
if ($Tag) { $argsList += @("--tag", $Tag) }
if ($Repo) { $argsList += @("--repo", $Repo) }
if ($DryRun) { $argsList += "--dry-run" }
if ($Push) { $argsList += "--push" }

& node @argsList
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}
