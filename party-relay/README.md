# Orvi Party relay
The relay is an optional independent Cloudflare Worker with Durable Objects. No default production host is included.

## Local verification (no deployment)
Run `node test-local.mjs` for offline routing and authorization tests; it uses fake bindings and is not a deployed Worker.
Install Node.js 22+ and authenticate to Cloudflare only for deployment. From this directory:
```sh
npx wrangler@4 dev --local
# In another terminal, from this directory:
node test.mjs http://localhost:8787
```
Use the exact Worker host only after local and real-device smoke tests.

## Production deployment (requires owner approval)
Use an OrviTube-owned Cloudflare account. Review the relay's privacy, rate, usage and Durable Object settings, then run:
```sh
npx wrangler@4 deploy --dry-run
npx wrangler@4 deploy
```
For CI use account-scoped credentials from encrypted environment secrets, never commit or embed them. Do not deploy before owner approval. Use the assigned HTTPS host with `-PorviPartyRelay=https://YOUR-ORVI-RELAY-HOST` when building a debug APK. Verify this with two phones before any release. No other project's relay should be used.
