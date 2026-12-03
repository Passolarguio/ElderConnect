/**
 * API nativa testavel sem React Native: somente refresh token opaco fica no
 * armazenamento seguro do dispositivo. JWT de acesso permanece em memoria.
 * A API de navegador /api/auth/* com HttpOnly NAO e modificada.
 */
export const MOBILE_REFRESH_KEY = 'elderconnect.mobile.refresh.v1';

export function createNativeSessionApi({baseUrl,fetchImpl=globalThis.fetch,secureStore,timeoutMs=15000}) {
  if (!secureStore || typeof secureStore.getItemAsync!=='function' ||
      typeof secureStore.setItemAsync!=='function' || typeof secureStore.deleteItemAsync!=='function') {
    throw new Error('Armazenamento seguro do dispositivo indisponivel.');
  }
  const base=(baseUrl||'http://localhost:8080').replace(/\/$/,'');
  let accessToken=null;
  let refreshInFlight=null;
  let tokenListener=()=>{};
  let sessionLostListener=()=>{};

  function saveToken(next) {
    accessToken=next||null;
    tokenListener(accessToken);
  }
  async function raw(path,{method='GET',body,token,form=false,authenticated=true}={}) {
    const headers={Accept:'application/json'};
    if(body!==undefined&&!form)headers['Content-Type']='application/json';
    const bearer=authenticated?(accessToken||token):null;
    if(bearer)headers.Authorization=`Bearer ${bearer}`;
    const controller=new AbortController();
    const timer=setTimeout(()=>controller.abort(),timeoutMs);
    try {
      const resp=await fetchImpl(`${base}/api${path}`,{
        method,headers,
        body:body===undefined?undefined:(form?body:JSON.stringify(body)),
        signal:controller.signal
      });
      const data=await resp.json().catch(()=>null);
      if(!resp.ok) {
        const error=new Error(data?.message||`A solicitacao falhou (${resp.status}).`);
        error.status=resp.status;
        throw error;
      }
      return data;
    } catch(e) {
      if(e.name==='AbortError')throw new Error('A conexao demorou muito. Tente novamente.');
      if(e instanceof TypeError)throw new Error('Nao foi possivel conectar a API. Confira o IP do PC e a rede Wi-Fi.');
      throw e;
    } finally {clearTimeout(timer);}
  }

  function assertSession(result) {
    if(!result?.token || !result?.refreshToken || !result?.user) {
      throw new Error('O servidor nao devolveu uma sessao valida.');
    }
    return result;
  }
  async function adopt(result) {
    const session=assertSession(result);
    // Persistir o refresh ANTES de expor o JWT, evitando sessao sem recuperacao.
    await secureStore.setItemAsync(MOBILE_REFRESH_KEY,session.refreshToken);
    saveToken(session.token);
    return {token:session.token,user:session.user};
  }
  async function clearLocal() {
    await secureStore.deleteItemAsync(MOBILE_REFRESH_KEY);
    saveToken(null);
  }
  async function refreshSession(knownRefresh) {
    const old=knownRefresh || await secureStore.getItemAsync(MOBILE_REFRESH_KEY);
    if(!old)return null;
    try {
      const data=await raw('/auth/mobile/refresh',{
        method:'POST',authenticated:false,body:{refreshToken:old}
      });
      return await adopt(data);
    }catch(e){
      if(e.status===401) {
        await clearLocal();
        sessionLostListener();
      }
      throw e;
    }
  }
  function renew() {
    if(!refreshInFlight) {
      refreshInFlight=refreshSession().finally(()=>{refreshInFlight=null;});
    }
    return refreshInFlight;
  }
  async function request(path,options={}) {
    const {retryAuth=true,...opts}=options;
    const previous=accessToken||opts.token||null;
    try {return await raw(path,opts);}catch(error) {
      if(error.status!==401||!retryAuth||!previous)throw error;
      try {
        // Renovacao unica para chamadas paralelas; se outra ja renovou, reutiliza JWT.
        if(accessToken===previous)await renew();
        if(!accessToken)throw new Error('Sessao indisponivel.');
      }catch(e){
        if(e.status!==401)throw e;
        throw new Error('Sua sessao expirou. Entre novamente.');
      }
      return raw(path,{...opts,token:accessToken});
    }
  }
  const postAuth=async(path,body)=>adopt(await raw(path,{method:'POST',body,authenticated:false}));

  return {
    mode:'api',
    setTokenListener(fn) {tokenListener=fn||(()=>{});return()=>{if(tokenListener===fn)tokenListener=()=>{};};},
    setSessionLostListener(fn) {sessionLostListener=fn||(()=>{});return()=>{if(sessionLostListener===fn)sessionLostListener=()=>{};};},
    async restoreSession() {
      // Chamar uma vez ao abrir; nao persiste o access token na memoria do aparelho.
      try {return await renew();}
      catch(e){if(e.status===401)return null;throw e;}
    },
    register:input=>postAuth('/auth/mobile/register',{
      fullName:input.name,email:input.email,password:input.password,role:input.role
    }),
    login:input=>postAuth('/auth/mobile/login',input),
    async logout() {
      const refreshToken=await secureStore.getItemAsync(MOBILE_REFRESH_KEY);
      if(refreshToken){
        try {
          await raw('/auth/mobile/logout',{
            method:'POST',authenticated:false,body:{refreshToken}
          });
        }catch(e){
          // Se a API nao respondeu, manter a sessao e informar: revogacao nao comprovada.
          if(e.status!==401)throw e;
        }
      }
      await clearLocal();
    },
    getMe:token=>request('/users/me',{token}),
    updateProfile:async(token,patch)=>{
      let avatarUrl=patch.avatarUrl;
      if(patch.avatarFile){
        const form=new FormData();
        form.append('file',{
          uri:patch.avatarFile.uri,
          type:patch.avatarFile.mimeType||'image/jpeg',
          name:patch.avatarFile.fileName||'avatar.jpg'
        });
        const response=await request('/users/me/avatar',{method:'POST',token,body:form,form:true});
        avatarUrl=response.avatarUrl;
      }
      const {avatarFile,...fields}=patch;
      return request('/users/me',{method:'PUT',token,body:{...fields,avatarUrl}});
    },
    setInterests:(token,interests)=>request('/users/me/interests',{
      method:'PUT',token,body:{interestIds:interests}
    }),
    getEvents:()=>request('/events',{authenticated:false,retryAuth:false}),
    // Sem modelo de ML integrado: nao fingir recomendacoes geradas por IA.
    
getRecommendations:token=>request('/recommendations',{token}),
    getFavorites:token=>request('/users/me/favorites',{token}),
    toggleFavorite:(token,id,exists)=>request(`/users/me/favorites/${encodeURIComponent(id)}`,{
      method:exists?'DELETE':'POST',token
    }),
    getRegistrations:token=>request('/users/me/registrations',{token}),
    registerForEvent:(token,id)=>request(`/events/${encodeURIComponent(id)}/registrations`,{
      method:'POST',token
    }),
    cancelRegistration:(token,id)=>request(`/events/${encodeURIComponent(id)}/registrations/me`,{
      method:'DELETE',token
    }),
    createEvent:(token,event)=>request('/events',{method:'POST',token,body:event}),
    getEventAttendees:(token,id)=>request(`/events/${encodeURIComponent(id)}/registrations`,{token})
  };
}
