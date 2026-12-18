// Fixed Google discovery key endpoint; never follow token-supplied keys, algorithms or URLs.
import {bytes,unb64,now,fail} from "./shared.js";
const jwksURL="https://www.googleapis.com/oauth2/v3/certs";
const cache=new WeakMap(); // keyed by runtime fetch function (also keeps offline tests isolated)
async function keys(fetcher) {
  const prev=cache.get(fetcher); if(prev && prev.until>now())return prev.keys;
  try {
    const response=await fetcher(jwksURL,{redirect:"error",signal:AbortSignal.timeout(7000)});
    if(!response.ok)throw Error("keys");
    const obj=JSON.parse(new TextDecoder().decode(await bytes(response.body,64000)));
    if(!Array.isArray(obj.keys) || !obj.keys.length)throw Error("keys");
    const advertised=Number(response.headers.get("Cache-Control")?.match(/max-age=(\d+)/i)?.[1]||300);
    cache.set(fetcher,{keys:obj.keys,until:now()+Math.min(21600,Math.max(0,advertised))});
    return obj.keys;
  }catch{fail(503,"identity_unavailable");}
}
export async function verifyGoogle(idToken,nonce,clientId,fetcher) {
  if(!clientId)fail(503,"identity_unconfigured");
  if(typeof idToken!=="string"||idToken.length>12000||typeof nonce!=="string"||!/^[A-Za-z0-9_-]{43}$/.test(nonce))fail(401,"invalid_identity");
  let parts,head,claims,sig;
  try{
    parts=idToken.split(".");if(parts.length!==3)throw Error("format");
    const read=s=>JSON.parse(new TextDecoder("utf-8",{fatal:true}).decode(unb64(s)));
    head=read(parts[0]);claims=read(parts[1]);sig=unb64(parts[2]);
    if(head?.alg!=="RS256" || typeof head.kid!=="string" || head.kid.length>256 || head.crit)throw Error("header");
  }catch{fail(401,"invalid_identity");}
  const jwk=(await keys(fetcher)).find(k=>k.kid===head.kid && k.kty==="RSA" && (!k.use||k.use==="sig") && (!k.alg||k.alg==="RS256"));
  if(!jwk)fail(401,"invalid_identity");
  try{
    const key=await crypto.subtle.importKey("jwk",jwk,{name:"RSASSA-PKCS1-v1_5",hash:"SHA-256"},false,["verify"]);
    if(!await crypto.subtle.verify("RSASSA-PKCS1-v1_5",key,sig,new TextEncoder().encode(parts[0]+"."+parts[1])))throw Error("signature");
    const t=now();
    if(!claims || !["accounts.google.com","https://accounts.google.com"].includes(claims.iss) || claims.aud!==clientId ||
      claims.nonce!==nonce || !Number.isSafeInteger(claims.exp) || claims.exp<=t || !Number.isSafeInteger(claims.iat) || claims.iat>t+60 ||
      claims.iat>=claims.exp || (claims.nbf!==undefined && (!Number.isSafeInteger(claims.nbf)||claims.nbf>t+60)) ||
      typeof claims.sub!=="string" || !claims.sub.length || claims.sub.length>255 ||
      claims.email_verified!==true || typeof claims.email!=="string" || !/^[^\s@]+@[^\s@]+$/.test(claims.email) || claims.email.length>254) throw Error("claims");
  }catch{fail(401,"invalid_identity");}
  return {sub:claims.sub,email:claims.email,name:typeof claims.name==="string"?claims.name.trim().slice(0,100):""};
}
