import test from 'node:test';
import assert from 'node:assert/strict';
import {createHttpApi} from './httpApi.js';

const json=(value,status=200)=>new Response(JSON.stringify(value),{status,headers:{'Content-Type':'application/json'}});
const user={id:'0baf6ea7-1a74-4791-b1c0-88a8e051db7f',name:'Ana',email:'ana@example.test',role:'USER',age:null,city:'',interests:[]};

// Nao armazena o refresh em JS: browser gerencia o cookie HttpOnly.
test('login usa credentials include e autentica /users/me pelo Bearer',async()=>{
 const calls=[];
 const api=createHttpApi({fetchImpl:async(url,init)=>{
   calls.push({url,init});
   if(url.endsWith('/auth/login'))return json({token:'jwt-1',user});
   if(url.endsWith('/users/me')){
     assert.equal(init.headers.Authorization,'Bearer jwt-1');
     return json(user);
   }
   throw new Error('Requisicao inesperada: '+url);
 }});
 const response=await api.login({email:'ana@example.test',password:'senha'});
 assert.equal(response.token,'jwt-1');
 assert.deepEqual(await api.getMe(),user);
 assert.equal(calls[0].init.credentials,'include');
 assert.equal(calls[1].init.credentials,'include');
 assert.equal(calls[0].init.headers.Authorization,undefined);
});

test('restaura sessao sem JWT persistido, renovando cookie',async()=>{
 let refresh=0;
 const api=createHttpApi({fetchImpl:async(url,init)=>{
   if(url.endsWith('/auth/refresh')){
     assert.equal(init.credentials,'include');
     assert.equal(init.headers.Authorization,undefined);
     refresh++;return json({token:'jwt-renovado',user});
   }
   if(url.endsWith('/users/me')){
     assert.equal(init.headers.Authorization,'Bearer jwt-renovado');return json(user);
   }
   throw Error(url);
 }});
 assert.equal((await api.restoreSession()).token,'jwt-renovado');
 assert.equal((await api.getMe()).id,user.id);
 assert.equal(refresh,1);
});

test('ausencia de refresh cookie nao inicia sessao',async()=>{
 const api=createHttpApi({fetchImpl:async()=>json({message:'Nao autenticado'},401)});
 assert.equal(await api.restoreSession(),null);
});

test('401 simultaneos compartilham um refresh e repetem com JWT novo',async()=>{
 let refresh=0;
 const api=createHttpApi({fetchImpl:async(url,init)=>{
   if(url.endsWith('/auth/login'))return json({token:'jwt-antigo',user});
   if(url.endsWith('/auth/refresh')){
     refresh++;
     await new Promise(resolve=>setTimeout(resolve,10));
     return json({token:'jwt-novo',user});
   }
   if(url.endsWith('/users/me/favorites')||url.endsWith('/users/me/registrations')){
     if(init.headers.Authorization==='Bearer jwt-antigo')return json({message:'JWT expirou'},401);
     assert.equal(init.headers.Authorization,'Bearer jwt-novo');
     return json({eventIds:[]});
   }
   throw new Error(url);
 }});
 await api.login({email:'ana@example.test',password:'senha'});
 const results=await Promise.all([api.getFavorites('jwt-antigo'),api.getRegistrations('jwt-antigo')]);
 assert.deepEqual(results,[{eventIds:[]},{eventIds:[]}]);
 assert.equal(refresh,1);
});

test('sem refresh valido apos 401 limpa a sessao e avisa',async()=>{
 let lost=0;
 const api=createHttpApi({fetchImpl:async(url)=>{
   if(url.endsWith('/auth/login'))return json({token:'jwt-antigo',user});
   if(url.endsWith('/auth/refresh'))return json({message:'Refresh expirado'},401);
   if(url.endsWith('/users/me'))return json({message:'JWT expirado'},401);
   throw Error(url);
 }});
 api.setSessionLostListener(()=>lost++);
 await api.login({email:'ana@example.test',password:'senha'});
 await assert.rejects(()=>api.getMe(),/sessao expirou/i);
 assert.equal(lost,1);
});

test('logout revoga no servidor e remove access token da memoria',async()=>{
 const calls=[];
 const api=createHttpApi({fetchImpl:async(url,init)=>{
   calls.push({url,init});
   if(url.endsWith('/auth/login'))return json({token:'jwt-1',user});
   if(url.endsWith('/auth/logout'))return new Response(null,{status:204});
   if(url.endsWith('/users/me'))return json({message:'Nao autenticado'},401);
   throw Error(url);
 }});
 await api.login({email:'ana@example.test',password:'senha'});
 await api.logout();
 assert.equal(calls.at(-1).init.headers.Authorization,undefined);
 assert.equal(calls.at(-1).init.credentials,'include');
});
