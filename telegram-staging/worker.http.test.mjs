import assert from "node:assert/strict";
import test from "node:test";
import worker, { createDedup } from "./worker.mjs";
const env={TELEGRAM_BOT_TOKEN:"synthetic",TELEGRAM_WEBHOOK_SECRET:"x".repeat(32),TELEGRAM_ALLOWED_USER_ID:"123"};
const calls=[];
let mode="ok";
globalThis.fetch=async(url,opts)=>{
  const method=url.split("/").at(-1);
  calls.push({method,payload:JSON.parse(opts.body)});
  if(mode==="fail")throw Error("synthetic");
  return Response.json({ok:true,result:method==="getMe"?{username:mode==="wrong"?"wrongbot":"pakmonobot"}:{message_id:42}});
};
const update=(id,text="/ping",user=123)=>({update_id:id,message:{chat:{id:user,type:"private"},from:{id:user,is_bot:false},text}});
const post=(data,secret=env.TELEGRAM_WEBHOOK_SECRET)=>new Request("https://staging.invalid/telegram",{method:"POST",headers:{"X-Telegram-Bot-Api-Secret-Token":secret},body:typeof data==="string"?data:JSON.stringify(data)});
async function check(req,expected,delta,config=env){
  const n=calls.length;const r=await worker.fetch(req,config);
  assert.equal(r.status,expected);assert.equal(calls.length-n,delta);assert.equal(r.headers.get("cache-control"),"no-store");return r.json();
}
test("HTTP adapter and retry controls",async()=>{
  await check(new Request("https://staging.invalid/health"),503,0,{});
  await check(new Request("https://staging.invalid/health"),200,0);
  await check(post(update(101),"wrong"),403,0);
  await check(post(update(102,"/ping",456)),200,0);
  await check(post("{broken"),400,0);
  await check(post(update(-1)),400,0);
  await check(post("a".repeat(65537)),400,0);
  assert.equal((await check(post(update(103)),200,2)).replied,true);
  assert.equal(calls.at(-1).payload.text.includes("Pong"),true);
  assert.equal((await check(post(update(103)),200,0)).duplicate,true);
  mode="wrong";await check(post(update(104)),502,1);
  mode="fail";await check(post(update(105)),502,1);
  mode="ok";await check(post(update(105)),200,2);
  await check(post(update(106,"/start")),200,2);
});
test("bounded dedup pending, retry and expiry",()=>{
  let t=0;const d=createDedup(()=>t,1,10);
  assert.equal(d.claim("a"),"new");assert.equal(d.claim("a"),"pending");
  assert.equal(d.claim("b"),"full");d.finish("a",false);
  assert.equal(d.claim("a"),"new");d.finish("a",true);
  assert.equal(d.claim("a"),"done");t=10;assert.equal(d.claim("b"),"new");
});
