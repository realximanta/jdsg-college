import {random,digest,now,jsonInput,bytes,asJson,fail} from "./shared.js";
import {verifyGoogle} from "./google.js";
const q=(env,sql,...args)=>env.DB.prepare(sql).bind(...args);
const noContent=()=>new Response(null,{status:204,headers:{"Cache-Control":"no-store"}});
const fields={displayName:["display_name",100],requestedRole:["requested_role",7],course:["course",100],department:["department",100]};
function view(row){
  return {email:row.email,displayName:row.display_name,requestedRole:row.requested_role,verificationStatus:row.verification,course:row.course,department:row.department,hasAvatar:Boolean(row.avatar_key)};
}
async function identityLimits(req,env) {
  if(!env.GOOGLE_CLIENT_ID || !env.DB || !env.AUTH_LIMITER)fail(503,"identity_unconfigured");
  const key=req.headers.get("CF-Connecting-IP");
  if(!key)fail(503,"identity_unconfigured");
  if(!(await env.AUTH_LIMITER.limit({key})).success)fail(429,"try_later");
}
export async function accounts(path,method,req,env,fetcher) {
  if(path==="/v1/auth/challenge"){
    if(method!=="POST")fail(405,"method_not_allowed");await identityLimits(req,env);
    const nonce=random();
    await q(env,"INSERT INTO challenges(digest, expires) VALUES (?,?)",await digest(nonce),now()+300).run();
    return asJson({nonce});
  }
  if(path==="/v1/auth/google"){
    if(method!=="POST")fail(405,"method_not_allowed");await identityLimits(req,env);
    const {idToken,nonce}=await jsonInput(req);
    const claims=await verifyGoogle(idToken,nonce,env.GOOGLE_CLIENT_ID,fetcher);
    // Returning the row ensures exactly one request may exchange the challenge.
    if(!await q(env,"DELETE FROM challenges WHERE digest=? AND expires>? RETURNING digest",await digest(nonce),now()).first())fail(401,"invalid_identity");
    const token=random(),expires=now()+7*86400;
    const batch=await env.DB.batch([
      q(env,"INSERT INTO accounts(id,google_sub,email,display_name) VALUES (?,?,?,?) ON CONFLICT(google_sub) DO UPDATE SET email=excluded.email",crypto.randomUUID(),claims.sub,claims.email,claims.name),
      q(env,"INSERT INTO sessions(digest,account_id,expires) SELECT ?,id,? FROM accounts WHERE google_sub=?",await digest(token),expires,claims.sub),
      q(env,"SELECT * FROM accounts WHERE google_sub=?",claims.sub),
    ]);
    return asJson({token,expiresAt:new Date(expires*1000).toISOString(),profile:view(batch[2].results[0])});
  }
  if(!["/v1/auth/session","/v1/profile","/v1/profile/avatar"].includes(path))fail(404,"not_found");
  const raw=/^Bearer ([A-Za-z0-9_-]{43})$/.exec(req.headers.get("Authorization")||"")?.[1];
  if(!raw)fail(401,"unauthorized");
  if(!env.DB)fail(503,"identity_unconfigured");
  const hashed=await digest(raw);
  const owner=await q(env,"SELECT a.* FROM sessions s JOIN accounts a ON a.id=s.account_id WHERE s.digest=? AND s.expires>?",hashed,now()).first();
  if(!owner)fail(401,"unauthorized");
  if(path==="/v1/auth/session"){
    if(method!=="DELETE")fail(405,"method_not_allowed");
    await q(env,"DELETE FROM sessions WHERE digest=?",hashed).run();return noContent();
  }
  if(path==="/v1/profile"&&method==="GET")return asJson({profile:view(owner)});
  if(path==="/v1/profile"&&method==="PUT"){
    const input=await jsonInput(req,6000);
    const set=[],values=[],identityKeys=[],identityValues=[];
    for(const [key,val] of Object.entries(input)){
      if(!Object.hasOwn(fields,key)||typeof val!=="string")fail(400,"invalid_field");
      const [col,n]=fields[key],s=val.trim();
      if(s.length>n || /[\x00-\x1f\x7f]/.test(s) || (key==="displayName"&&!s) || (key==="requestedRole"&&!["student","teacher"].includes(s)))fail(400,"invalid_field");
      set.push(col+"=?");values.push(s);
      identityKeys.push(col+"<>?");identityValues.push(s);
    }
    if(!set.length)fail(400,"empty_profile");
    if(identityKeys.length){
      // Client can request review, never approve. Changed identity invalidates prior approval.
      set.push("verification=CASE WHEN verification='unverified' OR ("+identityKeys.join(" OR ")+") THEN 'pending' ELSE verification END");
      set.push("review_revision=review_revision+CASE WHEN verification='unverified' OR ("+identityKeys.join(" OR ")+") THEN 1 ELSE 0 END");
      values.push(...identityValues,...identityValues);
    }
    const row=await q(env,"UPDATE accounts SET "+set.join(",")+" WHERE id=? RETURNING *",...values,owner.id).first();
    if(!row)fail(401,"unauthorized");return asJson({profile:view(row)});
  }
  if(path==="/v1/profile"&&method==="DELETE"){
    const old=await q(env,"DELETE FROM accounts WHERE id=? RETURNING avatar_key",owner.id).first();
    if(old?.avatar_key)await retire(env,old.avatar_key);return noContent();
  }
  if(path!=="/v1/profile/avatar"||!["GET","PUT","DELETE"].includes(method))fail(405,"method_not_allowed");
  if(!env.AVATARS)fail(503,"avatars_unavailable");
  if(method==="GET"){
    if(!owner.avatar_key)fail(404,"no_avatar");
    const file=await env.AVATARS.get(owner.avatar_key);if(!file)fail(404,"no_avatar");
    return new Response(file.body,{headers:{"Content-Type":"image/webp","X-Content-Type-Options":"nosniff","Cache-Control":"private, no-store","Content-Security-Policy":"default-src 'none'"}});
  }
  if(method==="DELETE"){
    if(owner.avatar_key){
      const removed=await q(env,"UPDATE accounts SET avatar_key=NULL WHERE id=? AND avatar_key=? RETURNING id",owner.id,owner.avatar_key).first();
      if(!removed)fail(409,"profile_changed"); await retire(env,owner.avatar_key);
    }
    return noContent();
  }
  if(req.headers.get("Content-Type")?.split(";")[0]!=="image/webp")fail(415,"webp_required");
  const b=await bytes(req.body,500*1024);
  const decode=(off,len)=>new TextDecoder("ascii").decode(b.subarray(off,off+len));
  if(b.length<22||decode(0,4)!=="RIFF"||decode(8,4)!=="WEBP"||!["VP8 ","VP8L","VP8X"].includes(decode(12,4))||
     new DataView(b.buffer,b.byteOffset,b.byteLength).getUint32(4,true)!==b.length-8)fail(400,"invalid_webp");
  const key="private/"+owner.id+"/"+crypto.randomUUID()+".webp";
  await env.AVATARS.put(key,b,{httpMetadata:{contentType:"image/webp"}});
  // Compare-and-swap; a concurrent remove/replace or account deletion cannot leave an accessible stale upload.
  let row;try{row=await q(env,"UPDATE accounts SET avatar_key=? WHERE id=? AND avatar_key IS ? RETURNING id",key,owner.id,owner.avatar_key).first();}
  catch(err){await env.AVATARS.delete(key);throw err;}
  if(!row){await env.AVATARS.delete(key);fail(409,"profile_changed");}
  if(owner.avatar_key)await retire(env,owner.avatar_key);
  return noContent();
}
// D1 outbox preserves deletion intent across a transient R2 outage. Object keys are never reused.
async function retire(env,key) {
  if(!env.AVATARS)return;
  try {await env.AVATARS.delete(key);await q(env,"DELETE FROM retired_avatars WHERE object_key=?",key).run();}catch{/* retried by cron */}
}
export async function expireSessions(env){
  if(!env.DB)return;
  const t=now();await env.DB.batch([q(env,"DELETE FROM challenges WHERE expires<=?",t),q(env,"DELETE FROM sessions WHERE expires<=?",t)]);
  const old=await q(env,"SELECT object_key FROM retired_avatars LIMIT 32").all();
  await Promise.all(old.results.map(obj=>retire(env,obj.object_key)));
}
