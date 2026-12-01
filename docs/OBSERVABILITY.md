# OpenTelemetry tracing

The existing seven Java services use the pinned OpenTelemetry Java agent 2.22.0 in Docker images. Instrumentation is disabled by default. Enable it explicitly using the overlay below. This first increment exports **traces only** via OTLP/HTTP to Collector 0.140.0 and Jaeger 2.13.0. Metrics, centralized logs, dashboards and persistent trace storage are later work.

## Run services from your IDE

From the repository root, start Docker Desktop and run:

```powershell
docker compose -f deploy/observability/compose.yml up -d
mvn org.apache.maven.plugins:maven-dependency-plugin:3.9.0:copy "-Dartifact=io.opentelemetry.javaagent:opentelemetry-javaagent:2.22.0" "-DoutputDirectory=$env:TEMP/plantcare-otel"
```

For each service, add this IDE VM option (replace `<TEMP>` with your actual Windows temp directory):

```text
-javaagent:<TEMP>/plantcare-otel/opentelemetry-javaagent-2.22.0.jar
```

Set these environment variables separately for each launch configuration, changing the service name:

```text
OTEL_SDK_DISABLED=false
OTEL_SERVICE_NAME=product-service
OTEL_EXPORTER_OTLP_ENDPOINT=http://localhost:4318
OTEL_EXPORTER_OTLP_PROTOCOL=http/protobuf
OTEL_TRACES_EXPORTER=otlp
OTEL_METRICS_EXPORTER=none
OTEL_LOGS_EXPORTER=none
OTEL_PROPAGATORS=tracecontext,baggage
OTEL_TRACES_SAMPLER=parentbased_traceidratio
OTEL_TRACES_SAMPLER_ARG=1.0
```

Restart the service. Instrument the gateway and downstream services to see a connected request trace. Plain IDE launches are not instrumented merely by setting environment variables; the VM agent option is required.

## Run application containers

Build the new backend images first; previously published images do not contain the agent. Use real runtime configuration instead of the example credentials:

```powershell
docker compose -f deploy/observability/compose.yml up -d
docker compose --env-file deploy/runtime.env -f deploy/compose.yml -f deploy/compose.telemetry.yml up -d
```

Both commands must use project `plant` (the default in these files) so containers share a network. The overlay uses 10% parent-based root sampling; IDE instructions use 100% for local troubleshooting. Do not add `--remove-orphans` when operating these separate Compose stacks: each stack intentionally omits the other's services. The existing release scripts use `--remove-orphans`, so this optional development stack is **not integrated into automated server deployment**.

Jaeger is at http://localhost:16686. Collector ingestion is at http://localhost:4318. Both published ports bind only to loopback. Jaeger uses in-memory storage and loses traces on restart. This configuration is for local development; production requires authenticated/encrypted ingestion, retention and resource planning.

## Verify

```powershell
node deploy/tests/telemetry.test.cjs
node deploy/tests/telemetry.smoke.cjs
```

The smoke test sends a unique trace through Collector and retrieves it from Jaeger. CI also builds the image-storage Docker image and runs the smoke test with `--application`: an HTTP request carrying a unique W3C trace parent must produce a matching Java service trace in Jaeger. Then exercise a real product request through the gateway and search Jaeger for `api-gateway` and `product-service`; confirm the downstream span shares the trace. Trace propagation across application services still requires this end-to-end check.

Do not add passwords, JWTs, payment details, personal data or request bodies as span attributes. HTTP header capture is not enabled. Inspect emitted spans before enabling telemetry outside development.

## Disable

Recreate application containers without the telemetry overlay to restore the image default `OTEL_SDK_DISABLED=true`. For IDE launches, remove the VM agent option. Stop the local tracing stack:

```powershell
docker compose -f deploy/observability/compose.yml down
```

References: [Java agent](https://opentelemetry.io/docs/zero-code/java/agent/), [Collector configuration](https://opentelemetry.io/docs/collector/configuration/), [Jaeger setup](https://www.jaegertracing.io/docs/2.13/getting-started/).
