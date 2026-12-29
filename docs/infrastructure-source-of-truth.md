# Infrastructure source of truth

This repository should contain reviewable copies of the infrastructure code that affects EazyLife.

## Firebase / Cloud Firestore

- Rules file: `/firestore.rules`
- This file already exists in the repository and is tracked by Git.
- Before changing Firebase rules, compare this file with the currently published rules in the Firebase Console or Firebase CLI.
- If the console has newer rules, copy the complete live rules into this file first, review and commit that baseline, then make changes.
- Do not deploy rules from an unverified or stale local copy.
- Keep Firebase project identifiers in deployment configuration, but never commit private keys or service-account credentials.

## Cloudflare media Worker

- Worker: `eazylife-media`
- Live endpoint: `https://eazylife-media.damzyeazy.workers.dev`
- Tracked source target: `/workers/eazylife-media/src/index.js`
- Initial source synchronisation is pending. Copy the complete currently deployed Worker code into that file before making functional Worker changes or deploying from this repository.
- Worker setup and safe synchronisation steps: `/workers/eazylife-media/README.md`

## Rule for future infrastructure changes

The deployed service and this repository must not silently drift apart. Before modifying a live Worker or Firestore rules:

1. Obtain the current deployed version.
2. Ensure the repository copy matches it.
3. Commit the baseline.
4. Make the proposed change in a branch.
5. Review and test.
6. Deploy deliberately, then record the deployed version/commit.

Never commit secrets, API private keys, Firebase service-account JSON or bearer tokens.
