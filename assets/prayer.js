let qbHeading=null,qbSmooth=null,qbAcc=-1,qbAligned=false,qbSensorOn=false,qbNoSensor=false,qbShownAng=null,qbTargetAng=null,qbRaf=0;
// ---- Prayer times (local astronomical calculation, PrayTimes-style) ----
const PR_NAMES=['الفجر','الشروق','الظهر','العصر','المغرب','العشاء'];
const PR_KEYS=['fajr','sunrise','dhuhr','asr','maghrib','isha'];
const PR_ICONS=['sunrise','sun','sun','sun','sunset','moon'];
const PR_METHODS={
 morocco:{name:'المغرب',fajr:19,isha:17,adj:{sunrise:-3,dhuhr:5,maghrib:5}},
 mwl:{name:'رابطة العالم الإسلامي',fajr:18,isha:17},
 egypt:{name:'مصر',fajr:19.5,isha:17.5},
 makkah:{name:'أم القرى',fajr:18.5,ishaMin:90},
 karachi:{name:'كراتشي',fajr:18,isha:18},
 isna:{name:'أمريكا الشمالية',fajr:15,isha:15},
 dubai:{name:'دبي',fajr:18.2,isha:18.2},
 qatar:{name:'قطر',fajr:18,ishaMin:90},
 kuwait:{name:'الكويت',fajr:18,isha:17.5},
 turkey:{name:'تركيا',fajr:18,isha:17}};
const PR_CITIES=[['آسفي، المغرب',32.2994,-9.2372],['الدار البيضاء، المغرب',33.5731,-7.5898],['الرباط، المغرب',34.0209,-6.8416],['مراكش، المغرب',31.6295,-7.9811],['أكادير، المغرب',30.4278,-9.5981],['طنجة، المغرب',35.7595,-5.8340],['فاس، المغرب',34.0181,-5.0078],['مكناس، المغرب',33.8935,-5.5547],['وجدة، المغرب',34.6814,-1.9086],['القنيطرة، المغرب',34.2610,-6.5802],['تطوان، المغرب',35.5785,-5.3684],['المحمدية، المغرب',33.6866,-7.3829],['الجديدة، المغرب',33.2316,-8.5007],['بني ملال، المغرب',32.3373,-6.3498],['خريبكة، المغرب',32.8811,-6.9063],['العيون، المغرب',27.1253,-13.1625],['الداخلة، المغرب',23.6848,-15.9579],['الناظور، المغرب',35.1688,-2.9287],['الحسيمة، المغرب',35.2517,-3.9372],['الصويرة، المغرب',31.5085,-9.7595],['ورزازات، المغرب',30.9335,-6.9370],['الرشيدية، المغرب',31.9314,-4.4244],['سطات، المغرب',33.0010,-7.6166],['العرائش، المغرب',35.1932,-6.1503],['مكة المكرمة',21.4225,39.8262],['المدينة المنورة',24.4672,39.6111],['الرياض',24.7136,46.6753],['القاهرة',30.0444,31.2357],['الجزائر',36.7538,3.0588],['تونس',36.8065,10.1815],['طرابلس',32.8966,13.1938],['الدوحة',25.2854,51.5310],['دبي',25.2048,55.2708],['الكويت',29.3759,47.9774],['عمّان',31.9454,35.9284],['بيروت',33.8938,35.5018],['بغداد',33.3152,44.3661],['القدس',31.7683,35.2137],['إسطنبول',41.0082,28.9784],['باريس',48.8566,2.3522],['لندن',51.5074,-0.1278],['مدريد',40.4168,-3.7038],['بروكسل',50.8503,4.3517],['أمستردام',52.3676,4.9041],['مونتريال',45.5019,-73.5674],['نيويورك',40.7128,-74.0060]];
let prLoc=null; try{prLoc=JSON.parse(localStorage.prLoc||'null')}catch(_){}
if(!prLoc||typeof prLoc.lat!='number'||typeof prLoc.lon!='number'||prLoc.lat<-90||prLoc.lat>90||prLoc.lon<-180||prLoc.lon>180)
 prLoc={name:PR_CITIES[0][0],lat:PR_CITIES[0][1],lon:PR_CITIES[0][2]};
