import assert from 'node:assert/strict';
import { classify } from './preflight-core.mjs';
const fixtures=[
  [
    "active",
    "pakmono",
    {
      "token": "mock",
      "observedReply": "yes"
    },
    {
      "username": "pakmonobot"
    },
    {
      "url": "https://example.invalid",
      "pending_update_count": 0
    },
    "PROTECT_ACTIVE"
  ],
  [
    "unknown",
    "news",
    {
      "token": "mock"
    },
    {
      "username": "news_ifxhelperbot"
    },
    {
      "url": "",
      "pending_update_count": 0
    },
    "VERIFY_REPLY_MANUALLY"
  ],
  [
    "failed",
    "mart",
    {
      "token": "mock",
      "observedReply": "no"
    },
    {
      "username": "mart_aigenticbot"
    },
    {
      "url": "https://example.invalid",
      "pending_update_count": 5,
      "last_error_date": 1
    },
    "REVIEW_FAILED_BOT"
  ],
  [
    "identity",
    "msa",
    {
      "token": "mock",
      "observedReply": "no"
    },
    {
      "username": "wrongbot"
    },
    {},
    "IDENTITY_MISMATCH"
  ],
  [
    "missing",
    "lola",
    {},
    null,
    null,
    "CONFIG_REQUIRED"
  ]
];
for(const [name,alias,c,m,i,expected] of fixtures){const calls=[];const r=await classify(alias,c,async(t,method)=>{calls.push(method);return method==='getMe'?m:i;});assert.equal(r.state,expected,name);assert.equal(r.migration_allowed,false);assert.ok(calls.every(x=>['getMe','getWebhookInfo'].includes(x)));}
const e=await classify('pakmono',{token:'mock',observedReply:'no'},async()=>{throw Error('offline')});assert.equal(e.state,'DIAGNOSTIC_UNAVAILABLE');assert.equal(e.migration_allowed,false);console.log('6 preflight cases passed');
