'use strict';
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const publicDir = path.join(__dirname, '../public');
const read = name => fs.readFileSync(path.join(publicDir, name), 'utf8');
const {renderNotices, approvedUrl} = require('../public/dashboard.js');

class Element {
    constructor(tag = '') {
        this.tag = tag; this.children = []; this.attrs = {}; this.listeners = {}; this.value = ''; this.files = [];
        this.classList = {values: new Set(), add(s){ this.values.add(s); }, remove(s){this.values.delete(s);}};
    }
    setAttribute(k, v) { this.attrs[k] = v; }
    append(...children) { this.children.push(...children); }
    replaceChildren(fragment) { this.children = fragment.children; }
    addEventListener(k, fn) { this.listeners[k] = fn; }
    focus() { this.focused = true; }
}

function environment(script, responses, initial = {}) {
    const ids = {};
    const get = id => ids[id] ||= new Element();
    const doc = {getElementById:get, createElement:tag=>new Element(tag), createDocumentFragment:()=>new Element()};
    const local = new Map(Object.entries(initial)), session = new Map(), calls = [], nav = [];
    const storage = m => ({getItem:k=>m.get(k)||null, setItem:(k,v)=>m.set(k,v), removeItem:k=>m.delete(k)});
    const ctx = {document:doc, URL, FormData, localStorage:storage(local), sessionStorage:storage(session), window:{
        location:{assign:v=>nav.push(v),replace:v=>nav.push(v),hostname:'localhost'},addEventListener:()=>{}},
        fetch:async(route,opts={})=>{
            calls.push({route,opts}); const reply = responses.shift(); if(!reply) throw new Error('Unexpected request');
            return {ok:(reply.status||200)<300,status:reply.status||200,json:async()=>reply.body};
        }};
    vm.createContext(ctx); vm.runInContext(read(script),ctx);
    return {ctx,get,local,session,calls,nav,doc};
}

test('existing account follows the actual legacy response and stores no cached profile', async()=>{
    const env=environment('app.js',[{body:{token:'sample-session',user:{email:'someone@example.test'}}}],{jdsg_user:'old'});
    await env.ctx.handleCredentialResponse({credential:'sample-login'});
    assert.equal(env.calls[0].route,'/api/auth/google');
    assert.equal(env.session.get('jdsg_token'),'sample-session'); assert.equal(env.local.size,0);
    assert.deepEqual(env.nav,['dashboard.html']);
});
test('failed sign-in can retry, incomplete sign-in prompts for a profile not a logged-in state',async()=>{
    const env=environment('app.js',[{status:503},{body:{exists:false,email:'example@example.test',token:'temp',name:'Example'}}]);
    await env.ctx.handleCredentialResponse({credential:'test'}); assert.match(env.get('login-status').textContent,/try/);
    await env.ctx.handleCredentialResponse({credential:'other'});
    assert.equal(env.get('full_name').focused,true); assert.equal(env.get('full_name').value,'Example');
    assert.equal(env.session.size,0); assert.deepEqual(env.nav,[]);
});
test('new profile without photo uses a real profile request and goes to dashboard',async()=>{
    const env=environment('app.js',[{body:{exists:false,email:'synthetic@example.test',name:'Synthetic',token:'temp'}},{body:{}}]);
    await env.ctx.handleCredentialResponse({credential:'test'});
    env.get('phone').value='0000000000';env.get('role').value='student';
    const button = new Element();
    await env.get('signup-form').listeners.submit({preventDefault(){},target:{querySelector(){return button;}}});
    assert.deepEqual(env.calls.map(c=>c.route),['/api/auth/google','/api/users/me']);
    assert.equal(env.calls[1].opts.method,'PUT');
    assert.deepEqual(JSON.parse(env.calls[1].opts.body),{full_name:'Synthetic',role:'student',phone:'0000000000'});
    assert.deepEqual(env.nav,['dashboard.html']);
});
test('expired legacy browser session clears only portal keys and opens sign-in',async()=>{
    const env=environment('dashboard.js',[{status:401},{body:[]}],{jdsg_token:'expired',jdsg_user:'old',other:'keep'});
    await new Promise(resolve=>setImmediate(resolve));
    assert.deepEqual(env.nav,['index.html']); assert.equal(env.session.has('jdsg_token'),false);
    assert.equal(env.local.has('jdsg_user'),false); assert.equal(env.local.get('other'),'keep');
});
test('valid legacy session fetches profile from this deployment, not browser history',async()=>{
    const env=environment('dashboard.js',[{body:{email:'user@example.test',full_name:'Example',role:'student',class:'HS I'}},{body:[]}],{jdsg_token:'test',jdsg_user:'old'});
    await new Promise(resolve=>setImmediate(resolve));
    assert.equal(env.get('detail-val-1').textContent,'HS I');
    assert.deepEqual(env.calls.map(c=>c.route),['/api/users/me','/api/notifications']);
    assert.equal(env.session.get('jdsg_token'),'test'); assert.equal(env.local.has('jdsg_user'),false);
    env.ctx.logout(); assert.equal(env.session.size,0); assert.deepEqual(env.nav,['index.html']);
});
test('renders the official notice title as literal text; rejects unrelated sources',()=>{
    const doc={createElement:t=>new Element(t),createDocumentFragment:()=>new Element()};
    const list=new Element();
    renderNotices(list,[
        {title:'Arts & Science <Updates>',url:'https://jdsgcollege.edu.in/notices/semester/',date:'20 June'},
        {title:'Offsite',url:'https://example.test/',date:'20 June'}
    ],doc);
    assert.equal(list.children.length,1); assert.equal(list.children[0].children[0].textContent,'Arts & Science <Updates>');
    assert.equal(list.children[0].children.at(-1).href,'https://jdsgcollege.edu.in/notices/semester/');
    renderNotices(list,[],doc); assert.match(list.children[0].textContent,/No notices/);
    assert.throws(()=>renderNotices(list,[{title:'Invalid URL',url:'not a link'}],doc));
    assert.equal(approvedUrl('http://jdsgcollege.edu.in/',new Set(['jdsgcollege.edu.in'])),null);
});
test('scripts, styles, input labels and fallback avatar resolve locally where possible',()=>{
    for(const filename of ['index.html','dashboard.html','privacy.html','terms.html']){
        const html=read(filename);
        assert.match(html,/<html lang="en"/); assert.match(html,/<main[\s>]/);
        for(const [,ref] of html.matchAll(/(?:src|href)="([^"#:]+)"/g)){
            assert.equal(fs.existsSync(path.join(publicDir,ref)),true,`${filename}: ${ref}`);
        }
        const scripts=[...html.matchAll(/<script\b[^>]*\bsrc="(https?:[^"]+)"/g)].map(hit=>hit[1]);
        assert.deepEqual(scripts,filename==='index.html'?['https://accounts.google.com/gsi/client']:[]);
    }
    const html=read('index.html');
    for(const [,id] of html.matchAll(/<(?:input|select)\b[^>]*\bid="([^"]+)"/g))assert.match(html,new RegExp('for="'+id+'"'));
    assert.match(html,/not an official college service/i);
});
