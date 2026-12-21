import { initializeApp } from "https://www.gstatic.com/firebasejs/11.6.0/firebase-app.js";
import { getAuth, onAuthStateChanged, signInWithEmailAndPassword, createUserWithEmailAndPassword, GoogleAuthProvider, signInWithPopup, signOut } from "https://www.gstatic.com/firebasejs/11.6.0/firebase-auth.js";
import { getFirestore, collection, getDocs, addDoc, serverTimestamp, query, orderBy } from "https://www.gstatic.com/firebasejs/11.6.0/firebase-firestore.js";
import { firebaseConfig } from "./firebase-config.js";

const demoShows=[
 {title:"Raat Ke Raaz",meta:"Romance / Suspense • Demo",tag:"LATEST"},
 {title:"Dil Ki Dastaan",meta:"Season 1 • Demo episodes",tag:"SISO ORIGINAL"},
 {title:"Ishq Ka Safar",meta:"Romance • Short Series",tag:"TRENDING"},
 {title:"Aakhri Mulakaat",meta:"Drama • Demo",tag:"NEW"},
 {title:"Khamoshiyan",meta:"Mystery • Demo",tag:"POPULAR"},
 {title:"Doosri Duniya",meta:"Romance • Demo",tag:"NEW"}
];
let app,auth,db,allShows=demoShows;
const saved=JSON.parse(localStorage.getItem("sisoList")||"[]");
const progress=JSON.parse(localStorage.getItem("sisoProgress")||"[]");
const toast=(m)=>{let t=document.getElementById("toast");t.textContent=m;t.classList.add("show");setTimeout(()=>t.classList.remove("show"),2600)};
function card(s){return `<article class="card" data-title="${safe(s.title)}"><div class="poster" ${s.posterUrl?`style="background-image:linear-gradient(0deg,#111,transparent),url('${safe(s.posterUrl)}');background-size:cover;background-position:center"`:''}><span class="poster-title">${safe(s.title)}</span></div><div class="card-name">${safe(s.title)}</div><div class="card-meta">${safe(s.meta||s.description||'Siso TV Series')}</div></article>`}
function safe(v=''){return String(v).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));}
function fill(id,items){let el=document.getElementById(id);el.innerHTML=items.map(card).join('');el.querySelectorAll('.card').forEach(c=>c.addEventListener('click',()=>openPlayer(c.dataset.title)));}
function render(){fill('latestCards',allShows.slice(0,4));fill('trendingCards',allShows.filter(s=>s.trending).concat(allShows).slice(0,4));fill('seriesCards',allShows);fill('continueCards',progress.length?progress.map(t=>allShows.find(s=>s.title===t)||{title:t,meta:'Continue watching'}):allShows.slice(1,3));}
function openPlayer(title){let s=allShows.find(x=>x.title===title);document.getElementById('playerTitle').textContent=title;let screen=document.querySelector('.player-screen');if(s?.videoUrl){screen.innerHTML=`<video controls playsinline style="width:100%;height:100%;background:#000" src="${safe(s.videoUrl)}"></video>`;}else{screen.innerHTML='<div class="play-symbol">▶</div><p>Is title ka video link admin panel se add hoga.</p>';}document.getElementById('playerDialog').showModal();if(!progress.includes(title)){progress.unshift(title);localStorage.setItem('sisoProgress',JSON.stringify(progress.slice(0,5)));}}
async function loadShows(){try{const snap=await getDocs(query(collection(db,'series'),orderBy('createdAt','desc')));const cloud=snap.docs.map(d=>({id:d.id,...d.data()}));if(cloud.length)allShows=cloud;render();}catch(e){console.warn(e);render();toast('Demo titles show ho rahe hain. Firestore rules/setup baad mein verify karein.');}}
function authUi(user){document.getElementById('userStatus').textContent=user?`Logged in: ${user.email||'Google account'}`:'Guest mode';document.getElementById('loginBtn').textContent=user?'Sign out':'Login / Sign up';}
async function init(){if(firebaseConfig.apiKey.startsWith('PASTE_')){render();toast('Firebase config file mein apni Web config paste karni hai.');return;}try{app=initializeApp(firebaseConfig);auth=getAuth(app);db=getFirestore(app);onAuthStateChanged(auth,u=>authUi(u));await loadShows();}catch(e){console.error(e);render();toast('Firebase config check karein.');}}
render();
document.getElementById('playFeatured').onclick=()=>openPlayer('Raat Ke Raaz');
document.getElementById('closePlayer').onclick=()=>document.getElementById('playerDialog').close();
document.getElementById('addFeatured').onclick=()=>{if(!saved.includes('Raat Ke Raaz'))saved.push('Raat Ke Raaz');localStorage.setItem('sisoList',JSON.stringify(saved));toast('Raat Ke Raaz My List mein add ho gaya');};
document.getElementById('searchToggle').onclick=()=>document.getElementById('searchPanel').classList.toggle('hidden');
document.getElementById('searchInput').addEventListener('input',e=>fill('latestCards',allShows.filter(s=>s.title.toLowerCase().includes(e.target.value.toLowerCase()))));
document.querySelectorAll('.nav-item').forEach(b=>b.onclick=()=>{document.querySelectorAll('.nav-item').forEach(x=>x.classList.remove('active'));b.classList.add('active');if(b.dataset.tab==='search')document.getElementById('searchPanel').classList.remove('hidden');if(b.dataset.tab==='list'){fill('latestCards',allShows.filter(s=>saved.includes(s.title)));toast('My List — saved titles');window.scrollTo({top:0,behavior:'smooth'});}if(b.dataset.tab==='profile')document.getElementById('profileDialog').showModal();if(b.dataset.tab==='home')window.scrollTo({top:0,behavior:'smooth'});});
document.getElementById('loginBtn').onclick=async()=>{if(!auth){toast('Firebase config pehle set karein.');return;}if(auth.currentUser){await signOut(auth);toast('Signed out');return;}document.getElementById('authDialog').showModal();};
document.getElementById('emailLogin').onclick=async()=>{try{await signInWithEmailAndPassword(auth,email.value.trim(),password.value);document.getElementById('authDialog').close();toast('Login successful');}catch(e){toast(e.message);}};
document.getElementById('emailSignup').onclick=async()=>{try{await createUserWithEmailAndPassword(auth,email.value.trim(),password.value);document.getElementById('authDialog').close();toast('Account created');}catch(e){toast(e.message);}};
document.getElementById('googleLogin').onclick=async()=>{try{await signInWithPopup(auth,new GoogleAuthProvider());document.getElementById('authDialog').close();toast('Google login successful');}catch(e){toast(e.message);}};
document.getElementById('closeAuth').onclick=()=>document.getElementById('authDialog').close();document.getElementById('closeProfile').onclick=()=>document.getElementById('profileDialog').close();
init();
