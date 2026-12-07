const fs=require('fs'),path=require('path'),assert=require('assert'),vm=require('vm');
const {JSDOM}=require(process.env.GLOBALVISION_JSDOM || '../../../smart-work/testdeps/node_modules/jsdom');
const assets=path.resolve(__dirname,'../app/src/main/assets/ultimate');
const delay=()=>new Promise(r=>setTimeout(r,20));
(async()=>{
 const dom=new JSDOM(fs.readFileSync(path.join(assets,'lumaplay/index.html'),'utf8'),{url:'https://fonte.example.invalid/lumaplay/index.html',runScripts:'outside-only'}),w=dom.window;
 const closeDom=w.close.bind(w);let requests=[],resolves=[],htmlPlays=0;
 w.HTMLMediaElement.prototype.play=function(){htmlPlays++;return Promise.resolve();};
 w.HTMLMediaElement.prototype.pause=function(){};w.HTMLMediaElement.prototype.load=function(){};
 w.HTMLElement.prototype.scrollIntoView=function(){};
 w.UltimateNative={play:json=>requests.push(JSON.parse(json))};
 w.eval(fs.readFileSync(path.join(assets,'android-platform.js'),'utf8'));
 w.LumaWebOS=w.UltimateAndroid;
 w.LumaWebOS.request=(a,args)=>Promise.resolve(a==='saimo.artwork'?args.items:[]);
 w.LumaMetadata={enrich:x=>Promise.resolve(x),guide:()=>Promise.resolve('Programa atual')};
 let s=fs.readFileSync(path.join(assets,'lumaplay/js/luma.js'),'utf8');
 s=s.replace("home();focusFirst($('nav'));","window.__testStart=start;window.__testHistory=function(){return history;};");
 w.eval(s);
 const movie={id:'movie1',name:'Filme Teste',type:'movie',streams:[{url:'https://fonte.example.invalid/movie.mp4',behaviorHints:{proxyHeaders:{request:{Referer:'https://fonte.example.invalid/'}}}}]};
 w.__testStart(movie,[movie],0);await delay();
 assert.equal(requests.length,1);assert.equal(requests[0].sources[0].behaviorHints.proxyHeaders.request.Referer,'https://fonte.example.invalid/');assert.equal(htmlPlays,0,'Luma must bypass HTML video');
 w.__ultimateNativeClosed({action:'back',position:35,duration:120});await delay();
 assert.equal(w.__testHistory()[0].progress,35,'Native progress must return into existing history');
 w.__testStart(movie,[movie],0);await delay();assert.equal(requests[1].position,35,'Continue watching must use native progress');
 w.__ultimateNativeClosed({action:'back',position:36,duration:120});await delay();
 const parent={id:'series',type:'series',name:'Série Teste'},episodes=[1,2].map(n=>({id:'ep'+n,season:1,episode:n,streams:[{url:'https://fonte.example.invalid/e'+n+'.mp4'}]}));
 w.__testStart(parent,episodes,0);await delay();assert(requests[2].next);w.__ultimateNativeClosed({action:'next',position:90,duration:90});await delay();
 assert.equal(requests.length,4);assert(requests[3].title.includes('E2'));w.__ultimateNativeClosed({action:'back',position:10,duration:100});await delay();
 assert.equal(htmlPlays,0);closeDom();
 // Execute the actual FenixFlix coroutine with its source resolver state.
 const fx=fs.readFileSync(path.join(assets,'fenixflix/js/app.js'),'utf8');
 const helpers=fx.slice(0,fx.indexOf('(function () {'));
 const playback=fx.slice(fx.indexOf('  function webosPlayback(_x0'),fx.indexOf('  window.__smartError'));
 let payload,mediaCalls=0,positions={},backToSources=0;
 const context={Promise,console,_asyncToGenerator:null,window:null,sourceItem:{provider:'fenix'},lastSources:[{url:'https://fonte.example.invalid/fenix.m3u8',name:'HD',headers:{Referer:'https://fonte.example.invalid/'},requestHeaders:{'X-Test':'fixture'},mimeType:'application/x-mpegURL',behaviorHints:{proxyHeaders:{request:{'User-Agent':'TestPlayer'}}}}],S:{full:false},store:{get:()=>17,set:(k,v)=>positions[k]=v},busy:()=>{},toast:()=>{},nextQueueTitle:()=> 'Episódio 2',previousQueueTitle:()=>'',showSourceList:()=>backToSources++,playNextItem:()=>{},playPreviousItem:()=>{},setRect:()=>{},startVideo:()=>{throw Error('Legacy video must not start');},showOsd:()=>{}};
 context.window={UltimateAndroid:{nativeAvailable:true,play:d=>{payload=d;return Promise.resolve({action:'back',position:55});}},SmartWebOS:{media:()=>{mediaCalls++;return Promise.resolve('proxy');}}};context.UltimateAndroid=context.window.UltimateAndroid;
 vm.createContext(context);vm.runInContext(helpers+playback,context);
 await context.webosPlayback(context.lastSources[0],{name:'Filme Fenix',videoId:'tt1',provider:'fenix',type:'movie'});
 assert.equal(payload.sources[0].headers.Referer,'https://fonte.example.invalid/');assert.equal(payload.sources[0].requestHeaders['X-Test'],'fixture');assert.equal(payload.sources[0].mimeType,'application/x-mpegURL');assert(payload.sources[0].behaviorHints.proxyHeaders.request['User-Agent']==='TestPlayer');assert.equal(payload.position,17);assert.equal(mediaCalls,0);assert.equal(positions['pos:https://fonte.example.invalid/fenix.m3u8'],55);assert.equal(backToSources,1);
 // GlobalVision launch path is evaluated from the actual function, preserving source alternatives.
 const gv=fs.readFileSync(path.join(assets,'globalvision/app.js'),'utf8');const play=gv.slice(gv.indexOf('function play(i,s)'),gv.indexOf('function youtube(url)'));
 const nodes={};let launch,stopped=false;
 function node(){return {textContent:'',hidden:false,children:[],appendChild(){},innerHTML:''};}
 const c={Promise,active:0,source:0,playing:false,filtered:[{name:'Canal 1',nanoid:'c1',sources:{streams:['https://fonte.example.invalid/a.m3u8','https://fonte.example.invalid/b.m3u8'],youtube:[]}}],lang:'pt',fav:{},video:{pause(){},removeAttribute(){},load(){},play(){throw Error('HTML must not play');}},$:id=>nodes[id]||(nodes[id]=node()),streams:x=>x.sources.streams,t:s=>s,clear:()=>{},button:()=>node(),stop:()=>stopped=true,showList:()=>{},showOSD:()=>{},focus:()=>{},save:()=>{},youtube:()=>{},window:null,UltimateAndroid:null};
 c.window={UltimateAndroid:{nativeAvailable:true,play:d=>{launch=d;return Promise.resolve({action:'back'});}}};c.UltimateAndroid=c.window.UltimateAndroid;vm.createContext(c);vm.runInContext(play,c);c.play(0,1);await delay();assert.equal(launch.source,1);assert.equal(launch.sources.length,2);assert.equal(launch.live,true);assert(stopped);
 console.log('PASS: all 3 real profile playback paths use native playback; Luma progress/resume and next episode, Fenix headers/source return and progress, GlobalVision alternative sources. HTML video does not start.');
})().catch(e=>{console.error(e);process.exit(1);});
