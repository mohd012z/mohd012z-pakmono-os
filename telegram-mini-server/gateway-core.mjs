const ALIASES=Object.freeze({
  "pakmono": "PAKMONO_SERVICE",
  "news": "NEWS_SERVICE",
  "mart": "MART_SERVICE",
  "msa": "MSA_SERVICE",
  "lola": "LOLA_SERVICE"
});
async function routeGateway(input,env,forward){
  const local=(status,body)=>({status,body});
  if(input.method==="GET"&&input.path==="/health")return local(200,{service:"msa-telegram-mini-server",version:"0.2.0",live_verified:false});
  const m=/^\/telegram\/([a-z]+)$/.exec(input.path);
  if(!m||!Object.hasOwn(ALIASES,m[1]))return local(404,{ok:false});
  if(input.method!=="POST")return local(405,{ok:false});
  const alias=m[1];
  if(env.GATEWAY_ENABLED!=="true"||env[alias.toUpperCase()+"_ROUTE_ENABLED"]!=="true")return local(503,{ok:false,reason:"disabled"});
  const service=env[ALIASES[alias]];
  if(!service)return local(503,{ok:false,reason:"service_unavailable"});
  try{return await forward(service,alias,input);}catch{return local(502,{ok:false,reason:"service_unavailable"});}
}
export { ALIASES, routeGateway };
