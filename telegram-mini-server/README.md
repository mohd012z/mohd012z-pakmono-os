# MSA Telegram Recovery Server v0.2.0 — preferred architecture

This branch adds a token-free gateway and per-bot isolated responders. Do not deploy the earlier all-token gateway entrypoint for recovery. All services and routes start disabled.

## Entrypoints

- Gateway: gateway.mjs + gateway-core.mjs, using wrangler.gateway.toml.
- Isolated responder: isolated-worker.mjs + worker.mjs + core.mjs. Deploy one separately configured instance per owned bot.
- Gateway bindings: PAKMONO_SERVICE, NEWS_SERVICE, MART_SERVICE, MSA_SERVICE, LOLA_SERVICE. These are fixed Cloudflare service bindings, not user-provided URLs.
- Each responder requires its own BOT_ALIAS, BOT_ENABLED, BOT_TOKEN, BOT_SECRET and BOT_OWNER_ID. BOT_BACKEND is optional and read-only.
- The gateway requires GATEWAY_ENABLED and individual route flags to be true only after configuration verification. Never provision Telegram bot tokens in the gateway.

## Recovery order

1. Confirm the Cloudflare plan and account integrity from a clean device. No paid feature or subscription is authorized. Review existing audit logs; preserve evidence and do not delete original Workers.
2. Verify bot ownership in BotFather. If compromise is suspected, revoke and replace affected credentials through the official interface. Enter replacement credentials directly into the corresponding isolated service's private configuration; never commit them.
3. Deploy the gateway and each responder privately with all switches disabled. Configure fixed service bindings and confirm deployment configuration. Do not provision production webhook URLs until staging validation succeeds.
4. In an authorized private Bot API environment, verify getMe and getWebhookInfo for each bot. Record prior configuration securely, not in Git. Preserve pending updates. Run owner-only smoke tests using a separate staging bot if possible.
5. Recovery order: Pakmono, News, MART, MSA, LOLA. Enable only the relevant service and route after verifying identity; switch each webhook only with explicit cutover authorization. Validate /start, /ping and /version replies in Telegram. Roll back to an approved known-clean configuration if validation fails.
6. Verify specialized APK, news, AI and model-storage backends separately. The current responders provide basic command recovery and optional read-only health checks, not the full original feature sets.
7. Keep the original services and independent recovery copies. A direct fallback endpoint requires separate configuration and authorization. Do not automatically overwrite webhooks or delete evidence.

## Verification and limitations

The new gateway router passed 13/13 synthetic tests in the JavaScript sandbox (five routes, method and route validation, switches, missing service, isolated failure). The original router previously passed 16 mock cases. Run node gateway.test.mjs and node core.test.mjs under Node 20+. The new HTTP adapters and isolated runtime have not been tested on Cloudflare. No real Telegram reply is verified.

Separate Worker credentials reduce cross-bot token exposure, but the gateway still processes webhook payloads and secrets and all services on one Cloudflare account share the account-level failure domain. This is not independent disaster recovery. Persistent deduplication and queues are absent. No deployment, token rotation, webhook migration or account-plan change has been performed.

## Non-disruptive recovery policy

Before any deployment or webhook cutover, run `node preflight.mjs` with each bot's token supplied privately as `<PREFIX>_TOKEN` and an actual owner-observed reply recorded as `<PREFIX>_OBSERVED_REPLY` (`yes`, `no`, or unset). Only `getMe` and `getWebhookInfo` are used. No messages are sent, no webhook is changed, and no URL or token is logged. `PROTECT_ACTIVE` means leave the bot untouched; `VERIFY_REPLY_MANUALLY` and configuration/identity failures mean hold; `REVIEW_FAILED_BOT` is a candidate for human review, never automatic migration. All classifications have `migration_allowed:false`. Run `node preflight.test.mjs` for six synthetic cases. No live preflight has been run. Preserve active bot configurations and do not replace the previous webhook before a known-clean rollback configuration, RM0 plan and individual cutover approval are verified.
