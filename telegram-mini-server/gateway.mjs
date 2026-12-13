import { routeGateway } from "./gateway-core.mjs";
export default { async fetch(request,env){
 const result=await routeGateway({method:request.method,path:new URL(request.url).pathname},env,async(service,alias)=>{
  // Forward only the Telegram webhook to a fixed, explicitly bound service.
  const declared=request.headers.get("content-length");
  if(declared!==null&&(!/^\d+$/.test(declared)||Number(declared)>65536))return {status:413,body:{ok:false}};
  if(!request.body)return {status:400,body:{ok:false}};
  const reader=request.body.getReader();let size=0;const chunks=[];
  try{while(true){const {done,value}=await reader.read();if(done)break;size+=value.byteLength;if(size>65536){await reader.cancel();return {status:413,body:{ok:false}};}chunks.push(value);}}finally{reader.releaseLock();}
  const body=new Uint8Array(size);let offset=0;for(const chunk of chunks){body.set(chunk,offset);offset+=chunk.byteLength;}
  const secret=request.headers.get("X-Telegram-Bot-Api-Secret-Token");
  if(!secret)return {status:403,body:{ok:false}};
  const r=await service.fetch(new Request("https://bot.internal/telegram/"+alias,{method:"POST",headers:{"content-type":"application/json","X-Telegram-Bot-Api-Secret-Token":secret},body,signal:AbortSignal.timeout(12000)}));
  // Do not relay arbitrary headers or backend payloads.
  return {status:r.status>=200&&r.status<300?200:r.status===403?403:r.status===400?400:r.status===503?503:502,body:{ok:r.ok}};
 });
 return new Response(JSON.stringify(result.body),{status:result.status,headers:{"content-type":"application/json; charset=utf-8","cache-control":"no-store"}});
}};
