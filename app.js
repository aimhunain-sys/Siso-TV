import { initializeApp } from "https://www.gstatic.com/firebasejs/11.6.0/firebase-app.js";
import { getAuth, onAuthStateChanged, signInWithEmailAndPassword, createUserWithEmailAndPassword, signOut, GoogleAuthProvider, signInWithPopup } from "https://www.gstatic.com/firebasejs/11.6.0/firebase-auth.js";
import { getFirestore, collection, getDocs, addDoc, query, orderBy, serverTimestamp } from "https://www.gstatic.com/firebasejs/11.6.0/firebase-firestore.js";
import { firebaseConfig } from "./firebase-config.js";

// Add your own Firebase Auth UID(s) here after creating an account. Keep admin access limited.
const ADMIN_UIDS = [];
const app = initializeApp(firebaseConfig);
const auth = getAuth(app);
const db = getFirestore(app);

const sample=[
 {id:"demo1",title:"Raat Ke Raaz",desc:"Mohabbat, raaz aur ek aisa faisla jo sab kuch badal de.",tag:"LATEST",videoUrl:"https://www.w3schools.com/html/mov_bbb.mp4",posterUrl:"",premium:false},
 {id:"demo2",title:"Dil Ki Dastaan",desc:"Ek dil, do raaste aur ankahee kahani.",tag:"TRENDING",videoUrl:"",posterUrl:"",premium:false},
 {id:"demo3",title:"Ishq Ka Safar",desc:"Romance aur suspense se bhari kahani.",tag:"WEB SERIES",videoUrl:"",posterUrl:"",premium:false},
 {id:"demo4",title:"Aakhri Raat",desc:"Har raaz ke peeche ek sach hota hai.",tag:"LATEST",videoUrl:"",posterUrl:"",premium:false}
];
let shows=[...sample],saved=JSON.parse(localStorage.getItem("sisoMyList")||"[]"),user=null;
const $=id=>document.getElementById(id);
function card(s){return `<article class="series-card" data-id="${s.id}"><div class="poster" style="${s.posterUrl?`background-image:linear-gradient(#0002,#0006),url('${s.posterUrl}')`:''}">${s.premium?"🔒":"SISO"}</div><div class="card-info"><b>${s.title}</b><small>${s.desc||"Siso TV Original"}</small>${s.premium?'<span class="locked">PREMIUM</span>':''}</div></article>`}
function render(){for(const [id,tag] of [["latest","LATEST"],["trending","TRENDING"],["webseries","WEB SERIES"]])$(id).innerHTML=shows.filter(s=>s.tag===tag).map(card).join("")||'<div class="empty">No titles added yet.</div>'; $("myList").innerHTML=saved.length?shows.filter(s=>saved.includes(s.id)).map(card).join(""):'<div class="empty">Your saved series will appear here.</div>';wireCards();}
function wireCards(){document.querySelectorAll(".series-card").forEach(c=>c.onclick=()=>play(c.dataset.id));}
function play(id){const s=shows.find(x=>x.id===id)||shows[0];if(s.premium){alert("Premium episode access will be enabled after subscription/payment setup.");return;}$("playerTitle").textContent=s.title;$("playerModal").classList.remove("hidden");$("videoPlayer").src=s.videoUrl||"";$("playerNote").textContent=s.videoUrl?"Video source loaded.":"Admin has not added a video URL yet."; }
function close(id){$(id).classList.add("hidden");$(id).style.display="";}
function toggleList(id){saved=saved.includes(id)?saved.filter(x=>x!==id):[...saved,id];localStorage.setItem("sisoMyList",JSON.stringify(saved));render();alert(saved.includes(id)?"Added to My List":"Removed from My List");}
$("playFeatured").onclick=()=>play("demo1");$("addFeatured").onclick=()=>toggleList("demo1");
$("playerClose").onclick=()=>{close("playerModal");$("videoPlayer").pause();$("videoPlayer").src="";};
function openProfile(){ const modal=$("profileModal"); modal.classList.remove("hidden"); modal.style.display="flex"; }
$("profileOpen").addEventListener("click",openProfile);$("profileClose").onclick=()=>close("profileModal");$("adminClose").onclick=()=>close("adminModal");
$("searchOpen").onclick=()=>{$("searchBar").classList.toggle("hidden");$("searchInput").focus()};$("searchClose").onclick=()=>{$("searchBar").classList.add("hidden");$("searchInput").value="";render();};
$("searchInput").oninput=e=>{let q=e.target.value.toLowerCase();$("latest").innerHTML=shows.filter(s=>s.title.toLowerCase().includes(q)).map(card).join("")||'<div class="empty">No results found.</div>';wireCards();};
document.querySelectorAll("[data-nav]").forEach(b=>b.onclick=()=>{document.querySelectorAll("[data-nav]").forEach(x=>x.classList.remove("active"));b.classList.add("active");if(b.dataset.nav==="search"){$("searchBar").classList.remove("hidden");$("searchInput").focus()}else if(b.dataset.nav==="list")$("myListSection").scrollIntoView({behavior:"smooth"});else if(b.dataset.nav==="profile")openProfile();else window.scrollTo({top:0,behavior:"smooth"});});
async function authAction(mode){$("authMsg").textContent="Connecting to Firebase…";try{let email=$("email").value.trim(),pass=$("password").value;if(!email||pass.length<6)throw new Error("Email aur kam az kam 6-character password enter karein.");user=mode==="signup"?await createUserWithEmailAndPassword(auth,email,pass):await signInWithEmailAndPassword(auth,email,pass);$("authMsg").textContent="Account ready. Firebase Users mein UID check kar sakte hain."; $("authStatus").textContent=`Signed in: ${user.user.email}`; }catch(e){$("authMsg").textContent=(e.code?e.code+": ":"")+e.message;}}
$("loginBtn").onclick=()=>authAction("login");$("signupBtn").onclick=()=>authAction("signup");
$("googleBtn").onclick=async()=>{try{$("authMsg").textContent="Google sign-in opening…";await signInWithPopup(auth,new GoogleAuthProvider());$("authMsg").textContent="Google account signed in.";}catch(e){$("authMsg").textContent=(e.code?e.code+": ":"")+e.message;}};
$("logoutBtn").onclick=()=>signOut(auth);
onAuthStateChanged(auth,async u=>{user=u;$("userLabel").textContent=u?(u.email||"Signed in"):"Guest mode";$("authStatus").textContent=u?`Signed in: ${u.email}`:"Sign in or create an account."; $("logoutBtn").classList.toggle("hidden",!u);$("adminOpen").classList.toggle("hidden",!(u&&ADMIN_UIDS.includes(u.uid)));if(u)await loadTitles();});
async function loadTitles(){try{const snap=await getDocs(query(collection(db,"series"),orderBy("createdAt","desc")));if(!snap.empty){shows=snap.docs.map(d=>({id:d.id,...d.data()}));render();}}catch(e){console.warn("Firestore load skipped:",e.message);}}
$("adminOpen").onclick=()=>{close("profileModal");$("adminModal").classList.remove("hidden")};
$("addSeries").onclick=async()=>{if(!user||!ADMIN_UIDS.includes(user.uid)){$("adminMessage").textContent="Admin permission nahi hai.";return;}let title=$("newTitle").value.trim();if(!title){$("adminMessage").textContent="Series title zaroor likhein.";return;}const item={title,desc:$("newDesc").value,posterUrl:$("newPoster").value,videoUrl:$("newVideo").value,tag:$("newTag").value,premium:$("newPremium").checked,createdAt:serverTimestamp(),createdBy:user.uid};try{await addDoc(collection(db,"series"),item);$("adminMessage").textContent="Series Firebase database mein publish ho gayi.";await loadTitles();}catch(e){$("adminMessage").textContent="Firebase error: "+e.message;}};
render();
