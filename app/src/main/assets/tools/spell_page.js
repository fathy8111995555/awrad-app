/* المدقق الموحّد على الصفحة الحالية — نفس محرك التطبيق الجديد ونفس قواعده.
   المرحلة الأولى (بلا إنترنت): توثيق النص الظاهر ضد مصادر التطبيق نفسها
   (المصحف + الأذكار، محمّلة من spell_corpus.js) ومقارنته حرفًا حرفًا بالرسم
   الأصلي؛ كل فرق يظهر بلون أحمر مع قبل/بعد، والصواب هو نص المصدر كما هو —
   لا يولَّد أي نص، ولا يُطبَّق أي تصحيح إلا بضغطة «اعتمد» على العنصر نفسه.
   المرحلة الثانية (اختيارية، LanguageTool عبر الإنترنت): لا تعمل إلا بزر منفصل
   صريح يذكر اسم الخدمة وأن نص الصفحة يُرسل إليها، وبعد ضغط تأكيد ثانٍ؛ تفحص
   فقط ما لم يوثَّق ضد مصدر، واقتراحاتها بالكهرماني لأنها تقدير محرك آلي.
   الفحص المحلي لا يستعمل الشبكة إطلاقًا.
   لا يوجد أي تصحيح جماعي ولا تلقائي في أي مكان.
   لا يعمل على صناديق القرآن (QSEL) ولا يرسلها. في الصفحات المقروءة التطبيق
   عرض مؤقت لا يمس النص المحفوظ؛ في حقول الكتابة يُطبَّق فعليًا عبر input. */
