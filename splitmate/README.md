# SplitMate, Phase 1: Firebase foundation

Needs Node 20+ and Java 21.

    npm install
    npm test            # rules tests against the emulators
    npm run emulators   # UI at http://localhost:4000

`demo-splitmate` is emulator-only and needs no Firebase account.

## Cloud setup (dev, test, prod)
1. Create three Firebase projects; put their real IDs in `.firebaserc`.
2. Enable Authentication (Email/Password).
3. Create Firestore in Native mode. The location cannot be changed later.
4. Set up Cloud Storage (check plan requirements) and a budget alert.
5. `npx firebase login`, then `npx firebase deploy --only firestore,storage --project dev`
6. In Firestore, add a TTL policy on `idempotencyKeys.expiresAt`; write that field as a timestamp.

Never commit service-account keys.