let prMethod=PR_METHODS[localStorage.prMethod]?localStorage.prMethod:'morocco';
let prMadhab=localStorage.prMadhab=='hanafi'?'hanafi':'jumhur';
let prBells={}; try{prBells=JSON.parse(localStorage.prBells||'{}')}catch(_){}
let prModes={}; try{prModes=JSON.parse(localStorage.prModes||'{}')}catch(_){}
let prAdj={}; try{prAdj=JSON.parse(localStorage.prAdj||'{}')}catch(_){}
let prSound=localStorage.prSound!='0';
// ---- full adhan settings ----
let adhanOn=localStorage.adhanOn!='0';
let adhanVoice=['makkah','madinah','moroccan','mala'].includes(localStorage.adhanVoice)?localStorage.adhanVoice:'makkah';
let adhanRemind=[0,5,10,15,30].includes(+localStorage.adhanRemind)?+localStorage.adhanRemind:10;
const ADHAN_VOICES=[
 {id:'makkah',name:'أذان مكة المكرمة',src:'adhan/makkah.mp3',
  credit:'تسجيل المسجد الحرام بمكة، Seyfula Islam، Wikimedia Commons، رخصة CC BY 3.0، قُصّت بدايته ووُحّد مستواه'},
 {id:'madinah',name:'أذان المدينة المنورة',src:'adhan/madinah.mp3',
  credit:'تسجيل المسجد النبوي بالمدينة، ejaz215، Wikimedia Commons، رخصة CC BY 3.0، وُحّد مستواه'},
 {id:'moroccan',name:'أذان مغربي',src:'adhan/moroccan.mp3',
  credit:'أذان مسجد الحسن الثاني بالدار البيضاء، Fraguando، Wikimedia Commons، رخصة CC BY-SA 4.0، والنسخة المعدّلة هنا بنفس الرخصة'},
 {id:'mala',name:'علي بن أحمد ملا — الحرم المكي',src:'adhan/mala.mp3',
  credit:'أذان الحرم المكي بمكة المكرمة، مصدره موقع السبيل Assabile، وبموافقة دعم الموقع كما أخبر رضا في 31 دجنبر 2026، ولقطة الموافقة ستُرفق لاحقاً، وُحّد مستواه'}];
function adhanSetMaster(el){adhanOn=!adhanOn;
 // Instant visual toggle first; no full settings re-render on tap.
 if(el&&el.classList){el.classList.toggle('on',adhanOn);el.setAttribute('aria-checked',adhanOn)}
 toast(adhanOn?'الأذان مفعّل':'الأذان متوقف');
 setTimeout(()=>{try{localStorage.adhanOn=adhanOn?'1':'0'}catch(_){}
  if(adhanOn&&window.N&&N.requestNotifPerm)N.requestNotifPerm();
  prScheduleSoon();refreshSettings()},350)}
function adhanSetVoice(id){adhanVoice=id;localStorage.adhanVoice=id;refreshSettings();prScheduleSoon()}
function adhanSetRemind(m){adhanRemind=m;localStorage.adhanRemind=m;refreshSettings();prScheduleSoon()}
let prTimer=0,prLocating=false,prLocErrorKind='service';
const prD=Math.PI/180,prSin=d=>Math.sin(d*prD),prCos=d=>Math.cos(d*prD),prTan=d=>Math.tan(d*prD);
const prFix=(a,n)=>a-n*Math.floor(a/n);
function prJulian(y,m,d){if(m<=2){y--;m+=12}const A=Math.floor(y/100),B=2-A+Math.floor(A/4);
 return Math.floor(365.25*(y+4716))+Math.floor(30.6001*(m+1))+d+B-1524.5}
function prSun(jd){const D=jd-2451545,g=prFix(357.529+0.98560028*D,360),q=prFix(280.459+0.98564736*D,360);
 const L=prFix(q+1.915*prSin(g)+0.020*prSin(2*g),360),e=23.439-0.00000036*D;
 const RA=prFix(Math.atan2(prCos(e)*prSin(L),prCos(L))/prD/15,24);
 return{decl:Math.asin(prSin(e)*prSin(L))/prD,eqt:q/15-RA}}
