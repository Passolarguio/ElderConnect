import {test} from 'node:test';
import assert from 'node:assert/strict';
import {createNativeSessionApi,MOBILE_REFRESH_KEY} from './nativeSessionApi.js';

function fixture(handler) {
  const map=new Map();
  const secureStore={
    async getItemAsync(k){return map.get(k)||null;},
    async setItemAsync(k,v){map.set(k,v);},
    async deleteItemAsync(k){map.delete(k);}
  };
  const requests=[];
  const fetchImpl=async(url,opts)=>{
    requests.push({url,opts});
    const next=await handler(url,opts,requests.length);
    return {
      ok:next.status>=200&&next.status<300,status:next.status,
      async json(){return next.data??null;}
    };
  };
  const api=createNativeSessionApi({baseUrl:'http://localhost:8080',fetchImpl,secureStore});
  return {api,map,requests};
}
const ok=(data,status=200)=>({status,data});
const session=(refreshToken,token='jwt')=>({refreshToken,token,user:{id:'user-1',name:'Ana',role:'USER'}});

test('login mobile salva somente refresh token no SecureStore',async()=>{
  const f=fixture(async(url)=>{
    assert.ok(url.endsWith('/api/auth/mobile/login'));
    return ok(session('refresh-um'));
  });
  const result=await f.api.login({email:'ana@example.test',password:'senha'});
  assert.equal(result.token,'jwt');
  assert.equal(f.map.get(MOBILE_REFRESH_KEY),'refresh-um');
  assert.deepEqual([...f.map.keys()],[MOBILE_REFRESH_KEY]);
  assert.equal(f.requests[0].opts.headers.Authorization,undefined);
});

test('restoreSession rotaciona o refresh token sem digitar a senha',async()=>{
  const f=fixture(async(url,opts)=>{
    assert.ok(url.endsWith('/auth/mobile/refresh'));
    assert.equal(JSON.parse(opts.body).refreshToken,'antigo');
    return ok(session('novo','jwt-novo'));
  });
  f.map.set(MOBILE_REFRESH_KEY,'antigo');
  const restored=await f.api.restoreSession();
  assert.equal(restored.user.name,'Ana');
  assert.equal(f.map.get(MOBILE_REFRESH_KEY),'novo');
});

test('refresh rejeitado limpa credencial local e retorna sessao ausente',async()=>{
  const f=fixture(async()=>({status:401,data:{message:'Sessao expirada'}}));
  f.map.set(MOBILE_REFRESH_KEY,'antigo');
  assert.equal(await f.api.restoreSession(),null);
  assert.equal(f.map.has(MOBILE_REFRESH_KEY),false);
});

test('duas requisicoes simultaneas com 401 usam uma unica rotacao',async()=>{
  let refreshCalls=0;
  const f=fixture(async(url,opts)=>{
    if(url.endsWith('/auth/mobile/login'))return ok(session('refresh-inicial','jwt-antigo'));
    if(url.endsWith('/auth/mobile/refresh')) {
      refreshCalls++;
      await new Promise(resolve=>setTimeout(resolve,15));
      return ok(session('refresh-novo','jwt-novo'));
    }
    if(url.endsWith('/users/me')){
      return opts.headers.Authorization==='Bearer jwt-novo'
        ?ok({id:'user-1'})
        :{status:401,data:{message:'JWT expirado'}};
    }
    throw new Error(`Rota inesperada: ${url}`);
  });
  await f.api.login({email:'ana@example.test',password:'senha'});
  const [a,b]=await Promise.all([f.api.getMe('jwt-antigo'),f.api.getMe('jwt-antigo')]);
  assert.deepEqual(a,{id:'user-1'});
  assert.deepEqual(b,{id:'user-1'});
  assert.equal(refreshCalls,1);
  assert.equal(f.map.get(MOBILE_REFRESH_KEY),'refresh-novo');
});

test('logout envia refresh e apaga credencial armazenada',async()=>{
  const f=fixture(async(url,opts)=>{
    assert.ok(url.endsWith('/auth/mobile/logout'));
    assert.equal(JSON.parse(opts.body).refreshToken,'refresh-um');
    return ok(null,204);
  });
  f.map.set(MOBILE_REFRESH_KEY,'refresh-um');
  await f.api.logout();
  assert.equal(f.map.has(MOBILE_REFRESH_KEY),false);
});

test('erro de rede no logout nao finge revogacao no backend',async()=>{
  const f=fixture(async()=>{throw new TypeError('network');});
  f.map.set(MOBILE_REFRESH_KEY,'refresh-um');
  await assert.rejects(()=>f.api.logout(),/Nao foi possivel conectar/);
  assert.equal(f.map.get(MOBILE_REFRESH_KEY),'refresh-um');
});

test('favoritos, eventos, participantes e recomendacoes usam a mesma API existente',async()=>{
  const f=fixture(async(url,opts)=>{
    if(url.endsWith('/api/events'))return ok([{id:'evento-1'}]);
    if(url.endsWith('/api/users/me/favorites'))return ok({eventIds:['evento-1']});
    if(url.endsWith('/api/events/evento-1/registrations'))return ok([{name:'Ana'}]);
    if(url.endsWith('/api/recommendations')) {
      assert.equal(opts.headers.Authorization, 'Bearer token');
      return ok({
        items: [
          {
            event: {id: 'evento-1'},
            score: 0.9,
            reason: 'Combina com seus interesses'
          }
        ],
        modelVersion: 'synthetic-logreg-v0'
      });
    }
    throw new Error(url);
  });
  assert.equal((await f.api.getEvents())[0].id,'evento-1');
  assert.deepEqual((await f.api.getFavorites('token')).eventIds,['evento-1']);
  assert.equal((await f.api.getEventAttendees('token','evento-1'))[0].name,'Ana');
  const recommendations = await f.api.getRecommendations('token');
  assert.equal(recommendations.items.length, 1);
  assert.equal(recommendations.items[0].event.id, 'evento-1');
  assert.equal(recommendations.items[0].score, 0.9);
  assert.equal(recommendations.modelVersion, 'synthetic-logreg-v0');
});
