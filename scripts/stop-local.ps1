# Stops services started by scripts/run-local.ps1 (or run-local.sh).
# Usage: .\scripts\stop-local.ps1                 # all of them
#        .\scripts\stop-local.ps1 payment-svc     # only the ones named
Set-Location (Join-Path $PSScriptRoot '..')
$names = if ($args.Count -gt 0) { $args } else { Get-ChildItem build\run\*.pid -ErrorAction SilentlyContinue | ForEach-Object BaseName }
foreach ($name in $names) {
    $file = "build\run\$name.pid"
    if (-not (Test-Path $file)) { "${name}: not started by run-local (no $file)"; continue }
    $id = [int](Get-Content $file)
    try { Stop-Process -Id $id -ErrorAction Stop; "stopped $name (pid $id)" }
    catch { "$name was not running (pid $id)" }
    Remove-Item $file
}
