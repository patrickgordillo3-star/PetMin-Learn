const $=id=>document.getElementById(id),all=selector=>[...document.querySelectorAll(selector)];
const titles={inicio:'Tu próxima aventura empieza aquí',biblioteca:'Mi biblioteca',explorar:'Encuentra algo que te inspire',progreso:'Mira todo lo que has recorrido',cuenta:'Mi cuenta y conexión'};
let auth,firebaseAuth,config,packs=[],library=[],demoOrders=[],progress=null,course='',detailPack=null,busy=false,revision=0;
let mpOrder=null,mpChecking=false,mpTimer=null;
const requests=new Map();
const text=(tag,value,className)=>{const e=document.createElement(tag);e.textContent=value;if(className)e.className=className;return e;};
const normalized=value=>String(value||'').normalize('NFD').replace(/[\u0300-\u036f]/g,'').toLowerCase();
function courseStyle(value){
 const name=normalized(value);
 if(name.includes('mascotas'))return 'pets';
 if(name.includes('matematico'))return 'math';
 if(name.includes('verbal'))return 'verbal';
 return 'english';
}
const courseMark=value=>({math:'123',verbal:'Aa',pets:'🐾',english:'EN'})[courseStyle(value)];
const courseCover=value=>({math:'/shop/themes/matematicas.png',verbal:'/shop/themes/comunicacion.png',english:'/shop/themes/ingles-basico.png',pets:'/shop/themes/cuidado-mascotas.png'})[courseStyle(value)]||'';
const price=pack=>new Intl.NumberFormat('es-PE',{style:'currency',currency:pack.currency}).format(pack.price);
function initPromoCarousel(){
 const root=document.querySelector('[data-promo-carousel]');if(!root)return;
 const slides=[...root.querySelectorAll('.promo-slide')],dots=[...root.querySelectorAll('[data-promo-to]')],reduceMotion=window.matchMedia('(prefers-reduced-motion: reduce)');
 let index=0,timer=0,paused=false;
 const show=next=>{index=(next+slides.length)%slides.length;slides.forEach((slide,i)=>{const active=i===index;slide.classList.toggle('is-active',active);slide.setAttribute('aria-hidden',String(!active));});dots.forEach((dot,i)=>{const active=i===index;dot.classList.toggle('is-active',active);if(active)dot.setAttribute('aria-current','true');else dot.removeAttribute('aria-current');});};
 const stop=()=>{window.clearInterval(timer);timer=0;};
 const start=()=>{stop();if(!paused&&!document.hidden&&!reduceMotion.matches)timer=window.setInterval(()=>show(index+1),5000);};
 root.querySelector('[data-promo-prev]').addEventListener('click',()=>{show(index-1);start();});
 root.querySelector('[data-promo-next]').addEventListener('click',()=>{show(index+1);start();});
 dots.forEach((dot,i)=>dot.addEventListener('click',()=>{show(i);start();}));
 root.addEventListener('pointerenter',()=>{paused=true;stop();});root.addEventListener('pointerleave',()=>{paused=false;start();});
 root.addEventListener('focusin',()=>{paused=true;stop();});root.addEventListener('focusout',event=>{if(!root.contains(event.relatedTarget)){paused=false;start();}});
 document.addEventListener('visibilitychange',start);reduceMotion.addEventListener?.('change',start);start();
}
function notice(value,success=false){$('message').textContent=value;$('message').hidden=!value;$('message').classList.toggle('success',success);}
function view(name){
 if(!titles[name])name='inicio';
 all('[data-panel]').forEach(e=>e.hidden=e.dataset.panel!==name);
 all('.main-nav [data-view]').forEach(e=>{const selected=e.dataset.view===name;e.classList.toggle('active',selected);if(selected)e.setAttribute('aria-current','page');else e.removeAttribute('aria-current');});
 $('page-title').textContent=titles[name];history.replaceState(null,'','#'+name);window.scrollTo({top:0,behavior:'auto'});
}
all('[data-view]').forEach(e=>e.addEventListener('click',event=>{event.preventDefault();view(e.dataset.view);}));
async function api(path,body){
 const user=auth?.currentUser;
 async function send(force){const headers={};if(body)headers['Content-Type']='application/json';if(user)headers.Authorization='Bearer '+await user.getIdToken(force);return fetch(path,{method:body?'POST':'GET',headers,body:body?JSON.stringify(body):undefined,redirect:'error',cache:'no-store'});}
 let response=await send(false);if(response.status===401&&user)response=await send(true);
 const data=await response.json().catch(()=>({}));
 if(user&&auth?.currentUser?.uid!==user.uid)throw Error('La cuenta cambió. Vuelve a cargar tu biblioteca.');
 if(!response.ok)throw Error(data.detail||data.message||'No se pudo completar la solicitud. Vuelve a intentarlo.');return data;
}
function clearPrivate(){
 mpOrder=null;clearTimeout(mpTimer);$('mp-checkout').close();
 library=[];demoOrders=[];progress=null;detailPack=null;requests.clear();$('private-loading').hidden=true;
 $('pack-detail').close();$('library').replaceChildren();$('legacy-items').replaceChildren();$('used-history').replaceChildren();$('legacy-library').hidden=true;
 renderDemoOrders();
 $('home-stats').hidden=true;$('progress-content').hidden=true;
 for(const id of ['free-remaining','all-remaining','used-count','progress-used'])$(id).textContent='—';
}
function renderAccount(){
 const user=auth?.currentUser;$('account-button').setAttribute('aria-label',user?'Mi cuenta':'Conectar mi cuenta');$('login-panel').hidden=!!user;$('signed-panel').hidden=!user;
 $('account-label').textContent=user?(user.displayName||user.email||'Mi cuenta'):'Conectar mi cuenta';$('account').textContent=user?.email||'';
 all('.signin-required').forEach(e=>e.hidden=!!user);
}
function renderCourses(){
 const courses=[...new Set(packs.map(p=>p.course))].sort((a,b)=>a.localeCompare(b,'es'));
 const cards=$('course-cards'),filters=$('course-filters');cards.replaceChildren();filters.replaceChildren();
 const every=text('button','Todos los cursos');every.classList.toggle('active',!course);every.onclick=()=>{course='';renderCourses();renderCatalog();};filters.append(every);
 for(const name of courses){
  const count=packs.filter(p=>p.course===name).length,card=text('button','',`course-card ${courseStyle(name)}`);
  const image=courseCover(name);if(image){card.classList.add('has-course-image');const img=document.createElement('img');img.src=image;img.alt='';img.setAttribute('aria-hidden','true');img.loading='lazy';img.className='course-card-image';card.append(img);}
  card.append(text('span',courseMark(name),'course-mark'),text('strong',name),text('p',`${count} ${count===1?'tema disponible':'temas disponibles'} →`));
  card.onclick=()=>{course=name;renderCourses();renderCatalog();view('explorar');};cards.append(card);
  const chip=text('button',name);chip.classList.toggle('active',course===name);chip.onclick=()=>{course=name;renderCourses();renderCatalog();};filters.append(chip);
 }
 if(!courses.length)cards.append(text('p','Todavía no hay cursos publicados. Vuelve a consultar el catálogo más tarde.','empty'));
}
function packCard(pack,ownedEntry){
 const article=text('article','',`pack-card ${courseStyle(pack.course)}`),cover=text('div','','pack-cover');
 const image=courseCover(pack.course);if(image){cover.classList.add('has-cover-image');const img=document.createElement('img');img.src=image;img.alt='';img.setAttribute('aria-hidden','true');img.loading='lazy';img.className='pack-cover-image';cover.append(img);}
 cover.append(text('span',courseMark(pack.course),'cover-symbol'),text('span',pack.questionCount+' preguntas','cover-tag'));article.append(cover);
 const body=text('div','','pack-body');body.append(text('span',pack.course||'Historial de prueba','eyebrow'),text('h3',pack.name));
 const meta=text('div','','pack-meta');meta.append(text('span','4 alternativas'),text('span','1 respuesta correcta'));body.append(meta);
 if(ownedEntry){
  const status=text('div',`${ownedEntry.remaining} sin usar · ${ownedEntry.used} usadas`,'library-progress');const bar=document.createElement('progress');bar.max=pack.questionCount;bar.value=ownedEntry.used;bar.setAttribute('aria-label',`Preguntas usadas de ${pack.name}`);status.append(bar);body.append(status);
  body.append(text('span',ownedEntry.remaining?'Disponible para tus próximos retos':'Sin preguntas nuevas','owned-tag'));
 }else body.append(text('p','Practica paso a paso con sus subtemas. Cada pregunta incluye una explicación.'));
 const actions=text('div','','pack-actions');
 if(ownedEntry){const button=text('button','Continuar en PetMin','button secondary');button.onclick=()=>notice('Abre PetMin con este mismo correo y entra a Juego para continuar con tus preguntas disponibles.',true);actions.append(button);}
 else{const value=text('span',price(pack),'pack-price');value.append(text('small','Referencia de prueba'));actions.append(value);const details=text('button','Ver tema','button secondary');details.onclick=()=>openDetails(pack);actions.append(details);}
 body.append(actions);article.append(body);return article;
}
function renderCatalog(){
 const search=normalized($('search').value),direction=$('sort').value==='desc'?-1:1;
 const selected=packs.filter(p=>(!course||p.course===course)&&normalized(p.name+' '+p.topic+' '+p.course).includes(search)).sort((a,b)=>direction*a.name.localeCompare(b.name,'es'));
 $('catalog-count').textContent=selected.length+' '+(selected.length===1?'tema':'temas');const container=$('catalog');container.replaceChildren();
 for(const pack of selected){const owned=library.find(item=>item.pack.id===pack.id);container.append(packCard(pack,owned));}
 if(!selected.length)container.append(text('p',packs.length?'No encontramos temas con esa búsqueda. Prueba con otro nombre o curso.':'Estamos preparando los próximos temas. Vuelve a consultar este espacio.','empty'));
}
function renderLibrary(){
 const current=$('library'),legacy=$('legacy-items');current.replaceChildren();legacy.replaceChildren();
 for(const item of library)(item.pack.questionCount===150?current:legacy).append(packCard(item.pack,item));
 $('legacy-library').hidden=!library.some(item=>item.pack.questionCount!==150);
 if(auth?.currentUser&&!library.some(item=>item.pack.questionCount===150))current.append(text('p','Tu biblioteca todavía no tiene temas de 150 preguntas. Puedes empezar con tus 45 gratuitas en la app o explorar un nuevo tema.','empty'));
}
function hasPendingOrder(packId){
 return demoOrders.some(item=>item.packageId===packId&&item.status==='PENDING');
}
function renderDemoOrders(){
 const panel=$('demo-orders-panel'),list=$('demo-order-list');
 panel.hidden=!config?.demoEnabled||!auth?.currentUser;
 list.replaceChildren();
 if(panel.hidden)return;
 const labels={PENDING:'Pendiente de revisión',APPROVED:'Aprobada',DECLINED:'Rechazada'};
 for(const item of demoOrders){
  const pack=packs.find(pack=>pack.id===item.packageId),row=text('li','','history-item');
  row.append(text('strong',pack?.name??'Paquete '+item.packageId),text('p',labels[item.status]??item.status),text('small','Referencia '+item.id,'muted'));
  list.append(row);
 }
 if(!demoOrders.length)list.append(text('li','Todavía no tienes solicitudes de prueba.','empty'));
}
function renderProgress(){
 $('home-stats').hidden=!progress;$('progress-content').hidden=!progress;if(!progress)return;
 $('free-remaining').textContent=progress.freeRemaining;$('all-remaining').textContent=progress.available;$('used-count').textContent=progress.used;$('progress-used').textContent=progress.used;
 const search=normalized($('history-search').value),filter=$('history-filter').value,container=$('used-history');container.replaceChildren();
 const selected=progress.history.filter(q=>normalized(q.prompt+' '+q.topic).includes(search)&&(filter==='all'||(filter==='correct'?q.correct:!q.correct)));
 for(const item of selected){
  const card=text('details','','history-item'),summary=document.createElement('summary');summary.append(text('span',item.correct?'Usada · Correcta':'Usada · Para reforzar',`history-status ${item.correct?'':'review'}`),text('span',item.topic));
  card.append(summary,text('p',item.prompt));container.append(card);
 }
 if(!selected.length)container.append(text('p',progress.used?'No hay respuestas recientes que coincidan con este filtro.':'Tu historia de aprendizaje empieza con tu primer reto en PetMin.','empty'));
}
async function refresh(){
 const current=++revision;$('retry').hidden=true;
 try{
  const catalog=await api('/api/v1/public/catalog');if(current!==revision)return;
  packs=catalog;renderCourses();renderCatalog();
  if(auth?.currentUser){
   $('private-loading').hidden=false;
   const data=await Promise.all([api('/api/v1/mobile/library'),api('/api/v1/mobile/progress'),config.demoEnabled?api('/api/v1/store/orders'):[]]);if(current!==revision)return;
   [library,progress,demoOrders]=data;renderLibrary();renderDemoOrders();renderProgress();renderCatalog();
  }
 }catch(e){if(current===revision){notice(e.message);$('retry').hidden=false;}}finally{if(current===revision)$('private-loading').hidden=true;}
}
async function openDetails(pack){
 detailPack=pack;$('detail-error').textContent='';$('detail-name').textContent=pack.name;$('detail-course').textContent=pack.course;$('detail-description').textContent=pack.description;$('detail-price').textContent=price(pack)+' · referencia de prueba';$('detail-subtopics').replaceChildren(text('li','Cargando subtemas…'));
 const owned=library.some(item=>item.pack.id===pack.id),pending=hasPendingOrder(pack.id);
 $('detail-buy').textContent=buyLabel(owned,pending);
 $('detail-buy').disabled=owned||pending;
 $('demo-detail').hidden=!config?.demoEnabled;
 $('pack-detail').showModal();
 try{const data=await api('/api/v1/public/catalog/'+pack.id);if(detailPack?.id!==pack.id)return;$('detail-subtopics').replaceChildren();for(const [name,count] of Object.entries(data.subtopics))$('detail-subtopics').append(text('li',`${name} · ${count} preguntas`));}
 catch(e){$('detail-subtopics').replaceChildren(text('li','No se pudo cargar el detalle. Cierra y vuelve a intentarlo.'));}
}
function buyLabel(owned,pending){
 if(owned)return 'Ya está en tu biblioteca';
 if(pending)return 'Pendiente de revisión';
 if(!auth?.currentUser)return 'Conectar mi cuenta';
 return config?.mercadoPagoTestEnabled?'Pagar con Mercado Pago':'Solicitar compra de prueba';
}
async function buy(pack){
 if(!auth?.currentUser){$('pack-detail').close();view('cuenta');notice('Conecta tu cuenta de PetMin para añadir un tema a tu biblioteca.');return;}
 if(config.mercadoPagoTestEnabled){await startMercadoPago(pack);return;}
 if(busy||hasPendingOrder(pack.id))return;
 if(!config.demoEnabled){$('detail-error').textContent='Las activaciones de prueba no están disponibles en este momento.';return;}
 busy=true;$('detail-buy').disabled=true;$('detail-error').textContent='';
 try{
  const key=auth.currentUser.uid+':'+pack.id;if(!requests.has(key))requests.set(key,crypto.randomUUID());
  await api('/api/v1/store/orders',{packageId:pack.id,requestId:requests.get(key)});
  requests.delete(key);
  $('pack-detail').close();view('biblioteca');
  notice('Solicitud de prueba enviada. El paquete aparecerá cuando administración la apruebe.',true);
  await refresh();
 }catch(e){$('detail-error').textContent=e.message;}finally{busy=false;$('detail-buy').disabled=hasPendingOrder(pack.id);}
}
const mpStorageKey=uid=>'petmin.mp-order.'+uid;
async function startMercadoPago(pack){
 if(busy)return;
 busy=true;$('detail-buy').disabled=true;$('detail-error').textContent='';
 try{
  const uid=auth.currentUser.uid,key=uid+':'+pack.id;
  if(!requests.has(key))requests.set(key,crypto.randomUUID());
  const result=await api('/api/v1/store/mercadopago/orders',{packageId:pack.id,requestId:requests.get(key)});
  if(result.status!=='PENDING'){
   requests.delete(key);
   if(result.status==='APPROVED'){ $('pack-detail').close();await refresh();view('biblioteca'); }
   else $('detail-error').textContent='La orden anterior terminó. Vuelve a intentar el pago.';
   return;
  }
  $('pack-detail').close();
  openMercadoPago(result.id,pack.name,result.checkoutUrl);
 }catch(e){$('detail-error').textContent=e.message;}
 finally{busy=false;$('detail-buy').disabled=false;}
}
function openMercadoPago(id,title,url){
 if(!auth?.currentUser)return;
 mpOrder={id,uid:auth.currentUser.uid};
 sessionStorage.setItem(mpStorageKey(mpOrder.uid),id);
 $('mp-title').textContent=title||'Tu pago de prueba';
 $('mp-status').textContent='Esperando confirmación del pago.';
 $('mp-copy-status').textContent='';
 $('mp-guest-email').textContent='test_payer_'+Number.parseInt(id.slice(0,8),16)+'@testuser.com';
 setMercadoPagoLink(url);
 if(!$('mp-checkout').open)$('mp-checkout').showModal();
 void checkMercadoPago();
}
function setMercadoPagoLink(url){
 const link=$('mp-pay-link');
 if(url)link.href=url;
 else link.removeAttribute('href');
 $('mp-pay-url').value=url||'';
 $('mp-link-details').hidden=!url;
 $('mp-copy-link').hidden=!url;
}
$('mp-copy-link').onclick=async()=>{
 const input=$('mp-pay-url');
 if(!input.value)return;
 try{
  await navigator.clipboard.writeText(input.value);
  $('mp-copy-status').textContent='Enlace copiado. Pégalo en una ventana de incógnito.';
 }catch(e){
  $('mp-link-details').open=true;
  input.focus();input.select();
  $('mp-copy-status').textContent='Copia el enlace seleccionado y pégalo en una ventana de incógnito.';
 }
};
async function checkMercadoPago(){
 const pending=mpOrder;
 if(!pending||!$('mp-checkout').open||mpChecking||auth?.currentUser?.uid!==pending.uid)return;
 clearTimeout(mpTimer);mpChecking=true;$('mp-refresh').disabled=true;
 try{
  const result=await api('/api/v1/store/mercadopago/orders/'+encodeURIComponent(pending.id)+'/refresh',{});
  if(mpOrder!==pending)return;
  setMercadoPagoLink(result.checkoutUrl);
  if(result.status==='PENDING'){
   $('mp-status').textContent='Pago pendiente. Al confirmarse, el paquete aparecerá en tu biblioteca.';
   return;
  }
  sessionStorage.removeItem(mpStorageKey(pending.uid));requests.delete(pending.uid+':'+result.packageId);
  mpOrder=null;$('mp-copy-status').textContent='';
  if(result.status==='APPROVED'){
   $('mp-checkout').close();await refresh();view('biblioteca');
   notice('Pago de prueba confirmado. El paquete ya está en tu biblioteca.',true);
  }else $('mp-status').textContent='Esta orden terminó sin habilitar el paquete. Puedes iniciar otra desde el catálogo.';
 }catch(e){if(mpOrder===pending)$('mp-status').textContent=e.message;}
 finally{
  mpChecking=false;$('mp-refresh').disabled=!mpOrder;
  if(mpOrder&&$('mp-checkout').open)mpTimer=setTimeout(checkMercadoPago,8000);
 }
}
$('mp-refresh').onclick=checkMercadoPago;
$('mp-close').onclick=()=>$('mp-checkout').close();
$('mp-checkout').addEventListener('close',()=>clearTimeout(mpTimer));
window.addEventListener('focus',()=>{
 if(mpOrder&&$('mp-checkout').open){void checkMercadoPago();return;}
 if(config?.demoEnabled&&auth?.currentUser&&demoOrders.some(item=>item.status==='PENDING'))void refresh();
});
$('demo-order-refresh').onclick=refresh;
$('detail-buy').onclick=()=>detailPack&&buy(detailPack);$('close-detail').onclick=()=>$('pack-detail').close();
$('search').oninput=renderCatalog;$('sort').onchange=renderCatalog;$('history-search').oninput=renderProgress;$('history-filter').onchange=renderProgress;$('retry').onclick=refresh;
function firebaseLoginMessage(code){
 switch(code){
  case 'auth/invalid-credential': case 'auth/wrong-password': case 'auth/user-not-found':
   return 'El correo o la contraseña no coinciden con una cuenta de PetMin.';
  case 'auth/user-disabled': return 'Esta cuenta está deshabilitada.';
  case 'auth/too-many-requests': return 'Firebase pausó temporalmente los intentos. Inténtalo más tarde.';
  case 'auth/network-request-failed': return 'No se pudo conectar con Firebase. Comprueba tu conexión.';
  case 'auth/invalid-api-key': case 'auth/app-not-authorized': case 'auth/unauthorized-domain':
   return 'Firebase no autorizó el acceso desde esta tienda. Revisa la configuración web del proyecto.';
  case 'auth/operation-not-allowed': return 'El acceso con correo y contraseña está desactivado en Firebase.';
  default: return 'No se pudo iniciar sesión. Vuelve a intentarlo.';
 }
}
$('shop-login').onsubmit=async event=>{event.preventDefault();if(busy||!auth)return;busy=true;const button=event.target.querySelector('button');button.disabled=true;$('login-error').textContent='';try{await firebaseAuth.signInWithEmailAndPassword(auth,$('email').value.trim(),$('password').value);}catch(e){$('login-error').textContent=firebaseLoginMessage(e.code);}finally{$('password').value='';busy=false;button.disabled=false;}};
$('logout').onclick=async()=>{if(busy||!auth)return;await firebaseAuth.signOut(auth);notice('Sesión cerrada.');view('inicio');};
view(location.hash.slice(1));renderAccount();
initPromoCarousel();
const loginButton=$('shop-login').querySelector('button');
loginButton.disabled=true;
void refresh();
try{
 config=await api('/api/v1/public/config');
 if(config.apiKey){
  const [{initializeApp},authModule]=await Promise.all([
   import('https://www.gstatic.com/firebasejs/13.4.0/firebase-app.js'),
   import('https://www.gstatic.com/firebasejs/13.4.0/firebase-auth.js')
  ]);
  firebaseAuth=authModule;
  auth=firebaseAuth.getAuth(initializeApp({apiKey:config.apiKey,projectId:config.projectId,authDomain:config.authDomain}));
  await firebaseAuth.setPersistence(auth,firebaseAuth.browserSessionPersistence);
  firebaseAuth.onAuthStateChanged(auth,async user=>{
   revision++;clearPrivate();renderAccount();renderCatalog();await refresh();
   const saved=user&&config.mercadoPagoTestEnabled?sessionStorage.getItem(mpStorageKey(user.uid)):null;
   if(saved&&auth.currentUser?.uid===user.uid)openMercadoPago(saved);
  });
  loginButton.disabled=false;
 }else{
  $('login-error').textContent='El inicio de sesión no está habilitado en esta vista. El catálogo se puede explorar.';
 }
}catch(e){$('login-error').textContent='No se pudo preparar el inicio de sesión. Vuelve a cargar para intentarlo.';}
