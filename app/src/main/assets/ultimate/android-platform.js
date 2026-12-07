(function(){
'use strict';
function call(path,params){return new Promise(function(resolve,reject){
 var xhr=new XMLHttpRequest();
 var qs=Object.keys(params||{}).map(function(k){return encodeURIComponent(k)+'='+encodeURIComponent(params[k]);}).join('&');
 xhr.open('GET','/'+path+(qs?'?'+qs:''),true);xhr.timeout=60000;
 xhr.onload=function(){if(xhr.status>=200&&xhr.status<300)resolve(xhr.responseText);else reject(new Error(xhr.responseText||('HTTP '+xhr.status)));};
 xhr.onerror=xhr.ontimeout=function(){reject(new Error('Falha na conexão.'));};xhr.send();
});}
var nativeResolve=null;
window.__ultimateNativeClosed=function(result){var resolve=nativeResolve;nativeResolve=null;if(resolve)resolve(result||{action:'back'});};
window.UltimateAndroid={
 nativeAvailable:!!window.UltimateNative,
 image:function(url){url=String(url||'').trim();if(url.indexOf('//')===0)url='https:'+url;return /^https?:\/\//i.test(url)?'/__image?url='+encodeURIComponent(url):url;},
 play:function(data){return new Promise(function(resolve,reject){if(!window.UltimateNative)return reject(new Error('Reprodutor nativo indisponível'));if(nativeResolve)return reject(new Error('Uma reprodução já está aberta'));nativeResolve=resolve;try{UltimateNative.play(JSON.stringify(data));}catch(e){nativeResolve=null;reject(e);}});},
 fetch:function(url){return call('__text',{url:url});},
 request:function(action,args){return window.UltimateCatalog ? window.UltimateCatalog.request(action,args||{}) : Promise.reject(new Error('Catálogo indisponível'));},
 media:function(url,headers){return call('__media',{url:url,headers:JSON.stringify(headers||{})});},
 stop:function(){},
 openBrowser:function(url){if(/^https?:\/\//i.test(url||''))location.href='/__browser?url='+encodeURIComponent(url);}
};
window.close=function(){location.href='/__exit';};
})();

// A real native cast entry point on the selector and in each packaged profile.
(function(){function install(){if(document.getElementById('ultimateCast'))return;if(!window.UltimateNative||!UltimateNative.cast)return;var parent=document.querySelector('header')||document.querySelector('.topbar')||document.querySelector('.home-top');if(!parent)parent=document.body;var button=document.createElement('button');button.id='ultimateCast';button.className='f pill ultimateCast';button.type='button';button.setAttribute('aria-label','Transmitir para a TV · Google Cast ou DLNA');button.title='Transmitir para a TV';button.innerHTML='<svg viewBox="0 0 24 24" width="26" height="26" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><path d="M3 9V4h18v16h-8M3 13a8 8 0 0 1 8 8M3 17a4 4 0 0 1 4 4"/><circle cx="3" cy="21" r="1" fill="currentColor"/></svg>';button.onclick=function(){UltimateNative.cast();};button.style.cssText='display:inline-flex;align-items:center;justify-content:center;flex-shrink:0;min-width:50px;min-height:46px;padding:8px 12px;margin-left:8px;color:#81efdc;background:#18283e;border:1px solid #52687e;border-radius:14px';if(parent===document.body)button.style.cssText+=';position:fixed;top:12px;right:18px;z-index:100';else parent.insertBefore(button,parent.querySelector('#switchProfile'));if(parent===document.body)parent.appendChild(button);button.onfocus=function(){this.style.outline='3px solid #6bead5';};button.onblur=function(){this.style.outline='none';};}
if(document.readyState==='loading')document.addEventListener('DOMContentLoaded',install);else install();})();
