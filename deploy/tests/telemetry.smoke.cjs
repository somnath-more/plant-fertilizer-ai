// Exercise OTLP ingestion and Jaeger retrieval, rather than just container startup.
const assert = require('node:assert/strict');
const { randomBytes } = require('node:crypto');
const traceId = randomBytes(16).toString('hex');
const start = BigInt(Date.now()) * 1000000n;
const payload = {
  resourceSpans: [{
    resource: { attributes: [{ key: 'service.name', value: { stringValue: 'plantcare-ci-smoke' } }] },
    scopeSpans: [{ scope: { name: 'plantcare-smoke' }, spans: [{
      traceId, spanId: randomBytes(8).toString('hex'), name: 'collector-to-jaeger', kind: 1,
      startTimeUnixNano: String(start), endTimeUnixNano: String(start + 1000000n),
    }] }],
  }],
};
async function retry(action) {
  let lastError;
  for (let attempt = 0; attempt < 30; attempt++) {
    try { return await action(); } catch (error) { lastError = error; }
    await new Promise(resolve => setTimeout(resolve, 1000));
  }
  throw lastError;
}
async function main() {
  await retry(async () => {
    const response = await fetch('http://127.0.0.1:4318/v1/traces', {
      method: 'POST', headers: { 'content-type': 'application/json' },
      body: JSON.stringify(payload), signal: AbortSignal.timeout(2000),
    });
    assert(response.ok, `OTLP HTTP ${response.status}`);
    const result = await response.json();
    assert.equal(Number(result.partialSuccess?.rejectedSpans ?? 0), 0);
  });
  await retry(async () => {
    const response = await fetch(`http://127.0.0.1:16686/api/traces/${traceId}`, {
      signal: AbortSignal.timeout(2000),
    });
    assert(response.ok);
    const result = await response.json();
    assert(result.data?.some(trace => trace.traceID === traceId &&
      trace.spans.some(span => span.operationName === 'collector-to-jaeger')));
  });
  console.log('PASS: a trace sent through the Collector is queryable in Jaeger');
  if (process.argv.includes('--application')) {
    // A unique parent proves this trace came from this instrumented HTTP request.
    const applicationTraceId = randomBytes(16).toString('hex');
    await retry(async () => {
      const response = await fetch('http://127.0.0.1:18090/telemetry-smoke', {
        headers: { traceparent: `00-${applicationTraceId}-${randomBytes(8).toString('hex')}-01` },
        signal: AbortSignal.timeout(2000),
      });
      assert.equal(response.status, 404, 'Spring handles the intentionally missing endpoint');
      await response.text();
    });
    await retry(async () => {
      const response = await fetch(`http://127.0.0.1:16686/api/traces/${applicationTraceId}`, {
        signal: AbortSignal.timeout(2000),
      });
      assert(response.ok);
      const result = await response.json();
      assert(result.data?.some(trace => Object.values(trace.processes ?? {})
        .some(process => process.serviceName === 'image-storage-service')));
    });
    console.log('PASS: instrumented Java service propagates and exports the HTTP request trace');
  }
}
main().catch(error => { console.error(error); process.exitCode = 1; });
