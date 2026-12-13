async function handle(input,env,telegram,dedup) {
  const version="0.2.1";
  const result=(status,body)=>({status,body});
  const ready=typeof env.TELEGRAM_BOT_TOKEN==="string" && env.TELEGRAM_BOT_TOKEN.length>0 &&
    typeof env.TELEGRAM_WEBHOOK_SECRET==="string" && /^[A-Za-z0-9_-]{32,256}$/.test(env.TELEGRAM_WEBHOOK_SECRET) &&
    /^[1-9][0-9]{0,15}$/.test(String(env.TELEGRAM_ALLOWED_USER_ID||""));
  if(input.path==="/health" && input.method==="GET") return result(ready?200:503,{service:"pakmono-telegram-staging",version,configured:ready,live_verified:false});
  if(input.path!=="/telegram") return result(404,{ok:false});
  if(input.method!=="POST") return result(405,{ok:false});
  if(!ready) return result(503,{ok:false,reason:"not_configured"});
  if(input.secret!==env.TELEGRAM_WEBHOOK_SECRET) return result(403,{ok:false});
  let update;
  try {update=JSON.parse(await input.readBody());}
  catch {return result(400,{ok:false,reason:"invalid_update"});}
  if (!Number.isSafeInteger(update?.update_id)||update.update_id<0) return result(400,{ok:false,reason:"invalid_update_id"});
  const m=update?.message;
  if(!m||m.chat?.type!=="private"||String(m.from?.id)!==String(env.TELEGRAM_ALLOWED_USER_ID)||String(m.chat?.id)!==String(env.TELEGRAM_ALLOWED_USER_ID)||m.from?.is_bot||typeof m.text!=="string") return result(200,{ok:true,ignored:true});
  const token=m.text.trim().split(/\s+/,1)[0].toLowerCase();
  const parts=token.split("@");
  if(parts.length>2||(parts.length===2&&parts[1]!=="pakmonobot"))return result(200,{ok:true,ignored:true});
  const cmd=parts[0];
  const menu="Pakmono staging\n/start /help /ping /status /health /version /apk";
  const replies={"/start":menu,"/help":menu,"/ping":"Pong — Pakmono staging responds.","/status":"Pakmono Telegram staging. Android VM and APK delivery are not verified by this endpoint.","/health":"Webhook handler reached; live backend health is not verified.","/version":"Pakmono Telegram staging v"+version,"/apk":"APK delivery is not enabled in this staging service."};
  const message=Object.prototype.hasOwnProperty.call(replies,cmd)?replies[cmd]:menu;
  const key=String(update.update_id);
  const claim=dedup?.claim(key);
  if(claim==="done")return result(200,{ok:true,duplicate:true});
  if(claim==="pending"||claim==="full")return result(503,{ok:false,reason:"retry_later"});
  let delivered=false;
  try {
    const me=await telegram("getMe",{});
    if(String(me?.username||"").toLowerCase()!=="pakmonobot") return result(502,{ok:false,reason:"identity_mismatch"});
    const receipt=await telegram("sendMessage",{chat_id:m.chat.id,text:message,disable_notification:true});
    if(!Number.isSafeInteger(receipt?.message_id)||receipt.message_id<=0)return result(502,{ok:false,reason:"no_receipt"});
    delivered=true;
    return result(200,{ok:true,replied:true});
  }catch{return result(502,{ok:false,reason:"telegram_unavailable"});}
  finally{dedup?.finish(key,delivered);}
}

async function readBounded(request) {
  const max=65536;
  const declared=request.headers.get("content-length");
  if(declared!==null&&(!/^\d+$/.test(declared)||Number(declared)>max))throw Error("size");
  if(!request.body)throw Error("empty");
  const reader=request.body.getReader();let total=0;const decoder=new TextDecoder("utf-8",{fatal:true});let out="";
  try{while(true){const {done,value}=await reader.read();if(done)break;total+=value.byteLength;if(total>max){await reader.cancel();throw Error("size");}out+=decoder.decode(value,{stream:true});}return out+decoder.decode();}
  finally{reader.releaseLock();}
}

function createDedup(now=Date.now,max=1024,ttl=600000){
  const entries=new Map();
  return {
    claim(key){
      const t=now();
      for(const [k,v] of entries)if(v.state==="done"&&v.expires<=t)entries.delete(k);
      const found=entries.get(key);
      if(found)return found.state;
      if(entries.size>=max){
        // Never evict a pending delivery. Reclaim the oldest completed record.
        let reclaimed=false;
        for(const [k,v] of entries){
          if(v.state==="done"){entries.delete(k);reclaimed=true;break;}
        }
        if(!reclaimed)return "full";
      }
      entries.set(key,{state:"pending"});
      return "new";
    },
    finish(key,delivered){
      if(delivered)entries.set(key,{state:"done",expires:now()+ttl});
      else entries.delete(key);
    }
  };
}
const workerDedup=createDedup();
async function workerFetch(request,env){
  const telegram=async(method,payload)=>{
    const controller=new AbortController();
    const timer=setTimeout(()=>controller.abort(),5000);
    try{
      const response=await fetch("https://api.telegram.org/bot"+env.TELEGRAM_BOT_TOKEN+"/"+method,{method:"POST",headers:{"content-type":"application/json"},body:JSON.stringify(payload),signal:controller.signal,redirect:"error"});
      const data=await response.json();
      if(!response.ok||data.ok!==true)throw Error("telegram");
      return data.result;
    }finally{clearTimeout(timer);}
  };
  const r=await handle({method:request.method,path:new URL(request.url).pathname,secret:request.headers.get("X-Telegram-Bot-Api-Secret-Token"),readBody:()=>readBounded(request)},env,telegram,workerDedup);
  return new Response(JSON.stringify(r.body),{status:r.status,headers:{"content-type":"application/json; charset=utf-8","cache-control":"no-store"}});
}

export { handle, readBounded, createDedup };

export default { fetch: workerFetch };
