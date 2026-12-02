/* Etapa 03E: API HTTP com access token somente em memoria e refresh cookie HttpOnly.
 * A API nunca devolve o refresh token ao JavaScript: o navegador envia o cookie.
 */
export function createHttpApi({baseUrl='http://localhost:8080',fetchImpl=fetch}={}) {
  const base=baseUrl.replace(/\/$/,'');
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
    const timeout=setTimeout(()=>controller.abort(),15000);
    try {
      const response=await fetchImpl(`${base}/api${path}`,{
        method,headers,
        credentials:'include', // necessario para receber/enviar elderconnect_refresh
        body:body===undefined?undefined:(form?body:JSON.stringify(body)),
        signal:controller.signal
      });
      const data=await response.json().catch(()=>null);
      if(!response.ok) {
        const error=new Error(data?.message||data?.error||`Falha na solicitacao (${response.status}).`);
        error.status=response.status;
        throw error;
      }
      return data;
    } catch(error) {
      if(error.name==='AbortError')throw new Error('A conexao demorou muito. Tente novamente.');
      if(error instanceof TypeError)throw new Error('Nao foi possivel acessar o servidor Spring Boot.');
      throw error;
    } finally { clearTimeout(timeout); }
  }

  // Uma unica renovacao para varias requisicoes simultaneas com JWT expirado.
  function renew() {
    if(!refreshInFlight) {
      refreshInFlight=raw('/auth/refresh',{method:'POST',authenticated:false})
        .then(result=>{if(!result?.token||!result?.user)throw new Error('Resposta de refresh invalida.');saveToken(result.token);return result;})
        .finally(()=>{refreshInFlight=null;});
    }
    return refreshInFlight;
  }

  async function request(path,options={}) {
    const {retryAuth=true,...opts}=options;
    const previous=accessToken||opts.token||null;
    try {return await raw(path,opts);} catch(error) {
      if(error.status!==401||!retryAuth||!previous)throw error;
      try {
        // Uma requisicao atrasada pode ter usado token antigo mesmo apos renovar.
        if(accessToken===previous)await renew();
        if(!accessToken)throw new Error('Sessao nao recuperada.');
      } catch {
        saveToken(null);
        sessionLostListener();
        throw new Error('Sua sessao expirou. Entre novamente.');
      }
      return raw(path,{...opts,token:accessToken}); // no maximo uma repeticao
    }
  }

  async function authenticate(path,body) {
    const response=await raw(path,{method:'POST',body,authenticated:false});
    if(!response?.token||!response?.user)throw new Error('Resposta de autenticacao invalida.');
    saveToken(response.token);
    return response;
  }

  return {
    mode:'api',
    setTokenListener(listener) {tokenListener=listener||(()=>{});return ()=>{if(tokenListener===listener)tokenListener=()=>{};};},
    setSessionLostListener(listener) {sessionLostListener=listener||(()=>{});return ()=>{if(sessionLostListener===listener)sessionLostListener=()=>{};};},
    clearSession(){saveToken(null);},
    // No inicio de cada aba recupere a sessao por cookie; nenhum JWT e persistido no JS.
    async restoreSession(){
      try {return await renew();}
      catch(error){if(error.status===401){saveToken(null);return null;}throw error;}
    },
    register:input=>authenticate('/auth/register',{fullName:input.name,email:input.email,password:input.password,role:input.role}),
    login:input=>authenticate('/auth/login',input),
    async logout(){await raw('/auth/logout',{method:'POST',authenticated:false});saveToken(null);},
    getMe:token=>request('/users/me',{token}),
    updateProfile:async(token,patch)=>{
      let avatarUrl=patch.avatarUrl;
      if(patch.avatarFile){const form=new FormData();form.append('file',patch.avatarFile);
        const image=await request('/users/me/avatar',{method:'POST',token,body:form,form:true});avatarUrl=image.avatarUrl;}
      const {avatarFile,...fields}=patch;
      return request('/users/me',{method:'PUT',token,body:{...fields,avatarUrl}});
    },
    setInterests:(token,interests)=>request('/users/me/interests',{method:'PUT',token,body:{interestIds:interests}}),
    getEvents:()=>request('/events',{retryAuth:false}),
    getEventAttendees:(token,id)=>request(`/events/${encodeURIComponent(id)}/registrations`,{token}),
    getRecommendations:token=>request('/recommendations',{token}),
    getFavorites:token=>request('/users/me/favorites',{token}),
    toggleFavorite:(token,id,exists)=>request(`/users/me/favorites/${encodeURIComponent(id)}`,{method:exists?'DELETE':'POST',token}),
    getRegistrations:token=>request('/users/me/registrations',{token}),
    registerForEvent:(token,id)=>request(`/events/${encodeURIComponent(id)}/registrations`,{method:'POST',token}),
    cancelRegistration:(token,id)=>request(`/events/${encodeURIComponent(id)}/registrations/me`,{method:'DELETE',token}),
    createEvent:(token,payload)=>request('/events',{method:'POST',token,body:payload})
  };
}
const env=import.meta.env||{};
export const httpApi=createHttpApi({baseUrl:env.VITE_API_URL||'http://localhost:8080'});
