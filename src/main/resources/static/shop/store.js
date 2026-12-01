import { initializeApp } from 'https://www.gstatic.com/firebasejs/13.4.0/firebase-app.js';
import { getAuth, setPersistence, browserSessionPersistence, signInWithEmailAndPassword, onAuthStateChanged, signOut } from 'https://www.gstatic.com/firebasejs/13.4.0/firebase-auth.js';
const byId=id=>document.getElementById(id), message=text=>{byId('message').textContent=text;};
let auth, config, order=null, busy=false;
const node=(tag,text)=>{const element=document.createElement(tag);element.textContent=text;return element;};
async function api(path,body){
 const headers={};if(body)headers['Content-Type']='application/json';
 if(auth?.currentUser)headers.Authorization='Bearer '+await auth.currentUser.getIdToken();
 const response=await fetch(path,{method:body?'POST':'GET',headers,body:body?JSON.stringify(body):undefined,redirect:'error'});
 const data=await response.json().catch(()=>({}));
 if(!response.ok)throw Error(data.detail||data.message||'No se pudo completar la solicitud.');
 return data;
}
async function catalog(){
 const packs=await api('/api/v1/public/catalog');
 const owned=auth?.currentUser?await api('/api/v1/mobile/packages'):[];
 const container=byId('catalog');container.replaceChildren();
 if(!packs.length)container.append(node('p','Todavía no hay paquetes publicados. El administrador debe crear uno con preguntas del banco.'));
 for(const pack of packs){
  const card=node('article','');card.className='editor-card';card.append(node('h2',pack.name),node('p',pack.description),node('p',pack.questionCount+' preguntas · '+pack.currency+' '+pack.price+' · PRUEBA'));
  if(owned.some(p=>p.id===pack.id))card.append(node('strong','Habilitado para tu cuenta · compra simulada'));
  else{
   const button=node('button','Comprar en modo de prueba');button.disabled=!config.demoEnabled||!auth?.currentUser;
   button.onclick=async()=>{if(busy)return;busy=true;button.disabled=true;try{
    order=await api('/api/v1/store/orders',{packageId:pack.id,requestId:crypto.randomUUID()});
    byId('order-detail').textContent=pack.name+' · '+order.currency+' '+order.amount+' · SIN COBRO REAL';
    byId('checkout').showModal();
   }catch(e){message(e.message);}finally{busy=false;button.disabled=!config.demoEnabled||!auth?.currentUser;}};
   card.append(button);
  }container.append(card);
 }
}
async function confirm(approved){
 if(!order||busy)return;busy=true;byId('approve').disabled=byId('decline').disabled=true;
 try{
  const result=await api('/api/v1/store/orders/'+encodeURIComponent(order.id)+'/demo-confirm',{approved});
  byId('checkout').close();order=null;
  message(result.status==='APPROVED'?'Compra de prueba aprobada. Ya puedes volver al juego en la app. No se cobró dinero.':'Pago de prueba rechazado. El paquete no fue habilitado.');
  await catalog();
 }catch(e){message(e.message);}finally{busy=false;byId('approve').disabled=byId('decline').disabled=false;}
}
byId('approve').onclick=()=>confirm(true);byId('decline').onclick=()=>confirm(false);
byId('close-checkout').onclick=()=>byId('checkout').close();
byId('shop-login').onsubmit=async event=>{
 event.preventDefault();if(busy||!auth)return;busy=true;const button=event.target.querySelector('button');button.disabled=true;
 try{await signInWithEmailAndPassword(auth,byId('email').value.trim(),byId('password').value);}
 catch{message('No se pudo iniciar sesión. Revisa tus datos y la conexión.');}
 finally{byId('password').value='';busy=false;button.disabled=false;}
};
byId('logout').onclick=async()=>{await signOut(auth);byId('checkout').close();order=null;};
try{
 config=await api('/api/v1/public/config');
 if(!config.apiKey)throw Error('Falta la configuración pública de Firebase en el servidor. Consulta la guía de integración.');
 auth=getAuth(initializeApp({apiKey:config.apiKey,projectId:config.projectId,authDomain:config.authDomain}));
 await setPersistence(auth,browserSessionPersistence);
 onAuthStateChanged(auth,async user=>{
  byId('login-panel').hidden=!!user;byId('logout').hidden=!user;byId('account').textContent=user?user.email:'';
  try{await catalog();}catch(e){message(e.message);}
 });
 if(!config.demoEnabled)message('El checkout de prueba está deshabilitado. No hay una pasarela real configurada.');
}catch(e){message(e.message);byId('catalog').replaceChildren(node('p','La tienda no está disponible.'));}
