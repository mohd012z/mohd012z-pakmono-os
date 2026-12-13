import { BOTS, classify } from './preflight-core.mjs';
async function api(token,method){
 if(!['getMe','getWebhookInfo'].includes(method))throw Error('read-only');
 const r=await fetch('https://api.telegram.org/bot'+token+'/'+method,{method:'POST',redirect:'error',signal:AbortSignal.timeout(10000)});
 const j=await r.json();if(!r.ok||j.ok!==true)throw Error('Telegram API');return j.result;
}
for(const alias of Object.keys(BOTS)){
 const p=alias.toUpperCase();
 console.log(JSON.stringify(await classify(alias,{token:process.env[p+'_TOKEN'],observedReply:process.env[p+'_OBSERVED_REPLY']},api)));
}
