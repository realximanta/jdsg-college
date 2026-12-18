import {test} from "node:test";
import assert from "node:assert/strict";
import {DatabaseSync} from "node:sqlite";
import {readFileSync} from "node:fs";
import {makeWorker} from "../src/index.js";
import {base64url,now} from "../src/shared.js";
import {expireSessions} from "../src/accounts.js";
import {normalizePosts} from "../src/notices.js";

const migration=readFileSync(new URL("../migrations/0001_companion.sql",import.meta.url),"utf8");
const signing={name:"RSASSA-PKCS1-v1_5",modulusLength:2048,publicExponent:new Uint8Array([1,0,1]),hash:"SHA-256"};
const pair=await crypto.subtle.generateKey(signing,true,["sign","verify"]);
const jwk={...await crypto.subtle.exportKey("jwk",pair.publicKey),kid:"test-key",alg:"RS256",use:"sig"};
const official="https://jdsgcollege.edu.in";
const iso="2026-09-03T07:00:00";
const post=(id=101,title="Exam application &amp; deadlines",link=official+"/notice/")=>({id,title:{rendered:title},link,date_gmt:iso});
const encode=val=>base64url(new TextEncoder().encode(JSON.stringify(val)));
async function jwt(nonce,claims={},header={},key=pair.privateKey){
  const h=encode({alg:"RS256",kid:"test-key",...header}),p=encode({iss:"https://accounts.google.com",sub:"synthetic-1",aud:"sample-client",email:"first@example.invalid",email_verified:true,name:"Test Member",nonce,iat:now()-5,exp:now()+300,...claims});
  const s=await crypto.subtle.sign({name:signing.name},key,new TextEncoder().encode(h+"."+p));
  return h+"."+p+"."+base64url(new Uint8Array(s));
}
function setup(t){
  const sqlite=new DatabaseSync(":memory:");sqlite.exec("PRAGMA foreign_keys=ON;"+migration);
  t.after(()=>sqlite.close());
  function statement(sql,args=[]){return {
    bind:(...params)=>statement(sql,params),
    first:async()=>sqlite.prepare(sql).get(...args)||null,
    all:async()=>({results:sqlite.prepare(sql).all(...args)}),
    run:async()=>sqlite.prepare(sql).run(...args),
  };}
  const db={prepare:sql=>statement(sql),async batch(items){sqlite.exec("BEGIN");try{const out=[];for(const i of items)out.push(await i.all());sqlite.exec("COMMIT");return out;}catch(e){sqlite.exec("ROLLBACK");throw e;}}};
  const kv=new Map(),bucket=new Map(),requests=[];
  const env={DB:db,GOOGLE_CLIENT_ID:"sample-client",AUTH_LIMITER:{limit:async()=>({success:true})},NOTICES:{get:async k=>kv.has(k)?JSON.parse(kv.get(k)):null,put:async(k,v)=>kv.set(k,v)},AVATARS:{get:async k=>bucket.has(k)?{body:bucket.get(k)}:null,put:async(k,v)=>bucket.set(k,v),delete:async k=>bucket.delete(k)}};
  const state={posts:[post()],cats:[{id:42,slug:"notifications"}],offline:false};
  const worker=makeWorker(async (raw,options)=>{
    const url=new URL(raw);requests.push(url);
    assert.equal(options.redirect,"error");
    if(state.offline)throw Error("test fixture offline");
    if(url.hostname==="www.googleapis.com" && url.pathname==="/oauth2/v3/certs")return Response.json({keys:[jwk]},{headers:{"cache-control":"max-age=600"}});
    if(url.origin===official&&url.pathname==="/wp-json/wp/v2/categories"&&url.searchParams.get("slug")==="notifications")return Response.json(state.cats);
    if(url.origin===official&&url.pathname==="/wp-json/wp/v2/posts"&&url.searchParams.get("categories")==="42")return Response.json(state.posts);
    throw Error("unexpected network request");
  });
  const background=[];
  const ctx={waitUntil:p=>background.push(p)};
  const req=(method,path,{value,token,body,type,headers={}}={})=>{
    if(value!==undefined){body=JSON.stringify(value);type="application/json";}
    return worker.fetch(new Request("https://campus.invalid"+path,{method,headers:{"CF-Connecting-IP":"192.0.2.1",...(type?{"Content-Type":type}:{}),...(token?{Authorization:"Bearer "+token}:{}),...headers},body}),env,ctx);
  };
  const challenge=async()=>{const r=await req("POST","/v1/auth/challenge");assert.equal(r.status,200);return(await r.json()).nonce;};
  const exchange=(idToken,nonce)=>req("POST","/v1/auth/google",{value:{idToken,nonce}});
  const login=async (sub="synthetic-1")=>{const nonce=await challenge();const r=await exchange(await jwt(nonce,{sub}),nonce);assert.equal(r.status,200);return r.json();};
  return {db:sqlite,env,kv,bucket,requests,state,background,worker,ctx,req,challenge,exchange,login};
}
test("official category only; HTML title becomes text and untrusted/malformed rows are not linked",async t=>{
  const x=setup(t);x.state.posts=[post(),post(102,"Admissions for 2026"),post(103,"General assembly"),post(104,"No","https://other.invalid/private"),post(105,"No","https://name@jdsgcollege.edu.in/"),{...post(107),date_gmt:"n/a"}];
  const r=await x.req("GET","/v1/notices"),body=await r.json();assert.equal(r.status,200);
  assert.deepEqual(body.notices.map(p=>p.category),["Exams","Admissions","General"]);
  assert.deepEqual(body.notices[0],{id:"101",title:"Exam application & deadlines",url:official+"/notice/",date:iso+".000Z",category:"Exams",summary:""});
  assert.equal(body.stale,false);assert.ok(Date.parse(body.updatedAt));assert.equal(x.requests.length,2);
  await x.req("GET","/v1/notices");assert.equal(x.requests.length,2);
});
test("cold outages are unavailable, not a fake empty list; successful empty category is valid",async t=>{
  const x=setup(t);x.state.offline=true;
  assert.equal((await x.req("GET","/v1/notices")).status,503);
  x.state.offline=false;x.state.cats=[];assert.equal((await x.req("GET","/v1/notices")).status,503);
  x.state.cats=[{id:42,slug:"notifications"}];x.state.posts=[];
  const body=await(await x.req("GET","/v1/notices")).json();assert.deepEqual(body.notices,[]);assert.equal(body.stale,false);
});
test("stale snapshot survives invalid or unavailable upstream responses",async t=>{
  const x=setup(t);await x.req("GET","/v1/notices");
  const [key]=x.kv.keys();const cached=JSON.parse(x.kv.get(key));cached.updatedAt="2020-01-01T00:00:00Z";x.kv.set(key,JSON.stringify(cached));
  x.state.posts=[{id:3}];const body=await(await x.req("GET","/v1/notices")).json();
  assert.equal(body.stale,true);assert.equal(body.notices.length,1);
  await Promise.all(x.background);assert.deepEqual(JSON.parse(x.kv.get(key)),cached);
  assert.throws(()=>normalizePosts([{id:"n/a"}]));
});
test("Google exchange requires a real signed token and single-use challenge; provider subject is account identity",async t=>{
  const x=setup(t);const nonce=await x.challenge(),token=await jwt(nonce);
  const first=await x.exchange(token,nonce);assert.equal(first.status,200);
  assert.equal((await x.exchange(token,nonce)).status,401);
  const {token:bearer,profile,expiresAt}=await first.json();assert.match(bearer,/^[A-Za-z0-9_-]{43}$/);assert.ok(Date.parse(expiresAt)>Date.now());
  assert.deepEqual(Object.keys(profile).sort(),["course","department","displayName","email","hasAvatar","requestedRole","verificationStatus"].sort());assert.equal(profile.verificationStatus,"unverified");
  const saved=x.db.prepare("SELECT * FROM sessions").get();assert.notEqual(saved.digest,bearer);
  assert.equal(x.db.prepare("SELECT COUNT(*) AS n FROM challenges").get().n,0);
  const nonce2=await x.challenge();const next=await x.exchange(await jwt(nonce2,{email:"updated@example.invalid"}),nonce2);
  assert.equal((await next.json()).profile.email,"updated@example.invalid");assert.equal(x.db.prepare("SELECT COUNT(*) AS n FROM accounts").get().n,1);
});
test("reject invalid Google claims, signature, unsupported algorithm, expired challenge and absent bindings",async t=>{
  const x=setup(t); const n=await x.challenge();
  for(const c of [{iss:"https://wrong.invalid"},{aud:"wrong"},{exp:now()-1},{iat:now()+200},{sub:""},{email_verified:false},{nonce:"other"}]){
    assert.equal((await x.exchange(await jwt(n,c),n)).status,401);
  }
  assert.equal((await x.exchange(await jwt(n,{}, {alg:"none"}),n)).status,401);
  assert.equal((await x.exchange(await jwt(n,{}, {kid:"unknown"}),n)).status,401);
  const forged=(await jwt(n)).split(".");forged[1]=encode({exp:now()+111});assert.equal((await x.exchange(forged.join("."),n)).status,401);
  x.db.exec("UPDATE challenges SET expires=0");assert.equal((await x.exchange(await jwt(n),n)).status,401);
  x.env.GOOGLE_CLIENT_ID="";assert.equal((await x.req("POST","/v1/auth/challenge")).status,503);
});
test("rate limit precedes challenge creation, and invalid media or fields are rejected",async t=>{
  const x=setup(t);x.env.AUTH_LIMITER.limit=async()=>({success:false});
  assert.equal((await x.req("POST","/v1/auth/challenge")).status,429);assert.equal(x.db.prepare("SELECT COUNT(*) AS n FROM challenges").get().n,0);
  assert.equal((await x.req("GET","/v1/profile")).status,401);
  assert.equal((await x.req("GET","/v1/auth/challenge")).status,405);
  assert.equal((await x.req("POST","/v1/notices")).status,405);
  assert.equal((await x.req("GET","/missing")).status,404);
});
test("role edits require review; identity changes invalidate approval; identities are isolated; no student contact identifiers accepted",async t=>{
  const x=setup(t);const {token}=await x.login();const other=(await x.login("other-synthetic")).token;
  const put=value=>x.req("PUT","/v1/profile",{token,value});
  for(const value of [{verificationStatus:"verified"},{email:"other@example.invalid"},{phone:"123"},{roll:"12"},{emergency:"123"},{requestedRole:"admin"},{displayName:""}])assert.equal((await put(value)).status,400);
  const changed=await put({displayName:"Member",requestedRole:"teacher",department:"Science"});
  assert.equal((await changed.json()).profile.verificationStatus,"pending");
  let rev=x.db.prepare("SELECT review_revision AS rev FROM accounts WHERE google_sub=?").get("synthetic-1").rev;assert.equal(rev,1);
  x.db.prepare("UPDATE accounts SET verification='verified' WHERE google_sub=? AND review_revision=?").run("synthetic-1",rev);
  assert.equal((await(await put({displayName:"Member"})).json()).profile.verificationStatus,"verified");
  assert.equal((await(await put({department:"Arts"})).json()).profile.verificationStatus,"pending");
  assert.equal(x.db.prepare("SELECT review_revision AS rev FROM accounts WHERE google_sub=?").get("synthetic-1").rev,2);
  assert.equal((await(await x.req("GET","/v1/profile",{token:other})).json()).profile.requestedRole,"student");
  assert.equal((await x.req("DELETE","/v1/auth/session",{token})).status,204);
  assert.equal((await x.req("GET","/v1/profile",{token})).status,401);
  assert.equal((await x.req("GET","/v1/profile",{token:other})).status,200);
});
test("private avatars, replace/remove limits, erasure revokes all sessions, durable cleanup retries",async t=>{
  const x=setup(t);const {token}=await x.login();const second=(await x.login()).token;const other=(await x.login("another")).token;
  const path="/v1/profile/avatar";const raw=Uint8Array.from(Buffer.from("UklGRiIAAABXRUJQVlA4IBYAAAAwAQCdASoBAAEADsD+JaQAA3AAAAAA","base64"));
  const put=body=>x.req("PUT",path,{token,type:"image/webp",body});
  assert.equal((await x.req("PUT",path,{token,type:"image/png",body:raw})).status,415);
  assert.equal((await put(new Uint8Array(15))).status,400);
  assert.equal((await put(new Uint8Array(500*1024+1))).status,413);
  const img=raw.slice(0,42);assert.equal((await put(img)).status,204);assert.equal(x.bucket.size,1);
  assert.equal((await put(img)).status,204);assert.equal(x.bucket.size,1);
  assert.equal((await x.req("GET",path,{token:other})).status,404);
  const avatar=await x.req("GET",path,{token});assert.equal(avatar.status,200);assert.deepEqual(new Uint8Array(await avatar.arrayBuffer()),img);
  assert.equal((await x.req("DELETE",path,{token})).status,204);assert.equal(x.bucket.size,0);
  await put(img);const del=x.env.AVATARS.delete;x.env.AVATARS.delete=async()=>{throw Error("R2 temporarily unavailable");};
  assert.equal((await x.req("DELETE","/v1/profile",{token})).status,204);
  for(const s of [token,second])assert.equal((await x.req("GET","/v1/profile",{token:s})).status,401);
  assert.equal(x.db.prepare("SELECT COUNT(*) AS n FROM retired_avatars").get().n,1);
  x.env.AVATARS.delete=del;await expireSessions(x.env);assert.equal(x.bucket.size,0);
  assert.equal(x.db.prepare("SELECT COUNT(*) AS n FROM retired_avatars").get().n,0);
  assert.equal((await x.req("GET","/v1/profile",{token:other})).status,200);
});
test("cron removes expired challenges and sessions; live and private replies never expose tokens or cache profile",async t=>{
  const x=setup(t);const {token}=await x.login();await x.challenge();x.db.exec("UPDATE sessions SET expires=0; UPDATE challenges SET expires=0");
  assert.equal((await x.req("GET","/v1/profile",{token})).status,401);
  await x.worker.scheduled({},x.env,x.ctx);await Promise.all(x.background);
  assert.equal(x.db.prepare("SELECT COUNT(*) AS n FROM sessions").get().n,0);
  assert.equal(x.db.prepare("SELECT COUNT(*) AS n FROM challenges").get().n,0);
  const r=await x.req("HEAD","/live");assert.equal(r.status,200);assert.equal(await r.text(),"");
  const err=await x.req("GET","/v1/profile",{token});assert.equal(err.headers.get("Cache-Control"),"no-store");
  assert.deepEqual(await err.json(),{error:"unauthorized"});
});
