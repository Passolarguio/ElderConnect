import {useEffect,useState} from 'react';
import {Link} from 'react-router-dom';
import {CalendarDays,UsersRound,ArrowLeft} from 'lucide-react';
import {useApp} from '../app/AppContext.jsx';
import {formatDate} from '../domain/recommendations.js';

/** Um evento por vez: evita sobrecarregar a interface de quem organiza atividades. */
export default function OrganizerAttendeesPage(){
 const {user,events,isDemo,getEventAttendees}=useApp();
 const mine=events.filter(e=>e.organizerId===user.id);
 const [selected,setSelected]=useState(null),[attendees,setAttendees]=useState([]);
 const [busy,setBusy]=useState(false),[error,setError]=useState('');
 const event=mine.find(e=>e.id===selected);
 useEffect(()=>{
  if(selected && !mine.some(e=>e.id===selected))setSelected(null);
 },[selected,events,user.id]);
 useEffect(()=>{
  if(!selected)return;
  let active=true;setBusy(true);setError('');setAttendees([]);
  getEventAttendees(selected).then(items=>{
   if(active)setAttendees(Array.isArray(items)?items:[]);
  }).catch(e=>{if(active)setError(e.message||'Não foi possível consultar inscrições.');})
    .finally(()=>{if(active)setBusy(false);});
  return ()=>{active=false;};
 },[selected]);
 return <div className="page-content">
  <Link className="back-link" to="/organizador"><ArrowLeft size={18}/> Voltar ao painel</Link>
  <div className="page-heading"><span className="section-eyebrow">ÁREA DO ORGANIZADOR</span>
  <h1>Participantes dos meus eventos</h1>
  <p>Escolha um evento para consultar quem confirmou a participação.</p></div>
  {mine.length===0?<div className="empty-announce"><span>📅</span><h3>Você ainda não publicou eventos</h3>
    <p>Crie sua primeira atividade para receber inscrições.</p>
    <Link to="/organizador/novo-evento" className="btn btn-primary">Publicar evento</Link></div>:
   <div className="form-panel">
    <label htmlFor="attendee-event" style={{fontWeight:700,display:'block',marginBottom:10}}>Selecione o evento</label>
    <select id="attendee-event" value={selected||''} onChange={e=>setSelected(e.target.value||null)}
      style={{width:'100%',padding:'14px',fontSize:16,borderRadius:10,border:'1px solid #ccd9ce'}}>
      <option value="">Escolha um evento...</option>
      {mine.map(e=><option key={e.id} value={e.id}>{e.title} — {formatDate(e.startsAt)} ({e.registeredCount||0} {(e.registeredCount||0)===1?'inscrição':'inscrições'})</option>)}
    </select>
    {event&&<div style={{marginTop:24}}>
      <h2 style={{display:'flex',gap:10,alignItems:'center'}}><UsersRound size={23}/>{attendees.length} {attendees.length===1?'pessoa inscrita':'pessoas inscritas'}</h2>
      {busy?<p>Consultando a lista de participantes...</p>:
       error?<p className="alert-error" role="alert">{error}</p>:
       attendees.length===0?<p>Este evento ainda nao tem participantes confirmados.</p>:
       <div className="my-events-table" aria-live="polite">{attendees.map((person,i)=><div key={person.userId} className="my-event-row">
        <div className="my-event-icon" aria-hidden="true">{i+1}</div>
        <div className="my-event-details"><strong>{person.name}</strong><span><CalendarDays size={14} style={{verticalAlign:'middle'}}/> Inscrição em {formatDate(person.registeredAt)}</span></div>
        <span className="status-tag">Confirmado</span>
       </div>)}</div>}
    </div>}
    {isDemo&&<p className="field-help" style={{marginTop:20}}>A lista de nomes estará disponível quando usar o modo API real.</p>}
   </div>}
 </div>;
}
