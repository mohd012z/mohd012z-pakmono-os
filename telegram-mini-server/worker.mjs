import { route, CATALOG } from "./core.mjs";
async function readBody(request){
 const limit=65536;
 const declared=request.headers.get("content-length");
 if(declared!==null&&(!/^\d+$/.test(declared)||Number(declared)>limit))throw Error("size");
 if(!request.body)throw Error("empty");
 const reader=request.body.getReader(),decoder=new TextDecoder("utf-8",{fatal:true});
 let size=0,out="";
 try{while(true){const {done,value}=await reader.read();if(done)break;size+=value.byteLength;if(size>limit){await reader.cancel();throw Error("size");}out+=decoder.decode(value,{stream:true});}return out+decoder.decode();}finally{reader.releaseLock();}
}
export default {async fetch(request,env){
 const api=async(token,method,payload)=>{
  if(!["getMe","sendMessage"].includes(method))throw Error("unsupported");
  const r=await fetch("https://api.telegram.org/bot"+token+"/"+method,{method:"POST",headers:{"content-type":"application/json"},body:JSON.stringify(payload),redirect:"error",signal:AbortSignal.timeout(5000)});
  const data=await r.json();if(!r.ok||data.ok!==true)throw Error("telegram");return data.result;
 };
 const backend=async(alias)=>{
  const binding=env[CATALOG[alias].prefix+"_BACKEND"];
  if(!binding)return false;
  // Only an explicitly configured service binding; no caller-controlled destination or forwarded message.
  const response=await binding.fetch(new Request("https://backend.internal/health",{method:"GET",signal:AbortSignal.timeout(3000)}));
  return response.ok;
 };
 const r=await route({method:request.method,path:new URL(request.url).pathname,secret:request.headers.get("X-Telegram-Bot-Api-Secret-Token"),body:()=>readBody(request)},env,api,backend);
 return new Response(JSON.stringify(r.body),{status:r.status,headers:{"content-type":"application/json; charset=utf-8","cache-control":"no-store"}});
}};