// returns {key: Date} for local date of `date`
function prCalc(date,lat,lon,method,madhab,adj){
 const M=PR_METHODS[method]||PR_METHODS.morocco;
 const tz=-date.getTimezoneOffset()/60;
 const jd=prJulian(date.getFullYear(),date.getMonth()+1,date.getDate())-lon/(15*24);
 const noon=t=>prFix(12-prSun(jd+t).eqt,24);
 const angle=(a,t,ccw)=>{const s=prSun(jd+t);
  const v=Math.acos(Math.max(-1,Math.min(1,(-prSin(a)-prSin(s.decl)*prSin(lat))/(prCos(s.decl)*prCos(lat)))))/prD/15;
  return noon(t)+(ccw?-v:v)};
 const asrT=t=>{const s=prSun(jd+t),f=madhab=='hanafi'?2:1;
  const alt=Math.atan(1/(f+prTan(Math.abs(lat-s.decl))))/prD;return angle(-alt,t)};
 let T={fajr:5,sunrise:6,dhuhr:12,asr:13,sunset:18,isha:18};
 for(let i=0;i<2;i++)T={fajr:angle(M.fajr,T.fajr/24,1),sunrise:angle(0.833,T.sunrise/24,1),
  dhuhr:noon(T.dhuhr/24),asr:asrT(T.asr/24),sunset:angle(0.833,T.sunset/24),
  isha:M.ishaMin?0:angle(M.isha,T.isha/24)};
 T.maghrib=T.sunset;
 if(M.ishaMin)T.isha=T.maghrib+M.ishaMin/60;
 // high latitude: angle-based portion of night
 const night=prFix(T.sunrise-T.sunset,24);
 const fajrDiff=prFix(T.sunrise-T.fajr,24),ishaDiff=prFix(T.isha-T.sunset,24);
 const fajrPortion=M.fajr/60*night,ishaPortion=(M.isha||18)/60*night;
 if(fajrDiff>fajrPortion)T.fajr=T.sunrise-fajrPortion;
 if(!M.ishaMin&&ishaDiff>ishaPortion)T.isha=T.sunset+ishaPortion;
 const out={};
 PR_KEYS.forEach(k=>{let h=prFix(T[k]+tz-lon/15,24);
  h+=(M.adj&&M.adj[k]||0)/60+((adj&&adj[k])||0)/60;
  const d=new Date(date.getFullYear(),date.getMonth(),date.getDate());
  d.setMinutes(Math.round(h*60));out[k]=d});
 return out}
function prToday(){return prCalc(new Date(),prLoc.lat,prLoc.lon,prMethod,prMadhab,prAdj)}
function prFmt(d){return String(d.getHours()).padStart(2,'0')+':'+String(d.getMinutes()).padStart(2,'0')}
function prNext(){const now=new Date(),t=prToday();
 for(const k of PR_KEYS)if(t[k]>now)return{key:k,at:t[k],today:t};
 const tom=new Date(now.getFullYear(),now.getMonth(),now.getDate()+1);
 const tt=prCalc(tom,prLoc.lat,prLoc.lon,prMethod,prMadhab,prAdj);
 return{key:'fajr',at:tt.fajr,today:t}}
const PR_MODES={sound:{name:'صوت عادي',icon:'bell'},vibrate:{name:'اهتزاز فقط',icon:'vibrate'},mute:{name:'كتم',icon:'belloff'}};
function prMode(k){return PR_MODES[prModes[k]]?prModes[k]:(prBells[k]===false?'mute':'sound')}
function prBellOn(k){return prMode(k)!='mute'}
function prCountdown(nx,now){const diff=Math.max(0,Math.floor((nx.at-now)/1000));
 return String(Math.floor(diff/3600)).padStart(2,'0')+':'+String(Math.floor(diff%3600/60)).padStart(2,'0')+':'+String(diff%60).padStart(2,'0')}
function prProgress(nx,now){const t=nx.today;let prev=null;PR_KEYS.forEach(k=>{if(t[k]<=now)prev=t[k]});
 if(!prev){const y=new Date(now.getFullYear(),now.getMonth(),now.getDate()-1);
  prev=prCalc(y,prLoc.lat,prLoc.lon,prMethod,prMadhab,prAdj).isha}
 return Math.max(0,Math.min(100,(now-prev)/(nx.at-prev)*100))}

