import test from 'node:test';
import assert from 'node:assert/strict';
import gateway from './gateway.mjs';
import isolated from './isolated-worker.mjs';
import { CATALOG } from './core.mjs';
const env={GATEWAY_ENABLED:'true'};
const calls=[];
const bots={};
let failed='';
for(const [alias,{prefix,username}] of Object.entries(CATALOG)){
 const config={BOT_ALIAS:alias,BOT_ENABLED:'true',BOT_TOKEN:'mock-'+alias,BOT_SECRET:alias.repeat(32).slice(0,32),BOT_OWNER_ID:'123'};
 bots[alias]=config;
 env[prefix+'_ROUTE_ENABLED']='true';
 env[prefix+'_SERVICE']={fetch:r=>{if(failed===alias)throw Error('mock service down');return isolated.fetch(r,config);}};
}
globalThis.fetch=async(url,options)=>{
 const match=/^https:\/\/api\.telegram\.org\/botmock-([a-z]+)\/(getMe|sendMessage)$/.exec(url);
 assert.ok(match,'unexpected outbound request');
 const [,alias,method]=match;calls.push({alias,method,payload:JSON.parse(options.body)});
 return Response.json({ok:true,result:method==='getMe'?{username:CATALOG[alias].username}:{message_id:42}});
};
const update=(id=1,user=123)=>({update_id:id,message:{chat:{id:user,type:'private'},from:{id:user,is_bot:false},text:'/ping'}});
function request(alias,data=update(),secret=bots[alias]?.BOT_SECRET){return new Request('https://gateway.invalid/telegram/'+alias,{method:'POST',headers:secret?{'X-Telegram-Bot-Api-Secret-Token':secret}:{},body:typeof data==='string'?data:JSON.stringify(data)});}
for(const alias of Object.keys(CATALOG))test('full HTTP path '+alias,async()=>{
 const n=calls.length;const r=await gateway.fetch(request(alias),env);assert.equal(r.status,200);assert.deepEqual(calls.slice(n).map(c=>[c.alias,c.method]),[[alias,'getMe'],[alias,'sendMessage']]);assert.match(calls.at(-1).payload.text,/Pong/);
});
test('wrong secret and wrong owner do not send',async()=>{const n=calls.length;assert.equal((await gateway.fetch(request('news',update(),bots.pakmono.BOT_SECRET),env)).status,403);assert.equal((await gateway.fetch(request('news',update(2,456)),env)).status,200);assert.equal(calls.length,n);});
test('gateway off and bot off do not send',async()=>{const n=calls.length;assert.equal((await gateway.fetch(request('news'),{...env,GATEWAY_ENABLED:'false'})).status,503);assert.equal((await gateway.fetch(request('news'),{...env,NEWS_ROUTE_ENABLED:'false'})).status,503);assert.equal(calls.length,n);});
test('service failure does not stop another bot',async()=>{failed='pakmono';try{assert.equal((await gateway.fetch(request('pakmono'),env)).status,502);assert.equal((await gateway.fetch(request('news'),env)).status,200);}finally{failed='';}});
test('payload limit and malformed JSON',async()=>{const n=calls.length;assert.equal((await gateway.fetch(request('news','a'.repeat(65537)),env)).status,413);assert.equal((await gateway.fetch(request('news','{bad'),env)).status,400);assert.equal(calls.length,n);});
test('isolated worker cannot serve another alias',async()=>{const n=calls.length;assert.equal((await isolated.fetch(request('news'),bots.pakmono)).status,404);assert.equal(calls.length,n);});