(function(){
if(window.awSpellPage)return;
var SP=null;
var QSEL='.trq-quran-text,.trq-surah-box,#quranTextBody,.quran-clean-text,[data-quran="1"]';
function arN(n){return String(n).replace(/[0-9]/g,function(c){return '٠١٢٣٤٥٦٧٨٩'[+c]})}
function stripT(s){return String(s||'').replace(/[ـً-ْٰ]/g,'')}
function esc(s){return String(s).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/"/g,'&quot;')}
function rootEl(){var t=document.getElementById('awToolContent');if(t&&(t.textContent||'').trim())return t;return document.body}
function ceRoot(n){var e=n.parentElement;return e?e.closest('[contenteditable="true"],[contenteditable=""]'):null}

/* ---------- محرك التوثيق: نقل حرفي لمنطق Verify.java ---------- */
var CORP=null;
function nrm(c){
  var o=c.codePointAt(0);
  if(c==='ـ'||(o>=0x064B&&o<=0x0652)||o===0x0670||(o>=0x06D6&&o<=0x06ED))return '';
  if(c==='أ'||c==='إ'||c==='آ'||c==='ٱ')return 'ا';
  if(c==='ى')return 'ي';
  if(c==='ة')return 'ه';
  if((o>=0x0621&&o<=0x063A)||(o>=0x0641&&o<=0x064A)||(o>=0x066E&&o<=0x06D3))return c;
  return ' ';
}
/* يعيد {nw,ow,po}: كلمات مطبعة، كلمات أصلية بالرسم، إزاحة بداية كل كلمة — مثل words() في Verify */
function wordsMap(s){
  var nb='',map=[],ni=0,last=true,i;
  for(i=0;i<s.length;i++){
    var n=nrm(s[i]);
    if(n==='')continue;
    if(n===' '){if(!last){nb+=' ';map[ni++]=i;last=true}}
    else{nb+=n;map[ni++]=i;last=false}
  }
  map[ni]=s.length;
  var nw=nb.trim().split(' ');
  if(!nw.length||!nw[0])return null;
  var ow=[],po=[],pos=0;
  for(i=0;i<nw.length;i++){
    var idx=nb.indexOf(nw[i],pos);
    po.push(map[idx]);ow.push(s.slice(map[idx],map[idx+nw[i].length]));
    pos=idx+nw[i].length;
  }
  return {nw:nw,ow:ow,po:po};
}
function buildCorpus(){
  if(CORP)return CORP;
  CORP={entries:[],shingle:{}};
  var data=window.AW_SPELL_CORPUS||[];
  for(var d=0;d<data.length;d++){
    var w=wordsMap(data[d][1]);
    if(!w||w.nw.length<4)continue;
    var e={nw:w.nw,ow:w.ow,label:data[d][0]};
    var ei=CORP.entries.length;
    CORP.entries.push(e);
    for(var k=0;k+4<=e.nw.length;k++){
      var key=e.nw.slice(k,k+4).join('');
      var l=CORP.shingle[key]||(CORP.shingle[key]=[]);
      if(l.length<64)l.push([ei,k]);
    }
  }
  return CORP;
}
/* يعيد {fixes:[{start,end,wrong,right,source}],spans:[[a,b]]} بإزاحات text */
function verifyText(text){
  var res={fixes:[],spans:[]};
  var c=buildCorpus();
  if(!c.entries.length)return res;
  var w=wordsMap(text);
  if(!w)return res;
  var pw=w.nw,ow=w.ow,po=w.po,N=pw.length,spans=[],seen={},i;
  for(i=0;i+4<=N;i++){
    var hits=c.shingle[pw.slice(i,i+4).join('')];
    if(!hits)continue;
    for(var h=0;h<hits.length;h++){
      var en=c.entries[hits[h][0]],ps=i,cs=hits[h][1];
      while(ps-1>=0&&cs-1>=0&&pw[ps-1]===en.nw[cs-1]){ps--;cs--}
      var pe=i+4,ce=hits[h][1]+4;
      while(pe<N&&ce<en.nw.length&&pw[pe]===en.nw[ce]){pe++;ce++}
      var key=ps+':'+pe+':'+hits[h][0];
      if(pe-ps>=6&&!seen[key]){seen[key]=1;spans.push([ps,pe,cs,hits[h][0]])}
    }
  }
  spans.sort(function(a,b){return (b[1]-b[0])-(a[1]-a[0])});
  var used=new Array(N).fill(false),sel=[];
  spans.forEach(function(sp){
    for(var k=sp[0];k<sp[1];k++)if(used[k])return;
    for(k=sp[0];k<sp[1];k++)used[k]=true;
    sel.push(sp);
  });
  sel.sort(function(a,b){return a[0]-b[0]});
  var merged=[];
  sel.forEach(function(sp){
    if(merged.length){
      var l=merged[merged.length-1];
      var gapP=sp[0]-l[1],gapC=sp[2]-(l[2]+(l[1]-l[0]));
      if(sp[3]===l[3]&&gapP>=0&&gapP<=3&&gapC===gapP){l[1]=sp[1];return}
    }
    merged.push(sp.slice());
  });
  merged.forEach(function(m){
    var en=c.entries[m[3]],ps=m[0],pe=m[1],cs=m[2],clen=pe-ps;
    if(cs+clen>en.nw.length)return;
    res.spans.push([po[ps],po[pe-1]+ow[pe-1].length]);
    var ii=0;
    while(ii<clen){
      if(ow[ps+ii]!==en.ow[cs+ii]){
        var j=ii;
        while(j+1<clen&&ow[ps+j+1]!==en.ow[cs+j+1])j++;
        var st=po[ps+ii],en2=po[ps+j]+ow[ps+j].length;
        var wrongT=text.slice(st,en2),rightT=en.ow.slice(cs+ii,cs+j+1).join(' ');
        res.fixes.push({start:st,end:en2,wrong:wrongT,right:rightT,source:en.label,
          tsh:wrongT!==rightT&&stripT(wrongT)===stripT(rightT)});
        ii=j+1;
      }else ii++;
    }
  });
  res.fixes.sort(function(a,b){return a.start-b.start});
  var ded=[],le=-1;
  res.fixes.forEach(function(f){if(f.start>=le){ded.push(f);le=f.end}});
  res.fixes=ded;
  return res;
}

/* ---------- واجهة العرض ---------- */
function bar(){
  var b=document.getElementById('spBar');
  if(!b){
    b=document.createElement('div');b.id='spBar';
    b.style.cssText='position:fixed;left:8px;right:8px;bottom:8px;z-index:99999;background:#1e293b;color:#e2e8f0;border:1px solid #475569;border-radius:14px;padding:8px 10px;display:flex;align-items:center;gap:8px;direction:rtl;box-shadow:0 6px 24px rgba(0,0,0,.45)';
    b.innerHTML='<span id="spStat" style="flex:1;font-size:12.5px;line-height:1.6"></span>'+
      '<button id="spX" style="background:#334155;color:#cbd5e1;border:0;border-radius:10px;padding:7px 10px;font-size:13px">إنهاء الجلسة</button>';
    document.body.appendChild(b);
    b.querySelector('#spX').onclick=endSession;
  }
  return b;
}
function pop(){
  var p=document.getElementById('spPop');
  if(!p){
    p=document.createElement('div');p.id='spPop';
    p.style.cssText='position:fixed;left:8px;right:8px;bottom:62px;z-index:99999;background:#0f172a;color:#e2e8f0;border:1px solid #475569;border-radius:14px;padding:10px 12px;direction:rtl;box-shadow:0 6px 24px rgba(0,0,0,.45)';
    document.body.appendChild(p);
  }
  return p;
}
function stat(t){var s=document.getElementById('spStat');if(s)s.textContent=t}
function styleSrc(sp){
  sp.style.cssText='color:#f87171;font-weight:700;background:rgba(248,113,113,.13);border-bottom:2px solid #ef4444;border-radius:4px;cursor:pointer;padding:0 2px';
}
function styleEng(sp){
  sp.style.cssText='color:#fbbf24;font-weight:700;background:rgba(251,191,36,.12);border-bottom:2px dashed #d97706;border-radius:4px;cursor:pointer;padding:0 2px';
}
function styleTsh(sp){
  sp.style.cssText='color:#2dd4bf;font-weight:700;background:rgba(45,212,191,.12);border-bottom:2px solid #14b8a6;border-radius:4px;cursor:pointer;padding:0 2px';
}
function styleFixBracket(sp){
  sp.style.cssText='color:#34d399;font-weight:700;cursor:pointer;padding:0 2px';
}
function styleFixed(sp){
  sp.style.cssText='color:#34d399;font-weight:700;padding:0 2px';
}
function collect(){
  var segs=[],root=rootEl(),off=0;
  var w=document.createTreeWalker(root,NodeFilter.SHOW_TEXT,{acceptNode:function(n){
    if(!n.nodeValue||!n.nodeValue.trim())return NodeFilter.FILTER_REJECT;
    var e=n.parentElement;if(!e)return NodeFilter.FILTER_REJECT;
    if(e.closest('script,style,button,select,option,#spBar,#spPop,'+QSEL))return NodeFilter.FILTER_REJECT;
    if(e.closest('.sp-flag,.sp-fixed,.sp-fix'))return NodeFilter.FILTER_REJECT;
    if(e.offsetWidth===0&&e.offsetHeight===0)return NodeFilter.FILTER_REJECT;
    return NodeFilter.FILTER_ACCEPT;
  }});
  var n;
  while(n=w.nextNode()){
    var ce=!!ceRoot(n),v=n.nodeValue,p=0;
    while(p<v.length){
      var l=Math.min(8000,v.length-p);
      segs.push({kind:'node',node:n,nodeOff:p,ce:ce,gstart:off,len:l});
      off+=l+1;p+=l;
    }
  }
  var fs=root.querySelectorAll('textarea,input');
  for(var i=0;i<fs.length;i++){
    var f=fs[i],ty=(f.getAttribute('type')||'text').toLowerCase();
    if(f.disabled||f.readOnly)continue;
    if(f.tagName!=='TEXTAREA'&&['text','search','url','email','password'].indexOf(ty)<0)continue;
    if(f.closest('#spBar,#spPop'))continue;
    if(f.offsetWidth===0&&f.offsetHeight===0)continue;
    if(!f.value||!f.value.trim())continue;
    segs.push({kind:'field',el:f,gstart:off,len:f.value.length,origVal:f.value});
    off+=f.value.length+1;
  }
  for(var k=0;k<segs.length;k++)segs[k]._si=k;
  return segs;
}
function segText(s){return s.kind==='node'?s.node.nodeValue.substr(s.nodeOff,s.len):s.el.value}
function chunkSegs(segs){
  var chunks=[],cur=[],len=0,base=0;
  segs.forEach(function(s){
    if(len+s.len>18000&&cur.length){chunks.push({segs:cur,base:base});base+=len;cur=[];len=0}
    cur.push(s);len+=s.len+1;
  });
  if(cur.length)chunks.push({segs:cur,base:base});
  return chunks;
}
function findSpan(i){return document.querySelector('.sp-flag[data-spi="'+i+'"],.sp-fixed[data-spi="'+i+'"]')}
function findFix(i){return document.querySelector('.sp-fix[data-spi="'+i+'"]')}
function showWord(i){
  var m=SP&&SP.matches[i];if(!m||m.applied!=null||m.ignored)return;
  var p=pop(),h='';
  if(m.kind==='tsh'){
    h+='<div style="font-size:11.5px;color:#2dd4bf;margin-bottom:4px">فرق تشكيل موثّق عن نص المصدر — '+esc(m.source)+'</div>';
    h+='<div style="font-size:13px;margin-bottom:2px">الموجود: <b style="color:#2dd4bf">'+esc(m.orig)+'</b></div>';
    h+='<div style="font-size:13px;margin-bottom:8px">التصحيح (إزالة التشكيل فقط): <b style="color:#34d399">'+esc(m.reps[0])+'</b></div>';
  }else if(m.kind==='src'){
    h+='<div style="font-size:11.5px;color:#94a3b8;margin-bottom:4px">فرق موثّق عن نص المصدر — '+esc(m.source)+'</div>';
    h+='<div style="font-size:13px;margin-bottom:2px">الموجود: <b style="color:#f87171">'+esc(m.orig)+'</b></div>';
    h+='<div style="font-size:13px;margin-bottom:8px">نص المصدر: <b style="color:#34d399">'+esc(m.reps[0])+'</b></div>';
  }else{
    h+='<div style="font-size:11.5px;color:#d97706;margin-bottom:4px">اقتراح محرك آلي (غير موثّق بمصدر)'+(m.message?' — '+esc(m.message):'')+'</div>';
    h+='<div style="font-size:13px;margin-bottom:2px">الكلمة: <b style="color:#fbbf24">'+esc(m.orig)+'</b></div>';
    if(m.reps.length){
      h+='<div style="font-size:11.5px;color:#94a3b8;margin:4px 0">اختر البديل ثم اعتمد:</div><div style="display:flex;flex-wrap:wrap;gap:6px;margin-bottom:6px">';
      m.reps.slice(0,4).forEach(function(r,ri){h+='<button data-spc="'+i+'" data-spv="'+ri+'" class="spCand" style="background:#1e293b;color:#e2e8f0;border:1px solid #475569;border-radius:9px;padding:5px 12px;font-size:13px">'+esc(r)+'</button>'});
      h+='</div>';
    }else h+='<div style="font-size:11px;color:#64748b;margin-bottom:6px">لا اقتراح جاهز لهذه الكلمة</div>';
  }
  h+='<div style="display:flex;gap:8px;justify-content:flex-start">';
  if(m.reps.length)h+='<button id="spOk" style="background:#065f46;color:#d1fae5;border:0;border-radius:10px;padding:7px 16px;font-weight:700;font-size:13px">اعتمد</button>';
  h+='<button id="spNo" style="background:#334155;color:#cbd5e1;border:0;border-radius:10px;padding:7px 14px;font-size:13px">تجاهل</button></div>';
  p.innerHTML=h;p.style.display='';
  m._cand=0;
  Array.prototype.forEach.call(p.querySelectorAll('.spCand'),function(b){
    b.onclick=function(){
      m._cand=+b.getAttribute('data-spv');
      Array.prototype.forEach.call(p.querySelectorAll('.spCand'),function(x){x.style.background='#1e293b'});
      b.style.background='#065f46';
    };
  });
  var ok=p.querySelector('#spOk');
  if(ok)ok.onclick=function(){applyOne(i,m.reps[m._cand||0]);p.style.display='none'};
  p.querySelector('#spNo').onclick=function(){ignoreOne(i);p.style.display='none'};
}
function applyOne(i,val){
  var m=SP&&SP.matches[i];if(!m||m.applied!=null)return;
  m.applied=val;SP.fixed++;
  var br0=findFix(i);if(br0)br0.parentNode.removeChild(br0);
  if(m.seg.kind==='node'){
    var sp=findSpan(i);
    if(sp){sp.textContent=val;sp.className='sp-fixed';styleFixed(sp);sp.onclick=null}
    if(m.seg.ce){var c=ceRoot(m.seg.node);if(c)c.dispatchEvent(new Event('input',{bubbles:true}))}
  }else{
    var el=m.seg.el,d=el._spDelta||0;
    el.value=el.value.slice(0,m.loc+d)+val+el.value.slice(m.loc+m.len+d);
    el._spDelta=d+val.length-m.len;
    el.dispatchEvent(new Event('input',{bubbles:true}));
  }
  stat('اعتمدتَ تصحيحًا واحدًا'+(m.seg.kind==='node'&&!m.seg.ce?' (عرض مؤقت لا يمس النص المحفوظ)':'')+' — باقي الملاحظات '+arN(SP.matches.filter(function(x){return x.applied==null&&!x.ignored&&!x.hidden}).length));
}
function ignoreOne(i){
  var m=SP&&SP.matches[i];if(!m)return;
  m.ignored=true;
  var br0=findFix(i);if(br0)br0.parentNode.removeChild(br0);
  if(m.seg.kind==='node'){
    var sp=findSpan(i);
    if(sp){unwrap(sp,m.orig)}
  }
  stat('تجاهلت الملاحظة — باقي الملاحظات '+arN(SP.matches.filter(function(x){return x.applied==null&&!x.ignored&&!x.hidden}).length));
}
function unwrap(sp,txt){
  var t=document.createTextNode(txt);
  if(sp.parentNode){sp.parentNode.replaceChild(t,sp);if(t.parentNode&&t.parentNode.normalize)t.parentNode.normalize()}
}
function clearMarks(){
  var fixes=document.querySelectorAll('.sp-fix');
  Array.prototype.forEach.call(fixes,function(br){if(br.parentNode)br.parentNode.removeChild(br)});
  var flags=document.querySelectorAll('.sp-flag,.sp-fixed');
  Array.prototype.forEach.call(flags,function(sp){
    var m=SP&&SP.matches[+sp.getAttribute('data-spi')];
    if(m&&sp.className==='sp-fixed'){
      if(m.seg.kind==='node'&&m.seg.ce){unwrap(sp,sp.textContent);var c=ceRoot(m.seg.node);if(c)c.dispatchEvent(new Event('input',{bubbles:true}))}
      else unwrap(sp,m.orig);
    }else unwrap(sp,sp.textContent);
  });
}
function closeAll(){
  clearMarks();
  var b=document.getElementById('spBar');if(b)b.parentNode.removeChild(b);
  var p=document.getElementById('spPop');if(p)p.parentNode.removeChild(p);
  SP=null;
}
function mark(){
  var order=[];
  SP.matches.forEach(function(m,i){if(m.seg.kind==='node')order.push(i)});
  order.sort(function(a,b){var ma=SP.matches[a],mb=SP.matches[b];return ma.seg._si-mb.seg._si||mb.loc-ma.loc});
  order.forEach(function(i){
    var m=SP.matches[i];
    try{
      var r=document.createRange();
      r.setStart(m.seg.node,m.loc);r.setEnd(m.seg.node,m.loc+m.len);
      var sp=document.createElement('span');sp.className='sp-flag';sp.setAttribute('data-spi',i);
      if(m.kind==='src')styleSrc(sp);else if(m.kind==='tsh')styleTsh(sp);else styleEng(sp);
      r.surroundContents(sp);
      sp.onclick=function(){showWord(i)};
      /* قوس أخضر بجانب الكلمة فيه التصحيح؛ ضغطته تعتمده فورًا */
      if(m.reps.length){
        var br=document.createElement('span');br.className='sp-fix';br.setAttribute('data-spi',i);
        br.textContent=' ['+m.reps[0]+']';styleFixBracket(br);
        sp.parentNode.insertBefore(br,sp.nextSibling);
        br.onclick=function(ev){ev.stopPropagation();applyOne(i,m.reps[0]);var pp=document.getElementById('spPop');if(pp)pp.style.display='none'};
      }
    }catch(e){m.hidden=true}
  });
}
function showFieldChips(){
  var ms=SP.matches.map(function(m,i){return m.seg.kind==='field'&&m.applied==null&&!m.ignored?i:-1}).filter(function(i){return i>=0});
  if(!ms.length)return;
  var p=pop();
  var h='<div style="font-size:12px;color:#94a3b8;margin-bottom:6px">ملاحظات في حقول الكتابة (اعتمادها يطبق فعليًا) — كل واحدة تُراجع وحدها:</div><div style="display:flex;flex-wrap:wrap;gap:6px">';
  ms.forEach(function(i){
    var m=SP.matches[i],col=m.kind==='src'?'#f87171':'#fbbf24',bd=m.kind==='src'?'#ef4444':'#d97706';
    h+='<button data-spf="'+i+'" style="background:rgba(248,113,113,.12);color:'+col+';border:1px solid '+bd+';border-radius:9px;padding:4px 10px;font-size:12.5px">'+esc(m.orig)+'</button>';
  });
  h+='</div><div style="text-align:left;margin-top:6px"><button id="spPopX" style="background:none;border:0;color:#94a3b8;font-size:12px">إخفاء</button></div>';
  p.innerHTML=h;p.style.display='';
  p.querySelector('#spPopX').onclick=function(){p.style.display='none'};
  Array.prototype.forEach.call(p.querySelectorAll('[data-spf]'),function(b){b.onclick=function(){showWord(+b.getAttribute('data-spf'))}});
}
/* تحميل المصادر عند الحاجة — وسوم script من مجلد الأصول نفسه (مسموح في WebView
   بخلاف XHR)، وتسلسليًا حتى يكتمل التجميع قبل المقارنة. عند التعذر يُكمَل
   الفحص النثري وحده وتُعلَم الحالة. */
var CORP_LOAD=null;
function ensureCorpus(cb){
  if(window.AW_SPELL_CORPUS){cb(true);return}
  if(CORP_LOAD){CORP_LOAD.then(cb);return}
  var files=['spell_corpus_a.js','spell_corpus_b.js','spell_corpus_c.js'];
  var ok=true,chain=Promise.resolve();
  files.forEach(function(f){
    chain=chain.then(function(){
      return new Promise(function(res){
        var sc=document.createElement('script');
        sc.src=f;
        sc.onload=function(){res()};
        sc.onerror=function(){ok=false;res()};
        document.head.appendChild(sc);
      });
    });
  });
  CORP_LOAD=chain.then(function(){var done=!!window.AW_SPELL_CORPUS&&ok;cb(done);return done});
}
/* «إنهاء الجلسة»: بعد تصحيحات معتمدة يذكّر بالنشر حتى يصل التحديث باقي المستخدمين */
function endSession(){
  if(!SP){closeAll();return}
  var n=SP.matches.filter(function(m){return m.applied!=null}).length;
  if(!n){closeAll();return}
  var p=pop();
  var canPub=!!(window.AwBridge&&typeof window.AwBridge.publish==='function');
  var h='<div style="font-size:13px;line-height:1.8;margin-bottom:8px">اعتمدتَ '+arN(n)+' تصحيحًا في هذه الجلسة. '
    +'ما كان في حقول الكتابة حُفظ في جهازك، وما كان في نص معروض فهو عرض مؤقت. '
    +'ولكي يصل التحديث إلى المستخدمين على الإصدارات الأخرى يُحفظ ويُنشر من شاشة النشر (قائمة النجمة ← «حفظ التعديلات في النسخة بالكامل»).</div>';
  h+='<div style="display:flex;gap:8px">';
  if(canPub)h+='<button id="spPub" style="background:#065f46;color:#d1fae5;border:0;border-radius:10px;padding:7px 14px;font-weight:700;font-size:13px">فتح شاشة النشر</button>';
  h+='<button id="spEnd" style="background:#334155;color:#cbd5e1;border:0;border-radius:10px;padding:7px 14px;font-size:13px">إنهاء الجلسة</button></div>';
  p.innerHTML=h;p.style.display='';
  var pb=p.querySelector('#spPub');if(pb)pb.onclick=function(){try{window.AwBridge.publish()}catch(e){}};
  p.querySelector('#spEnd').onclick=closeAll;
}
function run(withLT){
  if(withLT===true){clearMarks();var pp=document.getElementById('spPop');if(pp)pp.parentNode.removeChild(pp);var ol=document.getElementById('spLT');if(ol)ol.remove()}
  else closeAll();
  bar();
  var segs=collect(),text=segs.map(segText).join('\n');
  if(!text.trim()){stat('لا نص ظاهرًا في هذه الصفحة');return}
  SP={segs:segs,matches:[],fixed:0,skippedT:0,verified:0,total:0,useLT:withLT===true};
  stat('جارٍ تحميل مصادر التوثيق…');
  ensureCorpus(function(corpOk){runScan(text,segs,corpOk)});
}
function runScan(text,segs,corpOk){
  /* المرحلة ١: التوثيق ضد مصادر التطبيق — محلي بلا إنترنت */
  var vr=corpOk?verifyText(text):{fixes:[],spans:[]};
  SP.total=vr.spans.length;
  vr.fixes.forEach(function(f){
    var g=f.start,g2=f.end,seg=null;
    for(var k=0;k<segs.length;k++){var s=segs[k];if(g>=s.gstart&&g2<=s.gstart+s.len){seg=s;break}}
    if(!seg)return;
    SP.matches.push({kind:f.tsh?'tsh':'src',seg:seg,loc:(g-seg.gstart)+(seg.kind==='node'?seg.nodeOff:0),
      len:g2-g,orig:text.slice(g,g2),reps:f.tsh?[stripT(f.wrong)]:[f.right],source:f.source,message:'',applied:null});
    SP.verified++;
  });
  /* المرحلة ٢ (اختيارية): LanguageTool لا تعمل تلقائيًا أبدًا — فقط بزر صريح يوافق عليه المستخدم */
  SP.vr=vr;SP.text=text;SP.corpOk=corpOk;
  if(SP.useLT){runLT();return}
  finishStage(corpOk?'':'تعذّر تحميل مصادر التوثيق — الفحص المحلي غير مكتمل');
  offerLT();
}
function offerLT(){
  var b=bar(),old=document.getElementById('spLT');if(old)old.remove();
  var btn=document.createElement('button');btn.id='spLT';
  btn.style.cssText='background:#78350f;color:#fde68a;border:0;border-radius:10px;padding:7px 10px;font-size:12.5px';
  btn.textContent='فحص نثري عبر LanguageTool (يُرسل نص الصفحة)';
  btn.onclick=function(){confirmLT(btn)};
  b.insertBefore(btn,document.getElementById('spX'));
}
function confirmLT(btn){
  if(!SP)return;
  var n=0;chunkSegs(SP.segs).forEach(function(){n++});
  btn.textContent='أوافق وأرسل إلى LanguageTool';
  btn.style.background='#991b1b';btn.style.color='#fee2e2';
  stat('سيُرسل نص هذه الصفحة (بعد حجب المقاطع الموثّقة) عبر الإنترنت إلى خدمة LanguageTool العامة (api.languagetool.org) على '+arN(n)+' دفعة، كل دفعة أقل من ٢٠ كيلوبايت. لا يُرسل شيء قبل ضغطك الزر الأحمر. للإلغاء اضغط إغلاق.');
  btn.onclick=function(){btn.remove();run(true)};
}
function runLT(){
  if(!SP)return;
  var segs=SP.segs,vr=SP.vr,corpOk=SP.corpOk;
  if(navigator.onLine===false){finishStage('لا يوجد اتصال — لم يُرسل شيء إلى LanguageTool');offerLT();return}
  stat('جارٍ إرسال نص الصفحة إلى LanguageTool وفحصه…');
  var chunks=chunkSegs(segs),chain=Promise.resolve();
  chunks.forEach(function(ch){
    chain=chain.then(function(){
      /* حجب النطاقات الموثقة داخل هذه الدفعة */
      var parts=ch.segs.map(segText);
      var txt=parts.join('\n');
      var arr=txt.split('');
      vr.spans.forEach(function(sp){
        var a=sp[0]-ch.base,b=sp[1]-ch.base;
        for(var k=Math.max(0,a);k<Math.min(arr.length,b);k++)if(arr[k]!=='\n')arr[k]=' ';
      });
      var masked=arr.join('');
      return fetch('https://api.languagetool.org/v2/check',{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded'},body:'language=ar&text='+encodeURIComponent(masked)})
      .then(function(r){if(!r.ok)throw new Error('HTTP '+r.status);return r.json()})
      .then(function(j){
        (j.matches||[]).forEach(function(m){
          if(!m||typeof m.offset!=='number'||!m.length)return;
          var g=ch.base+m.offset,g2=g+m.length,seg=null;
          for(var k=0;k<ch.segs.length;k++){var s=ch.segs[k];if(g>=s.gstart&&g2<=s.gstart+s.len){seg=s;break}}
          if(!seg)return;
          var orig=segText(seg).substr(g-seg.gstart,m.length);
          var reps=(m.replacements||[]).map(function(r){return r.value}).filter(Boolean);
          if(reps.length&&reps.every(function(v){return stripT(v)===stripT(orig)})){SP.skippedT++;return}
          SP.matches.push({kind:'eng',seg:seg,loc:(g-seg.gstart)+(seg.kind==='node'?seg.nodeOff:0),len:m.length,orig:orig,reps:reps,message:m.message||'',applied:null});
        });
      });
    });
  });
  chain.then(function(){finishStage('اكتمل فحص LanguageTool (مُرسل بموافقتك)')}).catch(function(e){
    finishStage('تعذّر فحص LanguageTool — عُرض التوثيق ضد المصادر فقط')
  });
}
function finishStage(note){
  if(!SP)return;
  var pending=SP.matches.filter(function(m){return m.applied==null&&!m.ignored&&!m.hidden}).length;
  if(!SP.matches.length){
    stat('انتهى الفحص: لا ملاحظات — النص سليم ✔'+(SP.skippedT?' (تجاهلنا '+arN(SP.skippedT)+' فرق تشكيل فقط)':'')+(note?' · '+note:''));
    return;
  }
  mark();
  var srcN=SP.matches.filter(function(m){return m.kind==='src'}).length;
  var tshN=SP.matches.filter(function(m){return m.kind==='tsh'}).length;
  var engN=SP.matches.length-srcN-tshN;
  var msg='انتهى الفحص: '+arN(pending)+' ملاحظة';
  if(srcN)msg+=' — '+arN(srcN)+' موثّقة من مصدر (حمراء)';
  if(tshN)msg+=' — '+arN(tshN)+' فرق تشكيل (تركوازية، تصحيحها إزالة التشكيل فقط)';
  if(engN)msg+=' — '+arN(engN)+' اقتراح محرك آلي (كهرمانية)';
  msg+=' · القوس الأخضر […] بجانب الكلمة يصححها بضغطة، وضغطة الكلمة تعرض قبل/بعد ثم «اعتمد» أو «تجاهل» — لكل ملاحظة على حدة';
  if(SP.skippedT)msg+=' · تجاهلنا '+arN(SP.skippedT)+' فرق تشكيل';
  if(note)msg+=' · '+note;
  stat(msg);
  showFieldChips();
}
window.awSpellPage=function(){run(false)};
})();