function prSkyState(now){
 const t=prToday(),ms=60000;
 const sr=t.sunrise.getTime(),mg=t.maghrib.getTime(),fj=t.fajr.getTime(),ish=t.isha.getTime(),n=now.getTime();
 const clamp=(v,a,b)=>Math.max(a,Math.min(b,v));
 let bg,sunO=0,moonO=0,starO=0,cloudO=.95,hill='#2e5d4b',sx=10,sy=64,mx=12,my=16;
 const twi=45*ms;
 if(n>=sr&&n<=mg){ // day: sun arc sunrise->maghrib
  const p=(n-sr)/(mg-sr);sx=8+p*52;sy=66-Math.sin(p*Math.PI)*52;sunO=1;
  if(n-sr<twi||mg-n<twi){bg='linear-gradient(180deg,#3a3f7a,#b45a7a 45%,#f08a4b 78%,#f7b267)';hill='#4a3a3a';cloudO=.55}
  else bg='linear-gradient(180deg,#2f7fc4,#6fb3e0 55%,#a8d4ee)';
 }else{ // night: moon maghrib->fajr(next)
  let start,end;
  if(n>mg){start=mg;end=fj+86400000}else{start=mg-86400000;end=fj}
  const p=clamp((n-start)/(end-start),0,1);mx=8+p*52;my=52-Math.sin(p*Math.PI)*38;moonO=1;starO=1;cloudO=.18;hill='#0d2b22';
  if(n<fj&&fj-n<twi||n>mg&&n-mg<twi){bg='linear-gradient(180deg,#232a5e,#6a4a7a 50%,#d97a5a)';starO=.45}
  else bg='linear-gradient(180deg,#061638,#0a2456 60%,#123064)';
 }
 return{bg,sx,sy,sunO,mx,my,moonO,starO,cloudO,hill}}
function prSkyHTML(now){const k=prSkyState(now);
 return '<div class="sky" aria-hidden="true">'
 +'<i class="sky-stars" style="opacity:'+k.starO+'"></i>'
 +'<i class="sky-sun" style="left:'+k.sx+'%;top:'+k.sy+'%;opacity:'+k.sunO+'"></i>'
 +'<i class="sky-moon" style="left:'+k.mx+'%;top:'+k.my+'%;opacity:'+k.moonO+'"></i>'
 +'<i class="sky-cloud" style="left:30%;top:16%;opacity:'+k.cloudO+'"></i>'
 +'<i class="sky-cloud c2" style="left:6%;top:44%;opacity:'+(k.cloudO*.8)+'"></i>'
 +'<i class="sky-hills" style="background:'+k.hill+'"></i><i class="sky-hills h2" style="background:'+k.hill+'"></i></div>'}
function prSkyApply(){const card=document.querySelector('.prnext');if(!card)return;
 const now=new Date(),k=prSkyState(now);card.style.background=k.bg;
 const set=(sel,fn)=>{const e=card.querySelector(sel);if(e)fn(e)};
 set('.sky-sun',e=>{e.style.left=k.sx+'%';e.style.top=k.sy+'%';e.style.opacity=k.sunO});
 set('.sky-moon',e=>{e.style.left=k.mx+'%';e.style.top=k.my+'%';e.style.opacity=k.moonO});
 set('.sky-stars',e=>e.style.opacity=k.starO)}
let prCountEl=null;
function prStartTimer(key,at){clearInterval(prTimer);prCountEl=document.querySelector('.prcount span');
 prTimer=setInterval(()=>{if(!prLoc||tab!=0){clearInterval(prTimer);return}
  const diff=Math.max(0,Math.floor((at-Date.now())/1000));
  if(diff==0){draw();return} if(diff%60==0)prSkyApply();
  if(prCountEl&&prCountEl.isConnected)prCountEl.textContent=
   String(Math.floor(diff/3600)).padStart(2,'0')+':'+String(Math.floor(diff%3600/60)).padStart(2,'0')+':'+String(diff%60).padStart(2,'0')},1000)}
function renderHomeCards(){
 const hc=$('homecards'),cw=$('contwrap');if(!hc||!cw)return;
 cw.innerHTML=continueCardHTML()||verseCardHTML();
 const now=new Date(),nx=prNext();
 hc.innerHTML='<div class="prnext" style="background:'+prSkyState(now).bg+'" onclick="openPrayer()" role="button" aria-label="مواقيت الصلاة اليوم">'+prSkyHTML(now)+'<small>الصلاة القادمة</small>'
  +'<div class="prnextrow"><b>'+PR_NAMES[PR_KEYS.indexOf(nx.key)]+'</b><span class="prnexttime">'+prFmt(nx.at)+'</span></div>'
  +'<div class="prcount">المتبقي على الأذان: <span>'+prCountdown(nx,now)+'</span></div>'
  +'<div class="prbar"><i style="width:'+prProgress(nx,now)+'%"></i></div></div>';
 prStartTimer(nx.key,nx.at.getTime())}
