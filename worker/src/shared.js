export class Problem extends Error {
  constructor(status,code){super(code);this.status=status;}
}
export function fail(status,code){throw new Problem(status,code);}
export const asJson=(value,status=200)=>new Response(JSON.stringify(value),{status,headers:{"Content-Type":"application/json; charset=utf-8","Cache-Control":"no-store","X-Content-Type-Options":"nosniff"}});
export async function bytes(body,limit) {
  if (!body) return new Uint8Array();
  const reader=body.getReader(); const chunks=[]; let size=0;
  try {
    for (;;) {
      const {done,value}=await reader.read(); if(done)break;
      size+=value.length;
      if(size>limit){await reader.cancel();fail(413,"too_large");}
      chunks.push(value);
    }
  } finally {reader.releaseLock();}
  const out=new Uint8Array(size); let offset=0;
  for (const c of chunks){out.set(c,offset);offset+=c.length;}
  return out;
}
export async function jsonInput(req,max=16384) {
  if((req.headers.get("Content-Type")||"").split(";")[0].trim()!=="application/json")fail(415,"json_required");
  let parsed;
  const b=await bytes(req.body,max);
  try{parsed=JSON.parse(new TextDecoder("utf-8",{fatal:true}).decode(b));}catch{fail(400,"invalid_json");}
  if(!parsed||Array.isArray(parsed)||typeof parsed!=="object")fail(400,"invalid_json");
  return parsed;
}
export function base64url(bytes){return btoa(String.fromCharCode(...bytes)).replaceAll("+","-").replaceAll("/","_").replace(/=+$/,"");}
export function random(){return base64url(crypto.getRandomValues(new Uint8Array(32)));}
export function unb64(s) {
  if(!s||!/^[A-Za-z0-9_-]+$/.test(s))throw Error("format");
  return Uint8Array.from(atob(s.replaceAll("-","+").replaceAll("_","/")),c=>c.charCodeAt(0));
}
export async function digest(s){return base64url(new Uint8Array(await crypto.subtle.digest("SHA-256",new TextEncoder().encode(s))));}
export const now=()=>Math.floor(Date.now()/1000);
