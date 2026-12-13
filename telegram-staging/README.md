# Pakmono Telegram staging v0.2.1

This module is independent of the Android APK workflow and existing pakmono-rea-staging Worker. It implements an owner-only private-chat command responder; it does not run REA actions or send APKs. No production webhook changes are made by this branch.

## Local regression tests

Run `node telegram-staging/worker.test.mjs` and `node --test telegram-staging/worker.http.test.mjs` with Node 20 or newer. These tests use synthetic Telegram responses and do not contact Telegram. The HTTP adapter suite exercises real Node Request/Response objects, bounded payload reading, access rejection, reply receipt and retry behavior. Real credentials, Telegram delivery and deployed Cloudflare runtime still need separate verification.

## REA regression and diagnostics

Run `node --test telegram-staging/rea.test.mjs`. V0.2.0 reproduced cache saturation (`full` after completed entry fills cache); V0.2.1 reclaims a completed entry, preserves pending entries, rejects malformed mentions and invalid message receipts. All 4 REA tests passed locally under Node v22.16.0 with synthetic Telegram API responses; worker and test Git blob hashes matched the locally tested files.

Run `node telegram-staging/diagnose.mjs` from an authorized environment with TELEGRAM_BOT_TOKEN supplied via private environment configuration. Optionally set TELEGRAM_EXPECTED_WEBHOOK_URL for comparison. The diagnostic calls getMe and getWebhookInfo only; it prints redacted status, never a token, raw error or webhook URL. A successful identity check is not a live reply test. It has not been executed against Telegram.

## Cloudflare staging gate

1. Verify the account's Workers Free plan / RM0 limits before creating an isolated Worker named `pakmono-telegram-staging`. Use `worker.mjs` as an ES module entrypoint. No paid bindings, schedules or databases are required.
2. Set `TELEGRAM_BOT_TOKEN`, `TELEGRAM_WEBHOOK_SECRET` (32–256 URL-safe random characters) and `TELEGRAM_ALLOWED_USER_ID` (owner's numeric Telegram user ID) as private configuration in Cloudflare. Never commit credentials, put them in URLs shown to people, or paste them into chat.
3. Before registering any webhook, use an authorized private Bot API session to verify getMe username equals pakmonobot and inspect getWebhookInfo. Record current webhook state without publishing its secret or sensitive URL. Confirm there is no competing polling consumer. A Telegram bot supports one webhook at a time; use a separate test bot or obtain explicit approval for cutover.
4. Use the staging Worker `/health` endpoint. HTTP 503 means required config is missing; HTTP 200 means configuration exists, not live verification. The worker accepts POST `/telegram` with Telegram's secret-token header, ignores unauthorized/private-chat mismatches and verifies bot identity before sending a reply.
5. With explicit cutover authorization, register the webhook URL ending in `/telegram` with the same secret token and allowed_updates limited to message. Do not drop pending updates without separate approval. Send `/start`, `/ping`, `/version` from the authorized account and confirm replies. Recheck webhook delivery errors; record only redacted evidence.
6. Roll back to the previously approved webhook configuration if the smoke test fails. Do not change other Workers or bot tokens. Avoid sending unsolicited messages.

## Known limitations

- `/apk` is informational only; no storage or APK delivery integration is enabled here.
- `/status` and `/health` Telegram replies do not claim REA backend health.
- Bounded in-memory deduplication suppresses known successful retries for up to 10 minutes (completed records may be evicted when the cache is full) and rejects concurrent duplicates in the same Worker isolate. It is not persistent across isolates/restarts; an ambiguous send failure may still result in duplicate delivery. A persistent design requires a separately verified RM0 storage configuration.
- No paid plan is authorized by this change. No deploy or webhook registration is performed by the repository itself.