function prRefresh(){if(tab==0)renderPrayer();if(tab==5&&typeof renderQibla=='function')renderQibla()}
function renderPrayer(){
 const el=$('prayer');if(!el)return;
 const days=['الأحد','الاثنين','الثلاثاء','الأربعاء','الخميس','الجمعة','السبت'];
 const months=['يناير','فبراير','مارس','أبريل','ماي','يونيو','يوليو','غشت','شتنبر','أكتوبر','نونبر','دجنبر'];
 const now=new Date();
 const dateStr=days[now.getDay()]+' '+now.getDate()+' '+months[now.getMonth()]+' '+now.getFullYear();
 let h='<div class="prhead"><h2>مواقيت الصلاة</h2><div class="prsub"><span>'+dateStr+'</span>'
  +'<button class="prcity" onclick="openCitySheet()">📍 '+prLoc.name+' ▾</button>'
  +'</div></div>';
 const nx=prNext(),t=nx.today;
 const pct=prProgress(nx,now);
 h+='<div class="prnext" style="background:'+prSkyState(now).bg+'">'+prSkyHTML(now)+'<small>الصلاة القادمة</small>'
  +'<div class="prnextrow"><b>'+PR_NAMES[PR_KEYS.indexOf(nx.key)]+'</b><span class="prnexttime">'+prFmt(nx.at)+'</span></div>'
  +'<div class="prcount">المتبقي على الأذان: <span>'+prCountdown(nx,now)+'</span></div>'
  +'<div class="prbar"><i style="width:'+pct+'%"></i></div></div>';
 h+='<div class="prlist">';
 PR_KEYS.forEach((k,i)=>{
  const done=t[k]<=now&&nx.key!=k||(nx.key=='fajr'&&t[k]<=now);
  const isNext=nx.key==k&&t[k]>now;
  h+='<div class="prrow'+(done?' done':'')+(isNext?' next':'')+'">'
   +'<span class="prdot">'+(done?'✓':I(PR_ICONS[i]))+'</span>'
   +'<span class="prinfo"><b>'+PR_NAMES[i]+(isNext?' <span class="prtag">القادمة</span>':'')+'</b><small>'+(done?'انتهى وقتها':isNext?'الصلاة القادمة':'تنبيه الأذان')+(k=='sunrise'?'':' • <span data-modename="'+k+'">'+PR_MODES[prMode(k)].name+'</span>')+'</small></span>'
   +'<span class="prtime">'+prFmt(t[k])+'</span>'
   +(k=='sunrise'?'<button class="prbell" onclick="toast(\'الشروق نهاية وقت الفجر، وليس وقت أذان\')" aria-label="الشروق">'+I('belloff')+'</button>':'<button class="prbell mode-'+prMode(k)+'" data-modek="'+k+'" onclick="prToggleBell(\''+k+'\',this)" aria-label="وضع تنبيه '+PR_NAMES[i]+': '+PR_MODES[prMode(k)].name+'، اضغط للتبديل" title="'+PR_MODES[prMode(k)].name+'">'+I(PR_MODES[prMode(k)].icon)+'</button>')+'</div>'});
 h+='</div>';
 h+=continueCardHTML()||verseCardHTML();
 el.innerHTML=h;
 prStartTimer(nx.key,nx.at.getTime())}
let prSchedTimer=0;
function prScheduleSoon(){clearTimeout(prSchedTimer);
 prSchedTimer=setTimeout(prSchedule,900)}
function prToggleBell(k,el){const order=['sound','vibrate','mute'];
 prModes[k]=order[(order.indexOf(prMode(k))+1)%3];
 prBells[k]=prModes[k]!='mute';
 const mode=prModes[k],i=PR_KEYS.indexOf(k);
 // Instant in-place UI update first: no full re-render, no heavy work on tap.
 document.querySelectorAll('[data-modek="'+k+'"]').forEach(b=>{
  b.className=b.className.replace(/mode-(sound|vibrate|mute)/,'mode-'+mode);
  b.innerHTML=I(PR_MODES[mode].icon)+(b.classList.contains('modebtn')?PR_MODES[mode].name:'');
  b.setAttribute('aria-label','وضع تنبيه '+PR_NAMES[i]+': '+PR_MODES[mode].name+'، اضغط للتبديل');
  b.title=PR_MODES[mode].name});
 document.querySelectorAll('[data-modename="'+k+'"]').forEach(e=>e.textContent=PR_MODES[mode].name);
 toast(PR_NAMES[i]+': '+PR_MODES[mode].name+(mode=='mute'?' — إشعار صامت بلا صوت ولا اهتزاز':mode=='vibrate'?' — إشعار واهتزاز بلا صوت':' — الأذان كاملاً'));
 // Persist + schedule + settings refresh in background, coalesced.
 setTimeout(()=>{try{localStorage.prModes=JSON.stringify(prModes);
  localStorage.prBells=JSON.stringify(prBells)}catch(_){}
  if(mode!='mute'&&window.N&&N.requestNotifPerm)N.requestNotifPerm();
  prScheduleSoon()},0)}
