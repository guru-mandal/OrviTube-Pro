# Orvi Party relay
The relay is an optional independent Cloudflare Worker with Durable Objects. The owner-approved production origin is https://orvitube-party.mandalprimeloots.workers.dev.

## Local verification (no deployment)
Run `node test-local.mjs` for offline routing and authorization tests; it uses fake bindings and is not a deployed Worker.
Install Node.js 22+ and authenticate to Cloudflare only for deployment. From this directory:
```sh
npx wrangler@4 dev --local
# In another terminal, from this directory:
node test.mjs http://localhost:8787
```
Use the exact Worker host for synthetic protocol tests. Two-phone playback testing is required before release.

## Production deployment (requires owner approval)
Use an OrviTube-owned Cloudflare account. Review the relay's privacy, rate, usage and Durable Object settings, then run:
```sh
npx wrangler@4 deploy --dry-run
npx wrangler@4 deploy
```
For CI use account-scoped credentials from encrypted environment secrets, never commit or embed them. Do not deploy before owner approval. The January draft defaults to the approved production origin in `gradle.properties`; override using `-PorviPartyRelay=https://YOUR-ORVI-RELAY-HOST` or set it empty to disable. Cloudflare automatic builds are disabled and the deployed relay source is pinned to commit `f54985459ffbebd1cbda83658f179f373121a150`. Verify this with two phones before any release. No other project's relay should be used.
