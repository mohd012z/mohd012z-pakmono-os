const CATALOG = Object.freeze({
  "pakmono": {
    "username": "pakmonobot",
    "prefix": "PAKMONO"
  },
  "news": {
    "username": "news_ifxhelperbot",
    "prefix": "NEWS"
  },
  "mart": {
    "username": "mart_aigenticbot",
    "prefix": "MART"
  },
  "msa": {
    "username": "tech_msa_aibot",
    "prefix": "MSA"
  },
  "lola": {
    "username": "loladbbot",
    "prefix": "LOLA"
  }
});

async function route(input,env,api,backend){
 const reply=(status,body)=>({status,body});
 if(input.method==="GET"&&input.path==="/health")return reply(200,{service:"msa-telegram-mini-server",version:"0.1.0",live_verified:false});
 const match=/^\/telegram\/([a-z]+)$/.exec(input.path);
 if(!match||!Object.hasOwn(CATALOG,match[1]))return reply(404,{ok:false});
 if(input.method!=="POST")return reply(405,{ok:false});
 const alias=match[1], entry=CATALOG[alias], p=entry.prefix;
 if(env[p+"_ENABLED"]!=="true")return reply(503,{ok:false,reason:"disabled"});
 const token=env[p+"_TOKEN"], secret=env[p+"_SECRET"], owner=env[p+"_OWNER_ID"];
 if(typeof token!=="string"||!token||typeof secret!=="string"||!/^[A-Za-z0-9_-]{32,256}$/.test(secret)||typeof owner!=="string"||!/^[1-9]\d{0,15}$/.test(owner))return reply(503,{ok:false,reason:"configuration"});
 // Ensure enabled bots never share a token or webhook secret.
 for(const [a,c] of Object.entries(CATALOG)){
  if(a!==alias&&env[c.prefix+"_ENABLED"]==="true"&&(token===env[c.prefix+"_TOKEN"]||secret===env[c.prefix+"_SECRET"]))return reply(503,{ok:false,reason:"configuration_conflict"});
 }
 if(input.secret!==secret)return reply(403,{ok:false});
 let data;
 try{data=JSON.parse(await input.body());}catch{return reply(400,{ok:false});}
 if(!Number.isSafeInteger(data?.update_id)||data.update_id<0)return reply(400,{ok:false});
 const m=data.message;
 if(m?.chat?.type!=="private"||String(m.chat.id)!==owner||String(m.from?.id)!==owner||m.from?.is_bot!==false||typeof m.text!=="string")return reply(200,{ok:true,ignored:true});
 const [cmd,mention,...rest]=m.text.trim().split(/\s+/,1)[0].toLowerCase().split("@");
 if(rest.length||(mention!==undefined&&mention!==entry.username))return reply(200,{ok:true,ignored:true});
 try{
  const me=await api(token,"getMe",{});
  if(String(me?.username||"").toLowerCase()!==entry.username)return reply(502,{ok:false,reason:"identity_mismatch"});
  let message;
  switch(cmd){
   case "/ping":message="Pong — "+entry.username+" gateway.";break;
   case "/version":message="MSA Telegram Mini Server v0.1.0";break;
   case "/status":
   case "/health":{
    let state="not connected";
    try{state=await backend(alias)===true?"healthy":"not verified";}catch{state="unavailable";}
    message=entry.username+": gateway reached; backend "+state+".";break;
   }
   default:message=entry.username+" gateway\n/start /help /ping /status /health /version";
  }
  const sent=await api(token,"sendMessage",{chat_id:m.chat.id,text:message,disable_notification:true});
  if(!Number.isSafeInteger(sent?.message_id)||sent.message_id<=0)return reply(502,{ok:false,reason:"no_receipt"});
  return reply(200,{ok:true,replied:true});
 }catch{return reply(502,{ok:false,reason:"telegram_unavailable"});}
}
export { route, CATALOG };
