import worker from "./worker.mjs";
import { CATALOG } from "./core.mjs";
export default {async fetch(request,env){
 const alias=env.BOT_ALIAS;
 if(!Object.hasOwn(CATALOG,alias))return Response.json({ok:false},{status:503});
 const path=new URL(request.url).pathname;
 if(path!=="/health"&&path!=="/telegram/"+alias)return Response.json({ok:false},{status:404});
 const prefix=CATALOG[alias].prefix;
 // The isolated Worker receives only its own secret configuration.
 const scoped={ [prefix+"_ENABLED"]:env.BOT_ENABLED,[prefix+"_TOKEN"]:env.BOT_TOKEN,[prefix+"_SECRET"]:env.BOT_SECRET,[prefix+"_OWNER_ID"]:env.BOT_OWNER_ID,[prefix+"_BACKEND"]:env.BOT_BACKEND };
 return worker.fetch(request,scoped);
}};
