# MSA Telegram Mini Server v0.1.0

Isolated, disabled-by-default staging gateway for five owned Telegram bots. Does not replace their current workflows, send unsolicited messages, or expose tokens. All command handling is limited to the configured private-chat owner.

| Alias | Bot | Optional health service binding |
|---|---|---|
| pakmono | pakmonobot | PAKMONO_BACKEND |
| news | news_ifxhelperbot | NEWS_BACKEND |
| mart | mart_aigenticbot | MART_BACKEND |
| msa | tech_msa_aibot | MSA_BACKEND |
| lola | loladbbot | LOLA_BACKEND |

Each bot has a separate POST /telegram/<alias> endpoint and distinct <PREFIX>_TOKEN, <PREFIX>_SECRET, <PREFIX>_OWNER_ID secrets. Set <PREFIX>_ENABLED to true only after identity and ownership verification. Secrets must be provisioned via Cloudflare's private configuration, not committed. Shared credentials are rejected. GET /health confirms the gateway process only.

Commands: /start /help /ping /status /health /version. The optional backend service binding makes a fixed, read-only GET /health request; no user message is forwarded and no arbitrary backend URL is accepted. APK delivery, news, AI, trading and GGUF functions remain in their respective systems and are not yet integrated.

## Verification

Run node core.test.mjs under Node 20+. The 16 router cases were executed in a JavaScript sandbox with mock Telegram calls. The Worker HTTP adapter and real Cloudflare/Telegram connections are not yet verified. No persistent deduplication or queue is provided in this release; retry duplicates remain possible.

## Activation gate

Verify Workers Free plan first; no paid services are authorized. Deploy only to an isolated staging Worker with all bot flags false. Enable a staging endpoint only after explicit authorization. Configure and test one bot at a time using a separate test bot where possible. Confirm actual getMe and getWebhookInfo using authorized credentials. Telegram allows one webhook per bot; preserve existing webhook configuration, do not discard updates, and obtain explicit cutover approval before replacing it. Test /ping and /start from authorized private chat and verify receipt. Roll back to the previous configuration if delivery fails. No production cutover, deployment, or credential changes are performed by this repository.
