import {bytes,asJson,fail} from "./shared.js";
const official="https://jdsgcollege.edu.in";
const wp=official+"/wp-json/wp/v2";
const CACHE_KEY="notices-v1";
const FRESH=30*60*1000;
const inFlight=new WeakMap();
function titleText(html){
  if(typeof html!=="string")return "";
  const named={amp:"&",lt:"<",gt:">",quot:'"',apos:"'",nbsp:" ",ndash:"–",mdash:"—",rsquo:"’",lsquo:"‘",ldquo:"“",rdquo:"”",hellip:"…"};
  return html.replace(/<[^>]*>/g," ").replace(/&(#x[\da-f]+|#\d+|\w+);/gi,(raw,s)=>{
    if(s[0]!=="#")return named[s]??raw;
    const n=s[1]?.toLowerCase()==="x"?parseInt(s.slice(2),16):Number(s.slice(1));
    return n>0&&n<=0x10ffff&&!(n>=0xd800&&n<=0xdfff)?String.fromCodePoint(n):"";
  }).replace(/\s+/g," ").trim().slice(0,300);
}
function officialUrl(str){
  try{const u=new URL(str);if(u.origin===official&&!u.username&&!u.password)return u.href;}catch{}
  return null;
}
async function fetchList(fetcher,url) {
  const r=await fetcher(url,{headers:{Accept:"application/json"},redirect:"error",signal:AbortSignal.timeout(8000)});
  if(!r.ok)throw Error("upstream");
  const list=JSON.parse(new TextDecoder().decode(await bytes(r.body,512*1024)));
  if(!Array.isArray(list))throw Error("shape");
  return list;
}
export function normalizePosts(rows) {
  const out=new Map();
  for(const r of rows){
    if(!r||!Number.isSafeInteger(r.id)||r.id<=0)continue;
    const url=officialUrl(r.link),title=titleText(r.title?.rendered);
    const rawDate=r.date_gmt, t=typeof rawDate==="string"&&/^\d{4}-\d\d-\d\dT\d\d:\d\d:\d\dZ?$/.test(rawDate)?Date.parse(rawDate.endsWith("Z")?rawDate:rawDate+"Z"):NaN;
    if(!url||!title||!Number.isFinite(t))continue;
    const id=String(r.id);
    const category=/\b(admissions?|enrolment|enrollment)\b/i.test(title)?"Admissions":/\b(exams?|examination[s]?|results?)\b/i.test(title)?"Exams":"General";
    out.set(id,{id,title,url,date:new Date(t).toISOString(),category,summary:""});
  }
  if(rows.length&&!out.size)throw Error("no_valid_posts");
  return [...out.values()].sort((a,b)=>b.date.localeCompare(a.date));
}
async function sync(env,fetcher) {
  if(!env.NOTICES)throw Error("binding");
  const cats=await fetchList(fetcher,wp+"/categories?slug=notifications&_fields=id,slug");
  const id=cats.find(c=>c?.slug==="notifications"&&Number.isSafeInteger(c.id)&&c.id>0)?.id;
  if(!id)throw Error("missing_category");
  const rows=await fetchList(fetcher,wp+"/posts?categories="+id+"&per_page=50&orderby=date&order=desc&_fields=id,title,link,date_gmt");
  const payload={notices:normalizePosts(rows),updatedAt:new Date().toISOString(),stale:false};
  // No TTL: a transient source outage must not erase the last known genuine notices.
  await env.NOTICES.put(CACHE_KEY,JSON.stringify(payload));
  return payload;
}
export function refresh(env,fetcher) {
  if(!inFlight.has(env))inFlight.set(env,sync(env,fetcher).finally(()=>inFlight.delete(env)));
  return inFlight.get(env);
}
export async function notices(env,ctx,fetcher) {
  let cached;
  try{cached=await env.NOTICES.get(CACHE_KEY,"json");}catch{fail(503,"notices_unavailable");}
  if(cached&&Array.isArray(cached.notices)&&Number.isFinite(Date.parse(cached.updatedAt))){
    const stale=Date.now()-Date.parse(cached.updatedAt)>FRESH;
    if(stale)ctx.waitUntil(refresh(env,fetcher).catch(()=>{}));
    return asJson({...cached,stale});
  }
  try{return asJson(await refresh(env,fetcher));}catch{fail(503,"notices_unavailable");}
}
