const assert = require('node:assert/strict');
const fs = require('node:fs');
const YAML = require('../../frontend/node_modules/yaml');
const read = path => fs.readFileSync(path, 'utf8');
const compose = YAML.parse(read('deploy/compose.yml'), { merge: true });
const imageConfig = YAML.parse(read('backend/image-storage-service/src/main/resources/application.yaml'));
assert.equal(imageConfig.server.port, 8090, '8087 is reserved for User Service');
assert.equal(compose.services['product-service'].environment.IMAGE_STORAGE_URL, 'http://image-storage-service:8090');
assert(compose.services['image-storage-service'].healthcheck.test.join(' ').includes('/8090'));
for (const path of [
  'backend/product-service/src/main/resources/application.properties',
  'backend/product-service/src/main/java/com/plant_fetlilizer_ai/product_service/client/ImageStorageClient.java',
]) assert(read(path).includes('http://localhost:8090'), path);

const infra = YAML.parse(read('deploy/observability/compose.yml'));
const overlay = YAML.parse(read('deploy/compose.telemetry.yml'), { merge: true });
for (const [name, service] of Object.entries(compose.services)) {
  if (['frontend', 'redis'].includes(name)) continue;
  const env = overlay.services[name].environment;
  assert.equal(env.OTEL_SERVICE_NAME, name);
  assert.equal(env.OTEL_SDK_DISABLED, 'false');
  assert.equal(env.OTEL_EXPORTER_OTLP_ENDPOINT, 'http://otel-collector:4318');
  assert.equal(env.OTEL_EXPORTER_OTLP_PROTOCOL, 'http/protobuf');
  assert.equal(env.OTEL_METRICS_EXPORTER, 'none');
  assert.equal(env.OTEL_LOGS_EXPORTER, 'none');
}
for (const service of Object.values(infra.services)) {
  assert(!service.image.endsWith(':latest'));
  for (const port of service.ports ?? []) assert(port.startsWith('127.0.0.1:'));
}
const collector = YAML.parse(read('deploy/observability/otel-collector.yml'));
assert.equal(collector.receivers.otlp.protocols.http.endpoint, '0.0.0.0:4318');
assert.equal(collector.exporters.otlp.endpoint, 'jaeger:4317');
assert.deepEqual(collector.service.pipelines.traces.processors, ['memory_limiter', 'batch']);
assert.deepEqual(collector.service.pipelines.traces.exporters, ['otlp']);
const dockerfile = read('backend/Dockerfile');
assert(dockerfile.includes('OTEL_SDK_DISABLED=true'));
assert(dockerfile.includes('-javaagent:/app/opentelemetry-javaagent.jar'));
console.log('PASS: image port contract, service identity, trace pipeline and local-only telemetry ports');
