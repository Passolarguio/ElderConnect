import React,{createContext,useContext,useEffect,useRef,useState} from 'react';
import {AppState} from 'react-native';
import {demoStore} from '../services/demoStore';
import {httpApi} from '../services/httpApi';
const api=process.env.EXPO_PUBLIC_API_MODE==='api'?httpApi:demoStore;
const Context=createContext(null);
export const useApp=()=>useContext(Context);

export function Provider({children}){
 const [user,setUser]=useState(null),[token,setToken]=useState(null);
 const [events,setEvents]=useState([]),[recommendations,setRecommendations]=useState([]);
 const [favorites,setFavorites]=useState([]),[registrations,setRegistrations]=useState([]);
 const [booting,setBooting]=useState(true),[busy,setBusy]=useState(false);
 const [connectionNotice,setConnectionNotice]=useState('');
 const isDemo=api.mode==='demo';
 const currentUser=useRef(null),currentToken=useRef(null);
 currentUser.current=user;currentToken.current=token;

 function reset(){
  currentUser.current=null;currentToken.current=null;
  setUser(null);setToken(null);setEvents([]);setRecommendations([]);
  setFavorites([]);setRegistrations([]);
 }
 async function refresh(current=currentUser.current,t=currentToken.current){
  if(!current)return;
  const results=await Promise.allSettled([
   api.getEvents(),
   isDemo?api.getRecommendations(current):api.getRecommendations(t),
   isDemo?api.getFavorites(current.id):api.getFavorites(t),
   isDemo?api.getRegistrations(current.id):api.getRegistrations(t)
  ]);
  const value=(i,otherwise)=>results[i].status==='fulfilled'?results[i].value:otherwise;
  const ev=value(0,[]),rec=value(1,[]),fav=value(2,[]),reg=value(3,[]);
  setEvents(Array.isArray(ev)?ev:ev?.items||[]);
  const items=Array.isArray(rec)?rec:rec?.items||[];
  setRecommendations(items.map(x=>x.event?{...x.event,recommendationScore:x.score}:x));
  setFavorites(Array.isArray(fav)?fav:fav?.eventIds||[]);
  setRegistrations(Array.isArray(reg)?reg:reg?.eventIds||[]);
  // A ausencia do servico de ML nao invalida o acesso a eventos.
  if(results[0].status==='rejected')setConnectionNotice('Nao foi possivel carregar os eventos. Confira a conexao com o servidor.');
  else setConnectionNotice('');
 }

 useEffect(()=>{
  let active=true;
  const stopToken=isDemo?()=>{}:api.setTokenListener(next=>{
   if(active){currentToken.current=next;setToken(next);}
  });
  const stopLost=isDemo?()=>{}:api.setSessionLostListener(()=>{if(active)reset();});
  (async()=>{
   try{
    if(isDemo){
     const saved=await api.getMe();
     if(active&&saved){currentUser.current=saved;setUser(saved);await refresh(saved,'demo');}
    }else{
     const session=await api.restoreSession();
     if(active&&session){
      const saved=await api.getMe(session.token);
      if(active){currentUser.current=saved;setUser(saved);setToken(session.token);await refresh(saved,session.token);}
     }
    }
   }catch(e){
    if(active)setConnectionNotice(e.message||'Nao foi possivel recuperar a sessao.');
   }finally{if(active)setBooting(false);}
  })();
  const subscription=AppState.addEventListener('change',state=>{
   if(state==='active'&&currentUser.current){
    refresh(currentUser.current,currentToken.current).catch(e=>{
     if(active)setConnectionNotice(e.message||'Confira a conexao com o servidor.');
    });
   }
  });
  return()=>{active=false;stopToken();stopLost();subscription.remove();};
  // Ciclo unico de inicializacao da sessao.
 },[]);
 async function task(fn){setBusy(true);try{return await fn();}finally{setBusy(false);}}
 async function adopt(session){
  currentUser.current=session.user;currentToken.current=session.token;
  setUser(session.user);setToken(session.token);setConnectionNotice('');
  await refresh(session.user,session.token);
  return session.user;
 }
 async function register(input){return task(async()=>adopt(await api.register(input)));}
 async function login(input){return task(async()=>adopt(await api.login(input)));}
 async function logout(){
  // Se a rede cair, nao comunicar revogacao inexistente: a tela mostra o erro.
  await task(()=>api.logout());
  reset();setConnectionNotice('');
 }
 async function saveProfile(patch){return task(async()=>{
  const next=isDemo?await api.updateProfile(user.id,patch):await api.updateProfile(token,patch);
  currentUser.current=next;setUser(next);await refresh(next,currentToken.current);return next;
 });}
 async function saveInterests(ids){return task(async()=>{
  const next=isDemo?await api.setInterests(user.id,ids):await api.setInterests(token,ids);
  currentUser.current=next;setUser(next);await refresh(next,currentToken.current);return next;
 });}
 async function toggleFavorite(id){const already=favorites.includes(id);return task(async()=>{
  if(isDemo)await api.toggleFavorite(user.id,id);else await api.toggleFavorite(token,id,already);
  setFavorites(prev=>already?prev.filter(x=>x!==id):[...new Set([...prev,id])]);
 });}
 async function joinEvent(id){return task(async()=>{
  if(isDemo)await api.registerForEvent(user.id,id);else await api.registerForEvent(token,id);
  await refresh(user,currentToken.current);
 });}
 async function cancelRegistration(id){return task(async()=>{
  if(isDemo)await api.cancelRegistration(user.id,id);else await api.cancelRegistration(token,id);
  await refresh(user,currentToken.current);
 });}
 async function publishEvent(payload){return task(async()=>{
  const event=isDemo?await api.createEvent(user.id,user.name,payload):await api.createEvent(token,payload);
  await refresh(user,currentToken.current);return event;
 });}
 async function getEventAttendees(id){return isDemo?[]:api.getEventAttendees(currentToken.current,id);}
 const value={user,token,events,recommendations,favorites,registrations,booting,busy,
  isDemo,connectionNotice,register,login,logout,saveProfile,saveInterests,toggleFavorite,
  joinEvent,cancelRegistration,publishEvent,getEventAttendees,refresh};
 return <Context.Provider value={value}>{children}</Context.Provider>;
}
