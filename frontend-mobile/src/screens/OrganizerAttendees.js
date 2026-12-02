import React,{useEffect,useState} from 'react';
import {ActivityIndicator,Pressable,StyleSheet,Text,View} from 'react-native';
import {Screen,Button} from '../components/Ui';
import {useApp} from '../context/AppContext';
import {formatDate} from '../domain/recommendations';
import {colors} from '../theme';

/** Consulta por evento: evita listas grandes e apresenta somente inscricoes ativas. */
export default function OrganizerAttendees({navigation}) {
 const {user,events,getEventAttendees,isDemo}=useApp();
 const mine=events.filter(event=>event.organizerId===user.id);
 const [selected,setSelected]=useState(null);
 const [people,setPeople]=useState([]);
 const [loading,setLoading]=useState(false);
 const [error,setError]=useState('');
 const event=mine.find(item=>item.id===selected);

 async function load(id){
  setSelected(id);setLoading(true);setError('');setPeople([]);
  try {const result=await getEventAttendees(id);setPeople(Array.isArray(result)?result:[]);}
  catch(e){setError(e.message||'Nao foi possivel carregar os participantes.');}
  finally{setLoading(false);}
 }
 useEffect(()=>{if(selected&&!mine.some(item=>item.id===selected))setSelected(null);},[events,user.id]);
 return <Screen><View style={styles.wrap}>
  <Pressable onPress={()=>navigation.goBack()} accessibilityRole="button"><Text style={styles.back}>‹ Voltar ao painel</Text></Pressable>
  <Text style={styles.overline}>ÁREA DO ORGANIZADOR</Text>
  <Text style={styles.title}>Participantes dos meus eventos</Text>
  <Text style={styles.subtitle}>Escolha um evento para ver quem confirmou presença.</Text>
  {mine.length===0?<View style={styles.panel}><Text style={styles.subtitle}>Você ainda não publicou eventos.</Text></View>:
   <View style={styles.panel}>
    <Text style={styles.heading}>Selecione um evento</Text>
    {mine.map(item=><Pressable key={item.id} accessibilityRole="button"
      onPress={()=>load(item.id)} style={[styles.event,selected===item.id&&styles.selected]}>
      <Text style={styles.eventTitle}>{item.title}</Text>
      <Text style={styles.meta}>{formatDate(item.startsAt)} · {item.registeredCount||0} {Number(item.registeredCount)===1?'inscrito':'inscritos'}</Text>
    </Pressable>)}
    {event&&<View style={styles.attendees}>
      <Text style={styles.heading}>{people.length} {people.length===1?'pessoa inscrita':'pessoas inscritas'}</Text>
      {loading?<ActivityIndicator size="large" color={colors.green}/>:
       error?<Text style={styles.error}>{error}</Text>:
       people.length===0?<Text style={styles.subtitle}>Ainda não há participantes confirmados neste evento.</Text>:
       people.map((person,index)=><View key={person.userId} style={styles.person}>
         <Text style={styles.number}>{index+1}</Text>
         <View style={{flex:1}}><Text style={styles.name}>{person.name}</Text>
         <Text style={styles.meta}>Inscrição em {formatDate(person.registeredAt)}</Text></View>
         <Text style={styles.confirm}>Confirmado</Text>
       </View>)}
      {!loading&&!isDemo&&<Button secondary onPress={()=>load(event.id)}>Atualizar lista</Button>}
    </View>}
    {isDemo&&<Text style={styles.subtitle}>A lista de nomes está disponível no modo API real.</Text>}
   </View>}
 </View></Screen>;
}
const styles=StyleSheet.create({wrap:{padding:21},back:{color:colors.green,fontSize:15,fontWeight:'800',marginTop:10,marginBottom:25},
 overline:{fontSize:11,color:colors.green,letterSpacing:1.2,fontWeight:'900'},title:{fontSize:29,fontWeight:'900',color:colors.text,marginTop:8},
 subtitle:{fontSize:14,color:colors.muted,lineHeight:22,marginTop:11,marginBottom:13},panel:{backgroundColor:'#fff',borderWidth:1,borderColor:colors.border,padding:16,borderRadius:17,marginTop:18},
 heading:{fontSize:18,fontWeight:'900',color:colors.forest,marginBottom:13},event:{padding:15,borderWidth:1.5,borderColor:colors.border,borderRadius:13,marginBottom:9},
 selected:{borderColor:colors.green,backgroundColor:'#eff8f1'},eventTitle:{fontSize:15,fontWeight:'900',color:colors.text},meta:{fontSize:12,color:colors.muted,marginTop:6},
 attendees:{borderTopWidth:1,borderTopColor:colors.border,marginTop:19,paddingTop:17,gap:10},person:{flexDirection:'row',gap:10,alignItems:'center',paddingVertical:12,borderBottomWidth:1,borderBottomColor:'#ecf1ed'},
 number:{fontSize:18,fontWeight:'900',color:colors.forest,backgroundColor:'#e4f4e9',padding:13,borderRadius:9},name:{fontSize:15,fontWeight:'900',color:colors.text},
 confirm:{fontSize:11,color:colors.green,fontWeight:'800'},error:{fontSize:14,color:colors.danger,marginBottom:12}});
