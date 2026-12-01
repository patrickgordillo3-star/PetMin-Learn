import { initializeApp } from 'https://www.gstatic.com/firebasejs/13.4.0/firebase-app.js';
import { getAuth, setPersistence, browserSessionPersistence, signInWithEmailAndPassword, onAuthStateChanged, signOut } from 'https://www.gstatic.com/firebasejs/13.4.0/firebase-auth.js';
const byId=id=>document.getElementById(id),message=text=>{byId('message').textContent=text;};
const node=(tag,text)=>{const element=document.createElement(tag);element.textContent=text;return element;};
let auth,config,order=null,busy=false,packs=[],owned=[];
async function api(path,body){
 const user=auth?.currentUser;
 async function request(force){const headers={};if(body)headers['Content-Type']='application/json';if(user)headers.Authorization='Bearer '+await user.getIdToken(force);return fetch(path,{method:body?'POST':'GET',headers,body:body?JSON.stringify(body):undefined,redirect:'error'});}
 let response=await request(false);if(response.status===401&&user)response=await request(true);
 const data=await response.json().catch(()=>({}));
 if(user&&auth?.currentUser?.uid!==user.uid)throw Error('La cuenta cambió. Vuelve a abrir tu biblioteca.');
 if(!response.ok)throw Error(data.detail||data.message||'No se pudo completar la solicitud.');return data;
}
function renderCatalog(){
 const container=byId('catalog');container.replaceChildren();const course=byId('course-filter').value;
 const filtered=packs.filter(p=>!course||(p.course||'Paquetes anteriores')===course);
 if(!filtered.length)container.append(node('p','Todavía no hay temas publicados para esta selección. El administrador puede prepararlos en el banco.'));
 for(const pack of filtered){
  const card=node('article','');card.className='editor-card';const tag=node('p',pack.course||'Paquete anterior');tag.className='market-tag';
  card.append(tag,node('h3',pack.name),node('p',pack.description),node('p',pack.questionCount+' preguntas · '+pack.currency+' '+pack.price+' · PRUEBA'));
  if(pack.topic)card.append(node('p','Tema: '+pack.topic));
  if(owned.some(p=>p.id===pack.id))card.append(node('strong','En tu biblioteca · compra de prueba'));
  else{const button=node('button','Comprar en modo de prueba');button.disabled=!config?.demoEnabled||!auth?.currentUser;
   button.onclick=async()=>{if(busy)return;busy=true;button.disabled=true;try{order=await api('/api/v1/store/orders',{packageId:pack.id,requestId:crypto.randomUUID()});byId('order-detail').textContent=pack.name+' · '+order.currency+' '+order.amount+' · SIN COBRO REAL';byId('checkout').showModal();}catch(e){message(e.message);}finally{busy=false;button.disabled=!config?.demoEnabled||!auth?.currentUser;}};card.append(button);
  }container.append(card);
 }
}
async function catalog(){
 packs=await api('/api/v1/public/catalog');owned=auth?.currentUser?await api('/api/v1/mobile/packages'):[];
 const filter=byId('course-filter'),selected=filter.value;filter.replaceChildren(new Option('Todos los cursos',''));
 for(const course of [...new Set(packs.map(p=>p.course||'Paquetes anteriores'))].sort((a,b)=>a.localeCompare(b,'es')))filter.append(new Option(course,course));
 if([...filter.options].some(o=>o.value===selected))filter.value=selected;
 renderCatalog();await progress();
}
async function progress(){
 byId('learning-progress').hidden=!auth?.currentUser;
 const history=byId('used-history');history.replaceChildren();if(!auth?.currentUser)return;
 const data=await api('/api/v1/mobile/progress');byId('free-remaining').textContent=data.freeRemaining+' / '+data.freeTotal;byId('all-remaining').textContent=data.available;byId('used-count').textContent=data.used;
 if(!data.history.length)history.append(node('p','Aún no has usado preguntas. Puedes empezar un reto en la app.'));
 for(const question of data.history){const item=node('article','');item.className='market-history-item';const status=node('small','Usada · '+question.topic+' · '+(question.correct?'Respuesta correcta':'Para reforzar'));status.className='market-used';item.append(status,node('p',question.prompt));history.append(item);}
}
async function confirm(approved){if(!order||busy)return;busy=true;byId('approve').disabled=byId('decline').disabled=true;try{const result=await api('/api/v1/store/orders/'+encodeURIComponent(order.id)+'/demo-confirm',{approved});byId('checkout').close();order=null;message(result.status==='APPROVED'?'Compra de prueba aprobada. El tema está disponible para la misma cuenta en la app. No se cobró dinero.':'Pago de prueba rechazado. El paquete no fue habilitado.');await catalog();}catch(e){message(e.message);}finally{busy=false;byId('approve').disabled=byId('decline').disabled=false;}}
byId('course-filter').onchange=renderCatalog;byId('approve').onclick=()=>confirm(true);byId('decline').onclick=()=>confirm(false);byId('close-checkout').onclick=()=>byId('checkout').close();
byId('shop-login').onsubmit=async event=>{event.preventDefault();if(busy||!auth)return;busy=true;const button=event.target.querySelector('button');button.disabled=true;try{await signInWithEmailAndPassword(auth,byId('email').value.trim(),byId('password').value);}catch{message('No se pudo iniciar sesión. Revisa tus datos y la conexión.');}finally{byId('password').value='';busy=false;button.disabled=false;}};
byId('logout').onclick=async()=>{await signOut(auth);byId('checkout').close();order=null;};
try{
 config=await api('/api/v1/public/config');await catalog();
 if(!config.apiKey){message('El catálogo está disponible. Falta configurar Firebase en este servidor para iniciar sesión.');byId('shop-login').querySelector('button').disabled=true;}
 else{auth=getAuth(initializeApp({apiKey:config.apiKey,projectId:config.projectId,authDomain:config.authDomain}));await setPersistence(auth,browserSessionPersistence);onAuthStateChanged(auth,async user=>{byId('login-panel').hidden=!!user;byId('logout').hidden=!user;byId('account').textContent=user?user.email:'';if(!user){byId('checkout').close();order=null;}try{await catalog();}catch(e){message(e.message);}});}
}catch(e){message(e.message);byId('catalog').replaceChildren(node('p','No se pudo cargar la tienda. Recarga la página para volver a intentarlo.'));}
