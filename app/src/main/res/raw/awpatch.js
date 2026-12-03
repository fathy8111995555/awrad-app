(function(){
if(window.__awpatch)return;window.__awpatch=1;
var C='#awToolContent:has(#awJournalTitle)';
var star="url(\"data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' width='48' height='48' viewBox='0 0 48 48'><g fill='none' stroke='%23d9b55a' stroke-opacity='.22' stroke-width='1'><path d='M24 3l5 11 11-5-5 11 11 5-11 5 5 11-11-5-5 11-5-11-11 5 5-11-11-5 11-5-5-11 11 5z'/><circle cx='24' cy='24' r='5'/></g><g fill='%2335c4c0' fill-opacity='.16'><circle cx='0' cy='0' r='4'/><circle cx='48' cy='0' r='4'/><circle cx='0' cy='48' r='4'/><circle cx='48' cy='48' r='4'/></g></svg>\")";
var corner="url(\"data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' width='46' height='46' viewBox='0 0 46 46'><g fill='none' stroke='%23e4c76b' stroke-width='1.6'><path d='M3 43V12C3 7 7 3 12 3h31'/><path d='M10 43V16c0-3.5 2.5-6 6-6h27' stroke-width='.8'/><path d='M16 22c4-1 7-4 8-8 1 4 4 7 8 8-4 1-7 4-8 8-1-4-4-7-8-8z' fill='%2335c4c0' fill-opacity='.5' stroke-width='1'/></g></svg>\")";
var css=
C+'{position:relative;direction:rtl;padding:34px 18px 26px;border-radius:22px;color:#f4ecd2;'+
 'background:'+star+',radial-gradient(120% 70% at 50% 0%,#146a86 0%,#0c4663 38%,#082c47 100%);'+
 'border:2px solid #d9b55a;box-shadow:inset 0 0 0 5px #082c47,inset 0 0 0 6px rgba(228,199,107,.85),0 10px 30px rgba(0,0,0,.45);animation:awOtIn .6s ease both}'+
 C+'::before,'+C+'::after{content:"";position:absolute;width:46px;height:46px;background:'+corner+' no-repeat;pointer-events:none}'+
 C+'::before{top:8px;right:8px}'+
 C+'::after{top:8px;left:8px;transform:scaleX(-1)}'+
 C+' h3{text-align:center;font-size:27px;font-weight:700;color:#f0d27c;margin:2px 0 4px;letter-spacing:.4px;text-shadow:0 2px 0 rgba(0,0,0,.35),0 0 16px rgba(240,210,124,.35);'+
  'background:linear-gradient(100deg,#d9b55a 0%,#fff1b8 45%,#d9b55a 60%,#b98d2b 100%);background-size:220% 100%;-webkit-background-clip:text;background-clip:text;-webkit-text-fill-color:transparent;animation:awOtShine 5s ease-in-out infinite}'+
 C+' h3+p{text-align:center;color:#9fe3e0!important;font-size:13px;position:relative;padding-bottom:16px;margin-bottom:6px}'+
 C+' h3+p::after{content:"";position:absolute;left:12%;right:12%;bottom:4px;height:10px;background:'+
  'linear-gradient(90deg,transparent,#e4c76b 30%,#e4c76b 70%,transparent) center/100% 1px no-repeat,'+
  'radial-gradient(circle,#35c4c0 0 3px,transparent 3.5px) center/10px 10px no-repeat}'+
 C+' input,'+C+' textarea{background:rgba(5,28,46,.78)!important;border:1px solid rgba(228,199,107,.75)!important;color:#f8f0d6;border-radius:14px!important;box-shadow:inset 0 2px 8px rgba(0,0,0,.35);transition:border-color .2s,box-shadow .2s}'+
 C+' input:focus,'+C+' textarea:focus{outline:none;border-color:#35c4c0!important;box-shadow:0 0 0 3px rgba(53,196,192,.3),inset 0 2px 8px rgba(0,0,0,.35)}'+
 C+' ::placeholder{color:rgba(159,227,224,.6)}'+
 C+' > button{background:linear-gradient(180deg,#f0d27c,#c99a2e)!important;color:#1a1305!important;border:1px solid #fff0b0;border-radius:14px!important;box-shadow:0 4px 12px rgba(0,0,0,.4);transition:transform .15s,filter .15s}'+
 C+' > button:active{transform:scale(.97);filter:brightness(1.1)}'+
 C+' article{background:linear-gradient(160deg,rgba(14,96,124,.85),rgba(8,44,71,.92))!important;border:1px solid rgba(228,199,107,.6);border-radius:16px!important;position:relative;box-shadow:0 3px 10px rgba(0,0,0,.35);animation:awOtUp .55s ease both}'+
 C+' article:nth-child(2){animation-delay:.08s}'+C+' article:nth-child(3){animation-delay:.16s}'+C+' article:nth-child(n+4){animation-delay:.24s}'+
 C+' article::before{content:"";position:absolute;right:10px;left:10px;top:0;height:2px;background:linear-gradient(90deg,transparent,#e4c76b,transparent)}'+
 C+' article .font-bold{color:#f0d27c}'+
 C+' article button{color:#ff9d8f!important}'+
 '@keyframes awOtIn{from{opacity:0;transform:translateY(10px)}to{opacity:1;transform:none}}'+
 '@keyframes awOtUp{from{opacity:0;transform:translateY(14px)}to{opacity:1;transform:none}}'+
 '@keyframes awOtShine{0%,100%{background-position:100% 0}50%{background-position:0 0}}'+
 '@media (prefers-reduced-motion:reduce){'+C+',h3,'+C+' article{animation:none!important}}'+
 /* dhikr page: no lock notice for normal users */
 '#awDhLock{display:none!important}'+
/* Fathy 42598524: «أورادي شلها» — no home shortcut to the removed screen; AwBridge.openMyAwrad stays for stored data */
'';
var st=document.createElement('style');st.id='awpatch-css';st.textContent=css;document.head.appendChild(st);

try{
 var pw=window.awShowPrayerTimes;
 if(typeof pw==='function'&&!pw._fast){
  var pf=function(){
   var real=window.awAllCards;window.awAllCards=function(){return[]};
   try{pw.apply(this,arguments);}finally{window.awAllCards=real;}
   setTimeout(function(){requestAnimationFrame(function(){try{
    var cs=[];try{cs=real()||[]}catch(e){}
    var lk=awSafeRead(AW_PRAYER_LINKS_KEY,{});var h={};
    var sels=document.querySelectorAll('select[id^="awLink_"]');
    for(var i=0;i<sels.length;i++){var k=sels[i].id.slice(7),cur=String(lk[k]||''),o='<option value="">بدون ورد</option>';
     for(var j=0;j<cs.length;j++){var x=cs[j];o+='<option value="'+String(x.card.id).replace(/"/g,'')+'"'+(cur===String(x.card.id)?' selected':'')+'>'+String(x.card.text).replace(/</g,'').slice(0,40)+'</option>';}
     sels[i].innerHTML=o;}
   }catch(e){}});},30);
  };
  pf._fast=1;window.awShowPrayerTimes=pf;
 }
}catch(e){}
})();
