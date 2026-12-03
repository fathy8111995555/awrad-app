(function(T){
  function hsv(r,g,b){var mx=Math.max(r,g,b),mn=Math.min(r,g,b),d=mx-mn,h=0;
    if(d>0){if(mx==r)h=((g-b)/d)%6;else if(mx==g)h=(b-r)/d+2;else h=(r-g)/d+4;h*=60;if(h<0)h+=360;}
    return [h,mx==0?0:d/mx,mx/255];}
  function lerp(a,b,f){return [a[0]+(b[0]-a[0])*f,a[1]+(b[1]-a[1])*f,a[2]+(b[2]-a[2])*f,a[3]+(b[3]-a[3])*f];}
  function mapc(r,g,b,a){
    var h=hsv(r,g,b),H=h[0],S=h[1],V=h[2],out;
    if(S>0.35&&H>=28&&H<=62&&V<0.3){out=T.dark?T.dk:T.lt;}
    else if(S>0.35&&H>=28&&H<=62){var f=Math.min(1,V/0.9);
      if(T.dark){out=lerp([0,0,0,255],T.accent,0.25+0.75*f);}
      else{var lt=lerp(T.accent,[242,223,162,255],0.55);out=lerp(T.accent,lt,1-f);} }
    else if(S<0.05&&V<0.03){return null;}
    else if(V>=0.5&&S<0.3&&V>0.8){out=T.text;}
    else if(V>=0.5&&S<0.55&&H>=130&&H<=260){out=T.dim;}
    else if(V<0.5&&!(S>0.45&&(H<20||H>330))){
      if(V<=0.12)out=T.s0;else if(V<=0.23)out=lerp(T.s0,T.s1,(V-0.12)/0.11);
      else if(V<=0.40)out=lerp(T.s1,T.s2,(V-0.23)/0.17);else out=T.s2;}
    else return null;
    var al=a>=0.94?out[3]/255:Math.min(a,out[3]/255);
    return 'rgba('+Math.round(out[0])+','+Math.round(out[1])+','+Math.round(out[2])+','+al.toFixed(3)+')';
  }
  var RX=/#([0-9a-fA-F]{8}|[0-9a-fA-F]{6}|[0-9a-fA-F]{3})\b|rgba?\(\s*(\d+)[ ,]+(\d+)[ ,]+(\d+)(?:[ ,\/]+([\d.]+))?\s*\)/g;
  function conv(v){return v.replace(RX,function(m,hx,r,g,b,a){
    var R,G,B,A=1;
    if(hx){if(hx.length==3){R=parseInt(hx[0]+hx[0],16);G=parseInt(hx[1]+hx[1],16);B=parseInt(hx[2]+hx[2],16);}
      else{R=parseInt(hx.substr(0,2),16);G=parseInt(hx.substr(2,2),16);B=parseInt(hx.substr(4,2),16);if(hx.length==8)A=parseInt(hx.substr(6,2),16)/255;}}
    else{R=+r;G=+g;B=+b;if(a!==undefined)A=+a;}
    var o=mapc(R,G,B,A);return o||m;});}
  var st=window.__awSkin;
  if(!st){st=window.__awSkin={items:[]};
    function walk(rules){for(var i=0;i<rules.length;i++){var r=rules[i];
      if(r.style){for(var k=0;k<r.style.length;k++){var n=r.style[k],v=r.style.getPropertyValue(n);
        if(v&&/#[0-9a-fA-F]{3}|rgb/.test(v)){RX.lastIndex=0;st.items.push([r.style,n,v,r.style.getPropertyPriority(n)]);}}}
      else if(r.cssRules)walk(r.cssRules);}}
    for(var s=0;s<document.styleSheets.length;s++){try{walk(document.styleSheets[s].cssRules);}catch(e){}}
  }
  for(var i=0;i<st.items.length;i++){var it=st.items[i];
    it[0].setProperty(it[1],T.off?it[2]:conv(it[2]),it[3]);}
  function inl(el){var v=el.getAttribute&&el.getAttribute('style');if(!v)return;
    if(el.__awo===undefined){if(!/#[0-9a-fA-F]{3}|rgb/.test(v)){el.__awo=null;return;}el.__awo=v;}
    if(el.__awo===null)return;
    var nv=T.off?el.__awo:conv(el.__awo);if(v!==nv){el.__awm=1;el.setAttribute('style',nv);}}
  function inlAll(root){var l=root.querySelectorAll('[style]');for(var i=0;i<l.length;i++)inl(l[i]);}
  function rg(c){return 'rgb('+c[0]+','+c[1]+','+c[2]+')';}
  var se=document.getElementById('__awhs');if(!se){se=document.createElement('style');se.id='__awhs';document.head.appendChild(se);}
  se.textContent=(T.off||T.dark)?'':'#awToolsModal .awp-head{background:'+rg(T.s0)+'!important;backdrop-filter:none!important}#awToolsModal .awp-ttl{color:'+rg(T.text)+'!important}#awToolsModal .awp-back,#awToolsModal .awp-menu{background:'+rg(T.s2)+'!important;border-color:'+rg(T.accent)+'!important;color:'+rg(T.text)+'!important}';
  window.__awInl=inlAll;
  inlAll(document);
  if(!window.__awMo&&window.MutationObserver){var tm=null;
    window.__awMo=new MutationObserver(function(){if(window.__awT&&window.__awT.off)return;clearTimeout(tm);tm=setTimeout(function(){
      var l=document.querySelectorAll('[style]');for(var i=0;i<l.length;i++){var e=l[i];
        if(e.__awo===undefined){inl(e);}
        else if(e.__awo!==null&&e.__awm!==1){/* page changed style itself */var cur=e.getAttribute('style');var mapped=conv(e.__awo);if(cur!==mapped){e.__awo=cur;inl(e);}}
        e.__awm=0;}},250);});
    window.__awMo.observe(document.body,{childList:true,subtree:true,attributes:true,attributeFilter:['style']});}
  window.__awT=T;
  if(!T.off){var bg=T.bg;document.documentElement.style.setProperty('background-color',bg,'important');}
  else document.documentElement.style.removeProperty('background-color');
})
