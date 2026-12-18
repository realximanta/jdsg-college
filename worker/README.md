# Campus companion API (v3)

This separate Cloudflare Worker serves the native Android companion. It is not the college's identity system, a replacement for the Go/web portal, or proof of college affiliation. There are no demo accounts or seeded student records. Changes in this folder do not deploy anything.

## Offline verification

Run `node --test` from this folder on Node 24+. There are no runtime or test dependencies. Tests exercise the actual Worker handler, migration in an in-memory SQLite adapter, synthetic Google-signed test tokens, KV snapshots and private object storage. A passed suite does **not** verify production Google credentials or deployed Cloudflare bindings.

## Provisioning (operator only)

1. Create a **separate** staging D1 database, KV namespace for *public notices only*, private R2 bucket (disable r2.dev and public/custom-domain access), and rate-limit namespace using a recent Wrangler 4 CLI (4.36+). Do not reuse production v2 resources. Keep account tokens, Cloudflare IDs, local configs and private profile information outside Git.
2. Copy `wrangler.example.jsonc` to the ignored `wrangler.jsonc`. Fill real binding names/IDs and an account-unique rate-limiter namespace; configure an explicit HTTPS route for staging. The template disables public workers.dev and preview URLs. Confirm budget/limits and data retention before any real enrollment.
3. Configure a Google OAuth web/server client ID for the Worker and the same audience in Android. Register the Android package and signing fingerprint in the same Google project. A client ID is public, not a client secret. Leave it empty to keep accounts disabled. The mobile API accepts no passwords; it does not use the old Go server or v2 sessions.
4. Use `wrangler d1 migrations apply DB --local` for disposable local verification. Production and staging remote migration/deployment require deliberate operator action; no deploy workflow or release is provided. Route only this native API; leave the legacy portal on its own origin.
5. After approved deployment, verify an actual test identity (two test accounts for isolation), sign-out, editing, avatar removal, full deletion and notification polling before inviting any users. Check Google consent, backup retention, R2 privacy, local serial numbers, and operator access controls separately.

## Wire contract

All timestamps are ISO-8601 UTC. All errors are JSON `{"error":"code"}`. Do not log request bodies, tokens, nonces or profile data.

| Method / route | Result |
|---|---|
| GET /live | API liveness only; not binding health. |
| GET /v1/notices | `{notices:[{id,title,url,date,category,summary}],updatedAt,stale}`. No sign-in. |
| POST /v1/auth/challenge | `{nonce}`, valid once for five minutes. Give the exact nonce to Google. |
| POST /v1/auth/google | JSON `{idToken,nonce}` → `{token,expiresAt,profile}`. |
| GET /v1/profile | Bearer → `{profile}`; owner only. |
| PUT /v1/profile | Bearer + JSON with only changed editable fields → `{profile}`; unknown fields rejected. |
| DELETE /v1/auth/session | Bearer → 204. Existing bearer revoked immediately. |
| PUT / GET / DELETE /v1/profile/avatar | Bearer, owner-only WebP, 500 KiB maximum; write/delete return 204, missing image 404. No public avatar URL. |
| DELETE /v1/profile | Bearer → 204. Erases profile, drops sessions, removes the private image (failed object deletions are kept in a durable retry queue); re-sign-in creates a new unverified account. Provider's Google account unaffected. |

**Profile shape:** email, displayName, requestedRole (student/teacher), verificationStatus, course, department, hasAvatar. Only displayName, requestedRole, course and department are editable. There is no collection or storage of phone numbers, emergency contacts, roll numbers, rosters or exact student schedules. Profiles are never indexed or listed by a public route.

**Identity & review:** Google verifies control of an identity, not enrolment or employment. The Worker verifies Google's RS256 signature via the fixed published JWKS endpoint, audience, issuer, expiry, issuance time, verified email, subject and single-use nonce. Sessions are random 256-bit opaque bearer tokens, hash-only at rest, valid seven days. Auth endpoints require a per-location Cloudflare rate limiter. Editing academic identity places it into pending review; no public API grants privileges or accesses an unverified teacher directory. Only an authorized institutional operator with restricted D1 access should independently establish evidence and approve/reject, using the account's *opaque id and reviewed revision* (not email alone). Example parameterized transaction for an operator tool: `UPDATE accounts SET verification = 'verified' WHERE id = ? AND review_revision = ? AND verification = 'pending'`; require one affected row, otherwise re-review. Do not request or post rosters in a public GitHub issue. Without a verifier, the status honestly remains pending. Google and logging provider retention is separate from application deletion.

**Notice coverage:** scheduled refresh and cold start use only the publicly published WordPress `notifications` category at https://jdsgcollege.edu.in/category/notifications/. Category ID is resolved by slug; the newest 50 posts are sorted by publication date. Titles classify presentation filters (Exams, Admissions, General); use the college site for authoritative categories and any separately posted exam, routine and department announcements. No entries from documents, directories, student accounts, forms or private lists are ingested. Old publication dates remain old; updatedAt is the last successful sync, not a document date. A stale snapshot survives upstream failures, while never-synced/unavailable returns 503. Guest alerts are opt-in Android polling, not a server subscription or a guarantee of immediate delivery.
