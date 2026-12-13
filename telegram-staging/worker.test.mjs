import { handle } from './worker.mjs';
async function runTests(handle){
 const env={TELEGRAM_BOT_TOKEN:"synthetic",TELEGRAM_WEBHOOK_SECRET:"x".repeat(32),TELEGRAM_ALLOWED_USER_ID:"123"};
 const req=(message="/ping",id=123,extra={})=>({method:"POST",path:"/telegram",secret:env.TELEGRAM_WEBHOOK_SECRET,readBody:async()=>JSON.stringify({update_id:1,message:{chat:{id,type:"private"},from:{id,is_bot:false},text:message}}),...extra});
 const cases=[];
 const test=async(name,input,e=env,mode="ok",status=200,expectedCalls=0,contains="")=>{
   const calls=[];
   const r=await handle(input,e,async(method,payload)=>{calls.push({method,payload});if(mode==="fail")throw Error("synthetic");return method==="getMe"?{username:mode==="wrong"?"wrongbot":"pakmonobot"}:mode==="noreceipt"?{}:{message_id:42};});
   if(r.status!==status||calls.length!==expectedCalls||(contains&&!calls.some(c=>c.payload.text?.includes(contains))))throw Error(name);
   cases.push(name);
 };
 await test("health missing config",{method:"GET",path:"/health"},{}, "ok",503);
 await test("health configured",{method:"GET",path:"/health"},env,"ok",200);
 await test("missing secret config",req(),{},"ok",503);
 await test("bad webhook secret",req("/ping",123,{secret:"wrong"}),env,"ok",403);
 await test("wrong method",req("/ping",123,{method:"GET"}),env,"ok",405);
 await test("unknown path",req("/ping",123,{path:"/other"}),env,"ok",404);
 await test("invalid JSON",req("/ping",123,{readBody:async()=>"{bad"}),env,"ok",400);
 await test("unauthorized sender",req("/ping",456),env,"ok",200);
 await test("wrong bot mention",req("/ping@otherbot"),env,"ok",200);
 await test("ping response",req(),env,"ok",200,2,"Pong");
 await test("start response",req("/start"),env,"ok",200,2,"/help");
 await test("unknown command",req("/unknown"),env,"ok",200,2,"/help");
 await test("wrong token identity",req(),env,"wrong",502,1);
 await test("Telegram failure",req(),env,"fail",502,1);
 await test("missing message receipt",req(),env,"noreceipt",502,2);
 await test("APK disabled",req("/apk"),env,"ok",200,2,"not enabled");
 return cases;
}
const cases = await runTests(handle);
console.log(`${cases.length} passed`, cases);
