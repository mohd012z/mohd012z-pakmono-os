const BOTS=Object.freeze({
  "pakmono": "pakmonobot",
  "news": "news_ifxhelperbot",
  "mart": "mart_aigenticbot",
  "msa": "tech_msa_aibot",
  "lola": "loladbbot"
});
async function classify(alias,config,api){
  const username=BOTS[alias];if(!username)return {alias,state:"UNKNOWN_ALIAS",migration_allowed:false};
  const result=(state,details={})=>({alias,state,...details,migration_allowed:false});
  if(!config?.token)return result("CONFIG_REQUIRED");
  try {
    const me=await api(config.token,"getMe");
    if(String(me?.username||"").toLowerCase()!==username)return result("IDENTITY_MISMATCH");
    const info=await api(config.token,"getWebhookInfo");
    const registered=typeof info?.url==="string"&&info.url.length>0;
    const pending=Number.isSafeInteger(info?.pending_update_count)?info.pending_update_count:null;
    const lastErrorAt=Number.isSafeInteger(info?.last_error_date)&&info.last_error_date>0&&info.last_error_date<8640000000000?new Date(info.last_error_date*1000).toISOString():null;
    const details={identity_verified:true,webhook_registered:registered,pending_updates:pending,last_error_at:lastErrorAt};
    if(config.observedReply==="yes")return result("PROTECT_ACTIVE",details);
    if(config.observedReply!=="no")return result("VERIFY_REPLY_MANUALLY",details);
    return result("REVIEW_FAILED_BOT",details);
  }catch{return result("DIAGNOSTIC_UNAVAILABLE");}
}
export { BOTS, classify };
