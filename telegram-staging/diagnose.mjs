// Read-only Telegram diagnostics. Never logs credentials, raw errors or webhook URLs.
const token=process.env.TELEGRAM_BOT_TOKEN;
const expected=process.env.TELEGRAM_EXPECTED_WEBHOOK_URL;
async function main(){
  if(!token){console.log(JSON.stringify({ok:false,reason:"token_missing"}));process.exitCode=1;return;}
  async function call(method){
    const r=await fetch("https://api.telegram.org/bot"+token+"/"+method,{method:"POST",signal:AbortSignal.timeout(10000),redirect:"error"});
    const j=await r.json();
    if(!r.ok||j.ok!==true)throw Error("bot_api_error");
    return j.result;
  }
  let me;
  try{me=await call("getMe");}catch{console.log(JSON.stringify({ok:false,reason:"identity_check_failed"}));process.exitCode=1;return;}
  if(String(me?.username||"").toLowerCase()!=="pakmonobot"){console.log(JSON.stringify({ok:false,reason:"identity_mismatch"}));process.exitCode=1;return;}
  let info;
  try{info=await call("getWebhookInfo");}catch{console.log(JSON.stringify({ok:false,identity_verified:true,reason:"webhook_check_failed"}));process.exitCode=1;return;}
  const registered=typeof info?.url==="string"&&info.url.length>0;
  const matches=expected?registered&&info.url===expected:null;
  const pending=Number.isSafeInteger(info?.pending_update_count)?info.pending_update_count:null;
  const lastError=Number.isSafeInteger(info?.last_error_date)?new Date(info.last_error_date*1000).toISOString():null;
  console.log(JSON.stringify({ok:true,identity_verified:true,webhook_registered:registered,expected_webhook_matches:matches,pending_updates:pending,last_error_at:lastError,live_reply_verified:false}));
  if(!registered||matches===false)process.exitCode=2;
}
main().catch(()=>{console.log(JSON.stringify({ok:false,reason:"diagnostic_failed"}));process.exitCode=1;});
