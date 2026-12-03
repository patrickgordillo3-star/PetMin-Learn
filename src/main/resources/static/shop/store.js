const $=id=>document.getElementById(id),all=selector=>[...document.querySelectorAll(selector)];
const titles={inicio:'Tu próxima aventura empieza aquí',biblioteca:'Mi biblioteca',explorar:'Encuentra algo que te inspire',progreso:'Mira todo lo que has recorrido',cuenta:'Mi cuenta y conexión'};
let auth,firebaseAuth,config,packs=[],library=[],progress=null,course='',order=null,detailPack=null,busy=false,revision=0;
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
const price=pack=>new Intl.NumberFormat('es-PE',{style:'currency',currency:pack.currency}).format(pack.price);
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
 library=[];progress=null;order=null;detailPack=null;requests.clear();$('private-loading').hidden=true;
 $('checkout').close();$('pack-detail').close();$('library').replaceChildren();$('legacy-items').replaceChildren();$('used-history').replaceChildren();$('legacy-library').hidden=true;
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
  card.append(text('span',courseMark(name),'course-mark'),text('strong',name),text('p',`${count} ${count===1?'tema disponible':'temas disponibles'} →`));
  card.onclick=()=>{course=name;renderCourses();renderCatalog();view('explorar');};cards.append(card);
  const chip=text('button',name);chip.classList.toggle('active',course===name);chip.onclick=()=>{course=name;renderCourses();renderCatalog();};filters.append(chip);
 }
 if(!courses.length)cards.append(text('p','Todavía no hay cursos publicados. Vuelve a consultar el catálogo más tarde.','empty'));
}
function packCard(pack,ownedEntry){
 const article=text('article','',`pack-card ${courseStyle(pack.course)}`),cover=text('div','','pack-cover');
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
   const data=await Promise.all([api('/api/v1/mobile/library'),api('/api/v1/mobile/progress')]);if(current!==revision)return;
   library=data[0];progress=data[1];renderLibrary();renderProgress();renderCatalog();
  }
 }catch(e){if(current===revision){notice(e.message);$('retry').hidden=false;}}finally{if(current===revision)$('private-loading').hidden=true;}
}
async function openDetails(pack){
 detailPack=pack;$('detail-error').textContent='';$('detail-name').textContent=pack.name;$('detail-course').textContent=pack.course;$('detail-description').textContent=pack.description;$('detail-price').textContent=price(pack)+' · referencia de prueba';$('detail-subtopics').replaceChildren(text('li','Cargando subtemas…'));
 const owned=library.some(item=>item.pack.id===pack.id);$('detail-buy').textContent=owned?'Ya está en tu biblioteca':auth?.currentUser?'Añadir de prueba':'Conectar mi cuenta';$('detail-buy').disabled=owned;
 $('pack-detail').showModal();
 try{const data=await api('/api/v1/public/catalog/'+pack.id);if(detailPack?.id!==pack.id)return;$('detail-subtopics').replaceChildren();for(const [name,count] of Object.entries(data.subtopics))$('detail-subtopics').append(text('li',`${name} · ${count} preguntas`));}
 catch(e){$('detail-subtopics').replaceChildren(text('li','No se pudo cargar el detalle. Cierra y vuelve a intentarlo.'));}
}
async function buy(pack){
 if(!auth?.currentUser){$('pack-detail').close();view('cuenta');notice('Conecta tu cuenta de PetMin para añadir un tema a tu biblioteca.');return;}
 if(busy||!config.demoEnabled){if(!config.demoEnabled)notice('Las activaciones de prueba no están disponibles en este momento.');return;}
 busy=true;$('detail-buy').disabled=true;$('detail-error').textContent='';
 try{
  const key=auth.currentUser.uid+':'+pack.id;if(!requests.has(key))requests.set(key,crypto.randomUUID());
  order=await api('/api/v1/store/orders',{packageId:pack.id,requestId:requests.get(key)});
  $('pack-detail').close();$('order-detail').textContent=`${pack.name} · ${price(pack)} · 150 preguntas`;$('checkout').showModal();
 }catch(e){$('detail-error').textContent=e.message;}finally{busy=false;$('detail-buy').disabled=false;}
}
async function confirm(approved){
 if(!order||busy)return;busy=true;$('checkout-error').textContent='';$('approve').disabled=$('decline').disabled=true;
 try{
  const result=await api('/api/v1/store/orders/'+encodeURIComponent(order.id)+'/demo-confirm',{approved});
  requests.delete(auth.currentUser.uid+':'+order.packageId);$('checkout').close();order=null;
  notice(result.status==='APPROVED'?'El tema ya está en tu biblioteca. La activación fue simulada; no se cobró dinero.':'La simulación fue rechazada. El paquete no se añadió.',result.status==='APPROVED');
  await refresh();if(result.status==='APPROVED')view('biblioteca');
 }catch(e){$('checkout-error').textContent=e.message;}finally{busy=false;$('approve').disabled=$('decline').disabled=false;}
}
$('detail-buy').onclick=()=>detailPack&&buy(detailPack);$('close-detail').onclick=()=>$('pack-detail').close();$('close-checkout').onclick=()=>$('checkout').close();$('approve').onclick=()=>confirm(true);$('decline').onclick=()=>confirm(false);
$('search').oninput=renderCatalog;$('sort').onchange=renderCatalog;$('history-search').oninput=renderProgress;$('history-filter').onchange=renderProgress;$('retry').onclick=refresh;
$('shop-login').onsubmit=async event=>{event.preventDefault();if(busy||!auth)return;busy=true;const button=event.target.querySelector('button');button.disabled=true;$('login-error').textContent='';try{await firebaseAuth.signInWithEmailAndPassword(auth,$('email').value.trim(),$('password').value);}catch{$('login-error').textContent='No se pudo iniciar sesión. Revisa tus datos y tu conexión.';}finally{$('password').value='';busy=false;button.disabled=false;}};
$('logout').onclick=async()=>{if(busy||!auth)return;await firebaseAuth.signOut(auth);notice('Sesión cerrada.');view('inicio');};
view(location.hash.slice(1));renderAccount();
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
  firebaseAuth.onAuthStateChanged(auth,async()=>{revision++;clearPrivate();renderAccount();renderCatalog();await refresh();});
  loginButton.disabled=false;
 }else{
  $('login-error').textContent='El inicio de sesión no está habilitado en esta vista. El catálogo se puede explorar.';
 }
}catch(e){$('login-error').textContent='No se pudo preparar el inicio de sesión. Vuelve a cargar para intentarlo.';}
