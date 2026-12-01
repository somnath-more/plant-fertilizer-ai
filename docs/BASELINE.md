# PlantCare baseline

Existing services: registry 8761, gateway 8080, auth 8081, product 8082, order 8083, blog 8086 and image storage **8090**. Port 8087 is reserved for the planned User Service. Restart image storage and Product together; update any external `IMAGE_STORAGE_URL` override that still points to 8087. Gateway uses Eureka by service name and needs no hard-coded image port change.

The image server setting, Product configuration and Java fallback, Compose client URL and Compose healthcheck must agree on 8090. `deploy/tests/telemetry.test.cjs` checks this contract and telemetry configuration. Existing backend CI runs Maven verify for all seven services with MySQL and Redis; frontend CI builds the UI and validates deployment/rollback configuration.

## Baseline findings retained for subsequent PRs

- The gateway JWT filter exists but is not attached to configured routes. Security enforcement and resource ownership need a dedicated follow-up.
- Both product and order gateway routes declare `/v1/graphql`; the first matching route handles the request. The Vite and Nginx frontend proxies currently forward `/api/` requests only. Separate endpoint contracts need a follow-up before exposing both GraphQL APIs.
- Current automated context tests do not prove full checkout, image upload or browser login behavior.

## Manual smoke checklist

Use a development database and provider test credentials. Start registry, dependencies and services, then gateway and frontend.

- Register/login, retrieve products, and read blogs through the gateway.
- Upload a product image, verify the request reaches image storage on 8090, and load the returned public image URL.
- Create a test order and verify the existing payment flow in provider test mode.
- Confirm Eureka advertises reachable addresses and image-storage-service on 8090.
- Enable tracing as described in [OBSERVABILITY.md](OBSERVABILITY.md), make a product request and inspect its gateway/downstream trace.

Record results in the PR. Do not report these checks as passed until actually exercised.
