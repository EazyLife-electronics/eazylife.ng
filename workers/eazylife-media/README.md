# EazyLife Media Worker

Cloudflare Worker currently used by the EazyLife admin media manager:

- Worker URL: `https://eazylife-media.damzyeazy.workers.dev`
- Repository source location: `src/index.js`
- ImageKit product folder: `/eazylife/products`

## Important: initial source synchronisation

The deployed Worker is currently longer than the files in this repository and its complete source has not yet been copied here.

1. Open the existing `eazylife-media` Worker in the Cloudflare dashboard.
2. Copy its complete current deployed source.
3. Replace the placeholder in `src/index.js` with that complete source.
4. Commit the file to this repository.
5. Review and test the committed source before deploying any changes.

**Do not deploy the placeholder.** Until the current deployed code is copied here, the Cloudflare dashboard remains the only complete source of the live Worker.

## Secrets and configuration

Never commit ImageKit private keys, signing secrets, Firebase service-account credentials, tokens or other secrets. Keep these in Cloudflare Worker secrets/environment variables. Document variable names and non-secret configuration only.

## Change policy

- Make Worker changes in a feature branch and review them before deployment.
- Preserve the existing authentication and admin authorization checks.
- Test upload, listing, rename/delete and failure paths before production deployment.
- Record the deployed commit/version and deployment date in the project change log.
