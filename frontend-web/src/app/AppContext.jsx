import {createContext,useContext,useEffect,useMemo,useState} from 'react';
import {demoStore} from '../services/demoStore.js';
import {httpApi} from '../services/httpApi.js';
const service=import.meta.env.VITE_API_MODE==='api'?httpApi:demoStore;
const Context=createContext(null);
export const useApp=()=>{const state=useContext(Context);if(!state)throw new Error('useApp fora de AppProvider');return state;};
export function nextScreen(user){if(!user?.age || !user?.city)return '/criar-perfil';if(user.role==='USER' && !user.interests?.length)return '/escolher-interesses';return user.role==='ORGANIZER'?'/organizador':'/inicio';}
export function AppProvider({children}){
 const [user,setUser]=useState(null),[token,setToken]=useState(null);
 const [events,setEvents]=useState([]),[recommendations,setRecommendations]=useState([]);
 const [favorites,setFavorites]=useState([]),[registrations,setRegistrations]=useState([]);
 const [booting,setBooting]=useState(true),[busy,setBusy]=useState(false),[notice,setNotice]=useState('');
 const isDemo=service.mode==='demo';
 const notify=msg=>setNotice(msg);
 function resetUser(){setUser(null);setToken(null);setEvents([]);setFavorites([]);setRegistrations([]);setRecommendations([]);}
 async function fetchData(current=user,authToken=token){
  if(!current)return;
  const results=await Promise.allSettled([
   service.getEvents(),
   isDemo?service.getRecommendations(current):service.getRecommendations(authToken),
   isDemo?service.getFavorites(current.id):service.getFavorites(authToken),
   isDemo?service.getRegistrations(current.id):service.getRegistrations(authToken)
  ]);
  const value=(index,fallback)=>results[index].status==='fulfilled'?results[index].value:fallback;
  const ev=value(0,[]),rec=value(1,[]),favs=value(2,[]),regs=value(3,[]);
  setEvents(Array.isArray(ev)?ev:ev?.items||[]);
  const list=Array.isArray(rec)?rec:rec?.items||[];
  setRecommendations(list.map(r=>r.event?{...r.event,recommendationScore:r.score,recommendationReason:r.reason}:r));
  setFavorites(Array.isArray(favs)?favs:favs?.eventIds||[]);
  setRegistrations(Array.isArray(regs)?regs:regs?.eventIds||[]);
  if(results[0].status==='rejected')notify('Nao foi possivel carregar eventos. Confira a conexao com a API.');
 }
 useEffect(()=>{
  let active=true;
  // Limpa qualquer access token da antiga 03C salvo em sessionStorage.
  sessionStorage.removeItem('elderconnect.api.token');
  const stopToken=isDemo?()=>{}:service.setTokenListener(setToken);
  const stopInvalid=isDemo?()=>{}:service.setSessionLostListener(()=>{if(active)resetUser();});
  (async()=>{
   try {
    if(isDemo){const current=await service.getMe();if(active&&current){setUser(current);await fetchData(current,'demo');}}
    else {
     const session=await service.restoreSession();
     if(session&&active){const current=await service.getMe(session.token);
      if(active){setUser(current);setToken(session.token);await fetchData(current,session.token);}}
    }
   } catch(error){
    if(active){resetUser();notify('Nao foi possivel recuperar a sessao. Confira a conexao com a API.');}
   } finally {if(active)setBooting(false);}
  })();
  return ()=>{active=false;stopToken();stopInvalid();};
  // eslint-disable-next-line react-hooks/exhaustive-deps
 },[]);
 async function run(action){setBusy(true);setNotice('');try{return await action();}catch(e){notify(e.message||'Ocorreu um erro.');throw e;}finally{setBusy(false);}}
 async function register(input){return run(async()=>{const response=await service.register(input);await adopt(response);return response.user;});}
 async function login(input){return run(async()=>{const response=await service.login(input);await adopt(response);return response.user;});}
 async function adopt({user:next,token:nextToken}){
   setUser(next);setToken(nextToken||null);
   // Apenas o cookie HttpOnly persiste; token JWT fica em memoria.
   await fetchData(next,nextToken);
 }
 async function logout(){
  // Se a API estiver indisponivel, nao fingimos ter revogado o cookie no servidor.
  if(isDemo)await service.logout();else await service.logout();
  resetUser();notify('');
 }
 async function saveProfile(patch){return run(async()=>{
   const next=isDemo?await service.updateProfile(user.id,patch):await service.updateProfile(token,patch);
   setUser(next);await fetchData(next,token);return next;
 });}
 async function saveInterests(ids){return run(async()=>{
   const next=isDemo?await service.setInterests(user.id,ids):await service.setInterests(token,ids);
   setUser(next);await fetchData(next,token);return next;
 });}
 async function toggleFavorite(eventId){return run(async()=>{
   const exists=favorites.includes(eventId);
   if(isDemo)await service.toggleFavorite(user.id,eventId);else await service.toggleFavorite(token,eventId,exists);
   setFavorites(old=>exists?old.filter(id=>id!==eventId):[...old,eventId]);
   notify(exists?'Evento removido dos favoritos.':'Evento salvo nos favoritos.');
 });}
 async function joinEvent(eventId){return run(async()=>{
   if(isDemo)await service.registerForEvent(user.id,eventId);else await service.registerForEvent(token,eventId);
   await fetchData(user,token);notify('Inscricao realizada!');
 });}
 async function cancelRegistration(eventId){return run(async()=>{
   if(isDemo)await service.cancelRegistration(user.id,eventId);else await service.cancelRegistration(token,eventId);
   await fetchData(user,token);notify('Inscricao cancelada.');
 });}
 async function getEventAttendees(eventId){return isDemo?Promise.resolve([]):service.getEventAttendees(token,eventId);}
 async function publishEvent(payload){return run(async()=>{
   const created=isDemo?await service.createEvent(user.id,user.name,payload):await service.createEvent(token,payload);
   await fetchData(user,token);notify('Evento publicado!');return created;
 });}
 const value=useMemo(()=>({user,token,events,recommendations,favorites,registrations,booting,busy,notice,notify,isDemo,register,login,logout,saveProfile,saveInterests,toggleFavorite,joinEvent,cancelRegistration,publishEvent,getEventAttendees,refresh:()=>fetchData()}),[user,token,events,recommendations,favorites,registrations,booting,busy,notice]);
 return <Context.Provider value={value}>{children}</Context.Provider>;
}
