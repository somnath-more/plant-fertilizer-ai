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

console.log('PASS: image service, Product client and Compose agree on port 8090');
