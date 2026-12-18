import {asJson,Problem,fail} from "./shared.js";
import {accounts,expireSessions} from "./accounts.js";
import {notices,refresh} from "./notices.js";
const network=(url,options)=>fetch(url,options);
export function makeWorker(fetcher=network){
  return {
    async fetch(request,env,ctx) {
      try {
        const {pathname,protocol}=new URL(request.url),method=request.method;
        if(protocol!=="https:" && !["127.0.0.1","localhost","[::1]"].includes(new URL(request.url).hostname))fail(400,"https_required");
        if(pathname==="/live"&&["GET","HEAD"].includes(method))return method==="HEAD"?new Response(null,{status:200}):asJson({status:"ok",api:"v1"});
        if(pathname==="/v1/notices"){
          if(method!=="GET")fail(405,"method_not_allowed");
          return await notices(env,ctx,fetcher);
        }
        return await accounts(pathname,method,request,env,fetcher);
      }catch(err){return err instanceof Problem?asJson({error:err.message},err.status):asJson({error:"service_unavailable"},503);}
    },
    async scheduled(_event,env,ctx){ctx.waitUntil(Promise.all([refresh(env,fetcher),expireSessions(env)]));}
  };
}
export default makeWorker();
