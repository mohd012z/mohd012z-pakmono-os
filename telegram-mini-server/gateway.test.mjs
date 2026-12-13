import { ALIASES, routeGateway } from './gateway-core.mjs';
async function suite(routeGateway){
 const env={GATEWAY_ENABLED:"true"};
 const cases=[];
 for(const [alias,binding] of Object.entries(ALIASES)){env[alias.toUpperCase()+"_ROUTE_ENABLED"]="true";env[binding]={name:alias};}
 const test=async(name,input,settings,status,expected,fail=false)=>{
  const calls=[];
  const r=await routeGateway(input,settings,async(service,alias)=>{calls.push({service:service.name,alias});if(fail)throw Error("synthetic");return {status:200,body:{ok:true}};});
  if(r.status!==status||calls.length!==(expected?1:0)||(expected&&(calls[0].service!==expected||calls[0].alias!==expected)))throw Error(name);
  cases.push(name);
 };
 await test("health",{method:"GET",path:"/health"},env,200);
 for(const alias of Object.keys(ALIASES))await test("route "+alias,{method:"POST",path:"/telegram/"+alias},env,200,alias);
 await test("unknown route",{method:"POST",path:"/telegram/other"},env,404);
 await test("wrong method",{method:"GET",path:"/telegram/pakmono"},env,405);
 await test("global kill switch",{method:"POST",path:"/telegram/pakmono"},{...env,GATEWAY_ENABLED:"false"},503);
 await test("bot kill switch",{method:"POST",path:"/telegram/news"},{...env,NEWS_ROUTE_ENABLED:"false"},503);
 await test("missing service",{method:"POST",path:"/telegram/pakmono"},{...env,PAKMONO_SERVICE:undefined},503);
 await test("backend unavailable",{method:"POST",path:"/telegram/pakmono"},env,502,"pakmono",true);
 await test("other bot after isolated failure",{method:"POST",path:"/telegram/news"},env,200,"news");
 return cases;
}
const cases=await suite(routeGateway);console.log(`${cases.length} passed`,cases);
