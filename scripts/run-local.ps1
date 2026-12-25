<#
  Starts the portfolio locally with the settings from .env.local.
  Usage:  powershell -ExecutionPolicy Bypass -File scripts\run-local.ps1
#>
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$envFile = Join-Path $root ".env.local"
if (-not (Test-Path $envFile)) { throw ".env.local not found. Run scripts\setup-local.ps1 first." }

Get-Content $envFile | Where-Object { $_ -match '^\s*[A-Z_]+=' } | ForEach-Object {
    $name, $value = $_ -split '=', 2
    Set-Item -Path "Env:$($name.Trim())" -Value $value.Trim()
}
Set-Location $root
mvn -B spring-boot:run "-Dspring-boot.run.profiles=dev"