function prSchedule(){
 if(!prLoc||!N.schedulePrayerConfig)return;
 // Java recomputes and renews scheduling from this config at every
 // adhan/boot; no heavy 14-day list is built in JS on every tap.
 try{N.schedulePrayerConfig(JSON.stringify({
  lat:prLoc.lat,lon:prLoc.lon,method:prMethod,hanafi:prMadhab=='hanafi',
  adj:prAdj,modes:Object.fromEntries(PR_KEYS.map(k=>[k,prMode(k)])),
  adhanOn:adhanOn,prSound:prSound,voice:adhanVoice,city:prLoc.name,remind:adhanRemind}))}catch(_){}}
function prSetLoc(name,lat,lon){prLocating=false;prLoc={name:name,lat:lat,lon:lon};
 localStorage.prLoc=JSON.stringify(prLoc);closeCitySheet();closeLocError();prRefresh();prSchedule();refreshSettings()}
function showLocError(title,text,kind){prLocErrorKind=kind||'service';$('loctitle').textContent=title;$('loctxt').textContent=text;
 const b=$('locprimary');if(b)b.textContent=kind=='permission'?'فتح إعدادات إذن الموقع':kind=='retry'?'إعادة المحاولة':'فتح إعدادات الموقع';
 $('idx9').style.display='block'}
function closeLocError(){$('idx9').style.display='none'}
function openLocSettings(){closeLocError();
 if(prLocErrorKind=='retry'){prLocate();return}
 if(prLocErrorKind=='permission'&&N.openAppSettings){toast('فعّل إذن الموقع التقريبي ثم ارجع، وسنكمل تلقائياً');N.openAppSettings();return}
 if(N.openLocationSettings){toast('فعّل خدمة الموقع ثم ارجع، وسنكمل تلقائياً');N.openLocationSettings()}
 else toast('افتح إعدادات الهاتف وفعّل خدمة الموقع')}
function onLocationRetry(){closeLocError();prLocating=true;prRefresh();toast('جارٍ تحديد مكانك تلقائياً…')}
function prLocate(){if(prLocating)return;prLocating=true;closeCitySheet();closeLocError();prRefresh();toast('جارٍ تحديد مكانك…');
 if(window.N&&N.requestLocation){N.requestLocation()}
 else if(navigator.geolocation){navigator.geolocation.getCurrentPosition(
  p=>prSetLoc('موقعي الحالي',p.coords.latitude,p.coords.longitude),
  e=>onLocationError(e&&e.code==1?'permission':'service'),{timeout:15000})}
 else onLocationError('failed')}
function onLocation(lat,lon,name){prLocating=false;prSetLoc(name||'موقعي الحالي',lat,lon);toast('تم تحديد مكانك: '+(name||'موقعي الحالي'))}
function onLocationError(msg){msg=msg||'';prLocating=false;prRefresh();
 if(msg=='service'||msg.includes('متوقفة'))showLocError('خدمة الموقع متوقفة','لا يستطيع التطبيق تشغيل خدمة موقع الهاتف بنفسه. فعّلها من الإعدادات ثم ارجع، وسيعيد أليف التحديد تلقائياً، أو اختر مدينتك يدوياً — وآسفي موجودة في القائمة.','service');
 else if(msg=='permission'||msg.includes('إذن'))showLocError('إذن الموقع غير ممنوح','اسمح لأليف بالموقع التقريبي ثم ارجع، وسيعيد التحديد تلقائياً، أو اختر مدينتك يدوياً — وآسفي موجودة في القائمة.','permission');
 else showLocError('تعذّر تحديد المكان','لم نستطع تحديد مكانك الآن. أعد المحاولة، أو اختر مدينتك يدوياً — وآسفي موجودة في القائمة.','retry')}
