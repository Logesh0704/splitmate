# Firestore schema (version 1)

Money is integer minor units. Dates are `YYYY-MM-DD`; instants are server timestamps.
Field examples are in the architecture document, section 5.

| Path | Purpose |
|---|---|
| `users/{userId}` | Profile; userId is the Firebase Auth UID |
| `groups/{groupId}` | Name, currency, timeZone, status |
| `.../members/{memberId}` | Role, join/leave dates; `userId` is null for guests |
| `.../expenses/{expenseId}` | Payers, splits, version, status (ACTIVE, VOIDED) |
| `.../recurringExpenses/{recurringId}` | Bill template |
| `.../balances/{memberId_currency}` | Derived, rebuildable |
| `.../settlements/{settlementId}` | Repayments |
| `.../activities/{activityId}` | User-facing feed |
| `.../auditLogs/{auditId}` | Append-only audit trail |
| `invitations/{tokenHash}` | Single-use invite, 7-day expiry |
| `idempotencyKeys/{userId_key}` | Request hash, result, expiry |

Queries: a user's groups = collection group `members` by `userId`; recurring job =
collection group `recurringExpenses` by `status`.
