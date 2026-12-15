# Builds and starts all four demo services in the background, each with the OpenTelemetry
# Java agent, so their traces show up in Jaeger (http://localhost:16686).
# Needs the infrastructure running first: docker compose up -d --wait
# Logs: build\run\<service>.log   Stop with: .\scripts\stop-local.ps1
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')

.\gradlew.bat -q bootJar otelAgent
if ($LASTEXITCODE -ne 0) { throw 'build failed' }
New-Item -ItemType Directory -Force build\run | Out-Null
$agent = (Resolve-Path build\otel\opentelemetry-javaagent.jar).Path
# Prefer JAVA_HOME's java: the "java" on PATH can be a launcher that starts the real JVM as a
# child process, and then the recorded pid would not be the service.
$java = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin\java.exe' } else { 'java' }
$endpoint = if ($env:OTEL_EXPORTER_OTLP_ENDPOINT) { $env:OTEL_EXPORTER_OTLP_ENDPOINT } else { 'http://localhost:4318' }

foreach ($name in 'inventory-svc', 'payment-svc', 'order-svc', 'notify-svc') {
    $jar = Get-ChildItem "demo-services\$name\build\libs\$name-*.jar" | Where-Object Name -notlike '*-plain.jar' | Select-Object -First 1
    $env:OTEL_SERVICE_NAME = $name
    $env:OTEL_EXPORTER_OTLP_ENDPOINT = $endpoint
    $env:OTEL_RESOURCE_ATTRIBUTES = 'service.namespace=incident-copilot,deployment.environment.name=local'
    $env:OTEL_METRICS_EXPORTER = 'none'
    $env:OTEL_LOGS_EXPORTER = 'none'
    $p = Start-Process $java -ArgumentList "-javaagent:`"$agent`"", '-jar', "`"$($jar.FullName)`"" `
        -RedirectStandardOutput "build\run\$name.log" -RedirectStandardError "build\run\$name.err.log" `
        -WindowStyle Hidden -PassThru
    Set-Content "build\run\$name.pid" $p.Id
    "started $name (pid $($p.Id)), log: build\run\$name.log"
}

'waiting for services to become ready...'
foreach ($port in 8082, 8083, 8081, 8084) {
    for ($i = 0; $i -lt 90; $i++) {
        try { Invoke-RestMethod "http://localhost:$port/actuator/health/readiness" | Out-Null; "  :$port ready"; break }
        catch { Start-Sleep 2 }
    }
}