function openCitySheet(){$('idx7').style.display='block';renderCityList('')}
function closeCitySheet(){$('idx7').style.display='none'}
function renderCityList(q){q=(q||'').trim();
 $('citylist').innerHTML='<button class="prlocgo" style="width:100%;margin-bottom:10px" onclick="prLocate()">📍 '+(prLocating?'جارٍ تحديد مكانك…':'تحديد مكاني تلقائياً')+'</button>'
 +PR_CITIES.filter(c=>!q||c[0].includes(q)).map(c=>
  '<div class="idxrow" onclick="prSetLoc(\''+c[0]+'\','+c[1]+','+c[2]+')"><span class="n">'+(prLoc&&prLoc.name==c[0]?'✓':'')+'</span><b>'+c[0]+'</b></div>').join('')
 ||'<small style="text-align:center;padding:20px">لا توجد مدينة بهذا الاسم في القائمة</small>'}
function openMethodSheet(){$('idx8').style.display='block';
 $('methodlist').innerHTML=Object.keys(PR_METHODS).map(k=>
  '<div class="idxrow" onclick="prSetMethod(\''+k+'\')"><span class="n">'+(k==prMethod?'✓':'')+'</span><b>'+PR_METHODS[k].name+'</b></div>').join('')}
function closeMethodSheet(){$('idx8').style.display='none'}
function prSetMethod(k){prMethod=k;localStorage.prMethod=k;closeMethodSheet();
 prRefresh();prSchedule();refreshSettings()}
function prSetMadhab(m){prMadhab=m;localStorage.prMadhab=m;prRefresh();prSchedule();refreshSettings()}
function prAdjStep(k,d){prAdj[k]=Math.max(-30,Math.min(30,(prAdj[k]||0)+d));
 localStorage.prAdj=JSON.stringify(prAdj);prRefresh();prSchedule();refreshSettings()}
function prToggleSound(){prSound=!prSound;localStorage.prSound=prSound?'1':'0';prSchedule();refreshSettings()}
setTimeout(prSchedule,800);
if(tab==0)draw();
if(typeof bootReady=='function')bootReady();

// ---- Qibla (great-circle bearing + compass sensor via Java bridge) ----
function qiblaCalc(lat,lon){
 const r=Math.PI/180,phi1=lat*r,phi2=21.4225*r,dl=(39.8262-lon)*r;
 const y=Math.sin(dl),x=Math.cos(phi1)*Math.tan(phi2)-Math.sin(phi1)*Math.cos(dl);
 const bearing=(Math.atan2(y,x)/r+360)%360;
 const a=Math.sin((phi2-phi1)/2)**2+Math.cos(phi1)*Math.cos(phi2)*Math.sin(dl/2)**2;
 const dist=6371*2*Math.atan2(Math.sqrt(a),Math.sqrt(1-a));
 return {bearing:bearing,dist:dist};
}
function qbDirName(b){const n=['نحو الشمال تقريباً','نحو الشمال الشرقي تقريباً','نحو الشرق تقريباً','نحو الجنوب الشرقي تقريباً','نحو الجنوب تقريباً','نحو الجنوب الغربي تقريباً','نحو الغرب تقريباً','نحو الشمال الغربي تقريباً'];return n[Math.round(b/45)%8]}
function qbAccInfo(){
 if(qbNoSensor)return{cls:'warn',txt:'دقة البوصلة: لا يوجد حساس',sub:'الاتجاه بالدرجات ظاهر لضبطه ببوصلة خارجية'};
 if(qbAcc<0)return{cls:'mid',txt:'دقة البوصلة: جارٍ القراءة…',sub:''};
 if(qbAcc>=3)return{cls:'',txt:'دقة البوصلة: جيدة',sub:''};
 if(qbAcc==2)return{cls:'mid',txt:'دقة البوصلة: متوسطة',sub:''};
 return{cls:'warn',txt:'دقة البوصلة: ضعيفة',sub:'عايرها بتحريك الهاتف على شكل رقم 8 بعيداً عن المعادن'};
}
function qbAccHtml(){const a=qbAccInfo();
 return '<span class="qbacc '+a.cls+'" id="qbacc"><span class="dot"></span><span>'+a.txt+(a.sub?'<small>'+a.sub+'</small>':'')+'</span></span>'}
