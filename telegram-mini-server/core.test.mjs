import { route } from './core.mjs';
async function runTests(route){
 const env={PAKMONO_ENABLED:"true",PAKMONO_TOKEN:"mock-a",PAKMONO_SECRET:"a".repeat(32),PAKMONO_OWNER_ID:"123",NEWS_ENABLED:"true",NEWS_TOKEN:"mock-b",NEWS_SECRET:"b".repeat(32),NEWS_OWNER_ID:"456"};
 const req=(alias="pakmono",secret=env.PAKMONO_SECRET,id=123,cmd="/ping")=>({method:"POST",path:"/telegram/"+alias,secret,body:async()=>JSON.stringify({update_id:1,message:{chat:{type:"private",id},from:{id,is_bot:false},text:cmd}})});
 const cases=[];
 async function check(name,input,status,expectedCalls,config=env,mode="ok",backend=async()=>false,expectedToken){
  const calls=[];
  const r=await route(input,config,async(token,method,payload)=>{calls.push({token,method,payload});if(mode==="fail")throw Error("mock");return method==="getMe"?{username:mode==="wrong"?"wrongbot":token==="mock-a"?"pakmonobot":"news_ifxhelperbot"}:{message_id:mode==="zero"?0:123};},backend);
  if(r.status!==status||calls.length!==expectedCalls||(expectedToken&&calls.some(c=>c.token!==expectedToken)))throw Error(name);
  cases.push(name);
 }
 await check("health",{method:"GET",path:"/health"},200,0);
 await check("unknown bot",req("unknown"),404,0);
 await check("disabled bot",req("mart"),503,0);
 await check("missing token",req(),503,0,{...env,PAKMONO_TOKEN:""});
 await check("cross bot secret",req("news"),403,0);
 await check("cross bot owner",req("news",env.NEWS_SECRET,123),200,0);
 await check("shared token blocked",req(),503,0,{...env,NEWS_TOKEN:env.PAKMONO_TOKEN});
 await check("shared secret blocked",req(),503,0,{...env,NEWS_SECRET:env.PAKMONO_SECRET});
 await check("pakmono ping",req(),200,2,env,"ok",undefined,"mock-a");
 await check("news ping",req("news",env.NEWS_SECRET,456),200,2,env,"ok",undefined,"mock-b");
 await check("wrong identity",req(),502,1,env,"wrong");
 await check("missing receipt",req(),502,2,env,"zero");
 await check("upstream unavailable",req(),502,1,env,"fail");
 await check("wrong bot mention",req("pakmono",env.PAKMONO_SECRET,123,"/ping@news_ifxhelperbot"),200,0);
 await check("invalid body",{...req(),body:async()=>"{bad"},400,0);
 await check("status route",req("pakmono",env.PAKMONO_SECRET,123,"/status"),200,2,env,"ok",async alias=>alias==="pakmono");
 return cases;
}
const cases=await runTests(route);console.log(`${cases.length} passed`,cases);
