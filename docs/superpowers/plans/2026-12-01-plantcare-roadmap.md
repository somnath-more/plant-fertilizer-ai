# PlantCare Implementation Roadmap

**Goal:** Extend the existing ecommerce application through independently reviewable PRs, retaining working integrations.

**Status:** Proposed roadmap, not an executable implementation specification. Each phase needs repository inspection and a focused implementation plan before coding.

## Service ownership

| Service | Port | Owns |
| --- | --- | --- |
| Eureka | 8761 | Registration and discovery |
| Gateway | 8080 | Routing, authentication checks, rate limits, CORS |
| Auth | 8081 | Credentials, Google sign-in, token issuance and refresh |
| Product | 8082 | Catalog, pricing, stock, REST and GraphQL |
| Order | 8083 | Server-side cart, order lifecycle and stock coordination |
| Chatbot | 8084 | OpenAI integration and bounded product/plant assistance |
| AI Image | 8085 | FastAPI disease inference, model version and confidence |
| Blog | 8086 | Articles and publishing |
| User | 8087 | Profiles, addresses and notification preferences |
| Notification | 8088 | Email/SMS delivery and delivery history |
| Payment | 8089 | Razorpay/Stripe attempts, webhooks and refunds |
| Image Storage | 8090 (proposed) | Existing Cloudflare R2 upload integration |

Keep Image Storage as a supporting service; its current 8087 port conflicts with User. Update clients and deployment configuration together. Each stateful service owns its data; no cross-service database queries. Auth retains identity IDs when profile data moves to User. Product alone owns stock; Payment alone owns payment state.

## Ordered phases and PR boundaries

1. **Baseline and boundaries:** Confirm current routes, security, GraphQL endpoints and deployment behavior; document API ownership. Resolve the image port conflict and verify upload/display. Retain CI builds/tests for affected services. OpenTelemetry is deferred to a later PR.
2. **Gateway security:** Wire JWT validation, enforce service-side authorization for sensitive operations, define public/customer/admin access. Verify expired, invalid, missing and wrong-role tokens and cross-user resource access. Gateway remains the sole public backend entry point except explicitly exposed provider callbacks.
3. **Redis rate limits:** Limit browsing and login separately, identify trusted proxy IPs, use verified user IDs for authenticated requests, return 429 and retry guidance. Choose and test Redis-outage behavior per endpoint. Avoid a blanket IP limit that locks out shared networks.
4. **Contracts and persistence:** Consistent validation/errors, correlation IDs, product/blog pagination; introduce Flyway through reviewed baselines for existing databases. Verify upgrades against representative existing data before replacing ddl-auto=update.
5. **User extraction:** Move profile/address/preferences functionality from Auth into User without changing identity IDs. Migrate data and callers; protect profile ownership; preserve login/Google sign-in. Do not run competing profile writers during migration.
6. **Cart and stock:** Persist cart by user; compute prices from Product on checkout; atomically reserve stock with expiry/release. Persist order transitions and compensation decisions. Test concurrent last-item checkout, price changes and abandoned checkout.
7. **Payment correctness and extraction:** First protect current Razorpay checkout, then move it behind Payment Service. Server computes amount/currency; durable idempotency keys prevent repeated payment creation. Verify signed webhooks using provider-required raw payloads, deduplicate provider events, tolerate reordered callbacks, reconcile uncertain payments, and test refunds. Preserve the existing checkout contract during migration.
8. **Kafka integration:** Add local/deployment infrastructure and versioned event envelopes: eventId, eventType, schemaVersion, aggregateId, occurredAt, correlationId, payload. Persist outbox records with state changes; publish asynchronously. Deduplicate consumers with durable records, partition by aggregate, implement bounded retries and dead-letter handling. Test broker outage and crash-after-publish replay; never claim exactly-once external effects.
9. **Email notifications:** Notification consumes confirmed business events; render templates, persist per-channel delivery attempts and preferences. Use a local mail sink before a production provider. Test duplicates, transient/permanent provider failures, and replay. Define handling for ambiguous provider timeouts to minimize duplicate messages.
10. **SMS notifications:** Add an SMS adapter and provider delivery callbacks. Validate phone format and consent/preferences; keep transactional and marketing policies separate. Add bounded retries and delivery tracking. An SMS/email failure must not undo payment or order state.
11. **Stripe:** Add a second PaymentProvider adapter after Razorpay is reliable. Preserve provider-specific webhook verification and lifecycle mapping; test success/failure/cancel/refund paths with provider test environments. Define supported currencies and payment-method differences before exposing provider choice.
12. **Product experience:** Small PRs for wishlist, verified-purchase reviews, admin moderation, order history/tracking and blog publishing. Add Redis caching only for measured hot catalog reads with explicit TTL/invalidation; never use cache as authoritative stock or payment state.
13. **Chatbot:** Introduce OpenAI behind a server-side adapter. Add authenticated access, usage limits, timeouts, budget controls and minimal chat retention. Treat retrieved/user text as untrusted. Any order/profile tool must enforce caller permissions; no autonomous payment or order mutation initially. Verify isolation, injection attempts and upstream failures.
14. **Plant disease inference:** Establish a licensed dataset, model and held-out evaluation before claiming detection quality. Bound upload size/type, validate images, version model outputs, expose confidence and an uncertain result, and document limitations. Deploy FastAPI behind the gateway with inference concurrency/time limits. Evaluate per-class accuracy and unsupported images.
15. **Operational hardening:** Queued for later: OpenTelemetry instrumentation, Collector and a trace backend, followed by metrics, log export, dashboards and retention planning. Also cover health/readiness, secret handling, database backups, restore tests, dependency scanning and end-to-end smoke tests. Add service-call timeouts/circuit breakers; retries require explicit idempotency. Introduce relevant controls alongside integrations; OpenTelemetry remains outside the first PR.

## Patterns and SOLID

- Constructor injection and focused application services: SRP and DIP.
- PaymentProvider with Razorpay/Stripe adapters: Strategy, Adapter, OCP and DIP. Shared contracts must preserve LSP without hiding provider-specific capabilities.
- EmailSender and SmsSender as separate ports: Adapter and ISP; no forced unsupported channel operations.
- Kafka domain-event subscribers: publish/subscribe; outbox and consumer deduplication for reliable delivery.
- Explicit order/payment transition rules: State pattern only if complexity warrants state objects; otherwise validated transition tables.
- Repository interfaces for persistence access; do not add wrapper layers with no behavioral purpose.
- Add a brief comment at the abstraction or decision explaining the pattern/principle and its benefit. Do not label every method or use patterns merely to satisfy a checklist.

Example comment: `// Strategy + DIP: checkout depends on PaymentProvider so provider integrations can change independently.`

## Daily delivery workflow

- Select one bounded behavior, inspect current code, and write a focused task plan with exact files/interfaces.
- Add meaningful failing tests, implement, and verify affected behavior; use integration tests for infrastructure boundaries.
- Open a focused PR with behavior, migration/config changes, verification evidence and rollback considerations.
- Keep unrelated edits out of each PR. Larger phases take multiple daily PRs; do not force one microservice per day.
- Review and merge deliberately; daily automation is not configured by this document.

## Decisions before the relevant phase

- Confirm Image Storage port 8090 and the User extraction boundary.
- Choose email/SMS providers and sending identity; use local/test adapters until then.
- Decide supported Stripe regions/currencies when implementing Stripe.
- Select the disease dataset/model and acceptance criteria before inference implementation.
- Record detailed architecture choices per subsystem rather than implementing all services at once.