function qbRefreshAcc(){const el=$('qbacc');if(el)el.outerHTML=qbAccHtml()}
function renderQibla(){
 const q=qiblaCalc(prLoc.lat,prLoc.lon),deg=Math.round(q.bearing);
 let ticks='';
 for(let i=0;i<24;i++){const a=i*15,rad=a*Math.PI/180;
  ticks+='<span class="qbtick'+(i%2==0?' major':'')+'" style="left:calc(50% + '+(Math.sin(rad)*46)+'%);top:calc(50% + '+(-Math.cos(rad)*46)+'%);transform:translate(-50%,-50%) rotate('+a+'deg)"></span>'}
 const kx=50+46*Math.sin(q.bearing*Math.PI/180),ky=50-46*Math.cos(q.bearing*Math.PI/180);
 $('qibla').innerHTML='<div class="qbwrap">'
  +'<div class="qbhead"><div class="qbtitle">القبلة</div>'
  +'<button class="qbcity" onclick="openCitySheet()">📍 <b>'+prLoc.name+'</b> ▾ • من مدينتك المحفوظة</button></div>'
  +'<div class="qbcard"><small>اتجاه القبلة من الشمال</small>'
  +'<div class="qbdeg">'+deg+'° <span>'+qbDirName(q.bearing)+'</span></div>'
  +'<div class="qbdial" id="qbdial">'+ticks
  +'<span class="qbcardinal qbnorth" style="left:50%;top:9%">شمال</span>'
  +'<span class="qbcardinal" style="left:50%;top:91%">جنوب</span>'
  +'<span class="qbcardinal" style="left:11%;top:50%">غرب</span>'
  +'<span class="qbcardinal" style="left:89%;top:50%">شرق</span>'
  +'<div class="qbneedle" id="qbneedle"><i></i><b></b></div><div class="qbhub"></div>'
  +'<div class="qbmark" style="left:'+kx+'%;top:'+ky+'%;transform:translate(-50%,-50%) rotate('+q.bearing+'deg)" aria-label="علامة القبلة"><i></i><b></b></div></div>'
  +'<div class="qbhint" id="qbhint">أدر هاتفك حتى يطابق العقرب الذهبي علامة القبلة</div>'
  +'<div class="qbaccbar">'+qbAccHtml()+'</div></div></div>';
 qbUpdateNeedle();
 if(!qbSensorOn){qbSensorOn=true;try{(N.startCompassAt?N.startCompassAt(prLoc.lat,prLoc.lon):N.startCompass())}catch(_){qbNoSensor=true;qbRefreshAcc()}}
}
function qbUpdateNeedle(){
 const el=$('qbneedle');if(!el)return;
 const q=qiblaCalc(prLoc.lat,prLoc.lon);
 let ang=qbSmooth==null?q.bearing-90:q.bearing-qbSmooth-90;
 if(qbShownAng==null){qbShownAng=ang;el.style.transform='rotate('+ang+'deg)'}
 else ang=qbShownAng+(((ang-qbShownAng+540)%360)-180);
 qbTargetAng=ang;
 if(!qbRaf)qbRaf=requestAnimationFrame(qbAnimNeedle);
 const diff=qbSmooth==null?999:Math.abs(((q.bearing-qbSmooth+540)%360)-180);
 const aligned=diff<=4;
 el.classList.toggle('aligned',aligned);
 const hint=$('qbhint');
 if(hint)hint.textContent=aligned?'أنت باتجاه القبلة ✓':'أدر هاتفك حتى يطابق العقرب الذهبي علامة القبلة';
 if(aligned&&!qbAligned){try{N.vibrateShort()}catch(_){}}
 qbAligned=aligned;
}
function qbAnimNeedle(){
 qbRaf=0;
 const el=$('qbneedle');if(!el||qbTargetAng==null)return;
 const d=qbTargetAng-qbShownAng;
 if(Math.abs(d)<0.04){qbShownAng=qbTargetAng;el.style.transform='rotate('+qbShownAng+'deg)';return}
 qbShownAng+=d*0.16;
 el.style.transform='rotate('+qbShownAng+'deg)';
 qbRaf=requestAnimationFrame(qbAnimNeedle);
}
function onCompass(heading,acc){
 qbNoSensor=false;qbHeading=heading;qbAcc=acc;
 if(qbSmooth==null)qbSmooth=heading;
 else{let d=((heading-qbSmooth+540)%360)-180;qbSmooth=(qbSmooth+d*0.18+360)%360}
 qbRefreshAcc();
 qbUpdateNeedle();
}
function onCompassError(){qbNoSensor=true;qbSensorOn=false;qbRefreshAcc()}
function stopQibla(){if(qbRaf){cancelAnimationFrame(qbRaf);qbRaf=0}if(qbSensorOn){qbSensorOn=false;try{N.stopCompass()}catch(_){}}qbAligned=false}
document.addEventListener('visibilitychange',()=>{if(document.hidden)stopQibla();
 else if(typeof tab!='undefined'&&tab==5)renderQibla()});
