package com.globalvision.ultimate.android;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.webkit.*;
import android.widget.FrameLayout;
import org.json.JSONObject;
import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Android host for the three intact Ultimate web interfaces. */
public final class MainActivity extends androidx.fragment.app.FragmentActivity {
    private static final String HOST="appassets.androidplatform.net";
    private static final String ORIGIN="https://"+HOST;
    private WebView web;
    private FrameLayout root;
    private MediaRelay relay;
    private ArtworkStore artwork;
    private boolean nativeOpen;
    private View customView;
    private WebChromeClient.CustomViewCallback customCallback;

    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        hideBars();artwork=new ArtworkStore(getCacheDir());
        try{relay=new MediaRelay();}catch(IOException ignored){}
        root=new FrameLayout(this);root.setBackgroundColor(Color.BLACK);
        web=new WebView(this);web.setBackgroundColor(Color.BLACK);
        WebSettings s=web.getSettings();
        s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);s.setAllowContentAccess(false);
        s.setAllowFileAccessFromFileURLs(false);s.setAllowUniversalAccessFromFileURLs(false);
        s.setJavaScriptCanOpenWindowsAutomatically(false);s.setSupportMultipleWindows(false);
        s.setUseWideViewPort(true);s.setLoadWithOverviewMode(true);s.setSupportZoom(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        // Older public IPTV channels can be HTTP. Restrict executable content to packaged assets via CSP.
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        web.setWebViewClient(new WebViewClient(){
            @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest req){
                Uri u=req.getUrl();if(!local(u))return null;
                if(!"GET".equals(req.getMethod()))return error(405,"Method not allowed");
                String path=u.getPath();if(path==null||path.equals("/"))path="/index.html";
                try{
                    if(path.equals("/__image")){
                        ArtworkStore.Image image=artwork.load(u.getQueryParameter("url"));return response(image.mime,null,new ByteArrayInputStream(image.bytes),Collections.singletonMap("Cache-Control","private, max-age=86400"));
                    }
                    if(path.equals("/__text")){
                        String url=u.getQueryParameter("url");if(url==null||HOST.equalsIgnoreCase(Network.checked(url).getHost()))throw new IOException("URL inválida");
                        return response("text/plain","UTF-8",new ByteArrayInputStream(Network.text(url)),Collections.singletonMap("Cache-Control","no-store"));
                    }
                    if(path.equals("/__media")){
                        if(relay==null)throw new IOException("Reproductor no disponible");
                        String url=u.getQueryParameter("url");String raw=u.getQueryParameter("headers");
                        JSONObject json=new JSONObject(raw==null?"{}":raw);Map<String,String> headers=new LinkedHashMap<>();
                        Iterator<String> names=json.keys();while(names.hasNext()&&headers.size()<40){String name=names.next();headers.put(name,json.optString(name,""));}
                        return text(relay.register(url,headers));
                    }
                    if(path.startsWith("/__"))return error(404,"Not found");
                    if(path.contains("..")||path.contains("\\")||path.indexOf('\0')>=0)return error(400,"Invalid asset");
                    String mime=mime(path),encoding=isText(mime)?"UTF-8":null;
                    Map<String,String> headers=new LinkedHashMap<>();
                    if(mime.equals("text/html"))headers.put("Content-Security-Policy","default-src 'self'; script-src 'self' 'unsafe-inline'; style-src 'self' 'unsafe-inline'; img-src 'self' http: https: data: blob:; media-src 'self' http: https: blob: data:; connect-src 'self' http: https:; font-src 'self' data:; frame-src 'none'; object-src 'none'; base-uri 'self'");
                    return response(mime,encoding,getAssets().open("ultimate"+path),headers);
                }catch(FileNotFoundException e){return error(404,"Not found");}
                catch(Exception e){return error(502,"Falha na comunicação com a fonte. Verifique sua conexão e o endereço configurado.");}
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest req){
                Uri u=req.getUrl();if(!req.isForMainFrame())return true;
                if(local(u)){
                    if("/__exit".equals(u.getPath())){finish();return true;}
                    if("/__browser".equals(u.getPath())){openExternal(u.getQueryParameter("url"));return true;}
                    if(u.getPath()!=null&&u.getPath().startsWith("/__"))return true;return false;
                }
                if(req.hasGesture())openExternal(u.toString());return true;
            }
        });
        web.addJavascriptInterface(new NativeBridge(),"UltimateNative");
        web.setWebChromeClient(new WebChromeClient(){
            @Override public void onShowCustomView(View v,CustomViewCallback cb){
                if(customView!=null){cb.onCustomViewHidden();return;}customView=v;customCallback=cb;
                web.setVisibility(View.GONE);root.addView(v,new FrameLayout.LayoutParams(-1,-1));hideBars();
            }
            @Override public void onHideCustomView(){hideCustom();}
        });
        root.addView(web,new FrameLayout.LayoutParams(-1,-1));setContentView(root);web.loadUrl(ORIGIN+"/index.html");
    }
    public final class NativeBridge {
        @JavascriptInterface public void cast(){runOnUiThread(()->UltimateApplication.casting(MainActivity.this).options(MainActivity.this));}
        @JavascriptInterface public void play(String json){
            if(json==null||json.length()>4000000)return;
            runOnUiThread(()->{
                if(nativeOpen||isFinishing())return;
                try{JSONObject data=new JSONObject(json);org.json.JSONArray sources=data.getJSONArray("sources");if(sources.length()==0||sources.length()>1000)throw new IOException("Fontes inválidas");for(int i=0;i<sources.length();i++)Network.checked(sources.getJSONObject(i).getString("url"));
                    NativePlayerActivity.pending=data;nativeOpen=true;startActivityForResult(new Intent(MainActivity.this,NativePlayerActivity.class),72);
                }catch(Exception error){nativeOpen=false;web.evaluateJavascript("window.__ultimateNativeClosed&&window.__ultimateNativeClosed({action:'error',message:'Não foi possível preparar a reprodução nativa.'});",null);}
            });
        }
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);if(request!=72)return;nativeOpen=false;if(web==null)return;String value=data==null?"{\"action\":\"back\"}":data.getStringExtra("playback");if(value==null)value="{\"action\":\"back\"}";web.evaluateJavascript("window.__ultimateNativeClosed&&window.__ultimateNativeClosed("+value+");",null);
    }
    private static boolean local(Uri u){return "https".equalsIgnoreCase(u.getScheme())&&HOST.equalsIgnoreCase(u.getHost())&&(u.getPort()==-1||u.getPort()==443);}
    private void openExternal(String url){try{URL u=Network.checked(url);startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(u.toExternalForm())));}catch(IOException|ActivityNotFoundException ignored){}}
    private static WebResourceResponse response(String mime,String charset,InputStream body,Map<String,String> headers){return new WebResourceResponse(mime,charset,200,"OK",headers,body);}
    private static WebResourceResponse text(String s){return response("text/plain","UTF-8",new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8)),Collections.singletonMap("Cache-Control","no-store"));}
    private static WebResourceResponse error(int status,String s){return new WebResourceResponse("text/plain","UTF-8",status,"Unavailable",Collections.singletonMap("Cache-Control","no-store"),new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8)));}
    private static boolean isText(String mime){return mime.startsWith("text/")||mime.equals("application/javascript")||mime.equals("application/json")||mime.equals("image/svg+xml");}
    private static String mime(String path){String p=path.toLowerCase(Locale.ROOT);
        if(p.endsWith(".html"))return "text/html";if(p.endsWith(".js"))return "application/javascript";if(p.endsWith(".css"))return "text/css";if(p.endsWith(".json"))return "application/json";
        if(p.endsWith(".png"))return "image/png";if(p.endsWith(".webp"))return "image/webp";if(p.endsWith(".jpg")||p.endsWith(".jpeg"))return "image/jpeg";if(p.endsWith(".svg"))return "image/svg+xml";
        if(p.endsWith(".wav"))return "audio/wav";if(p.endsWith(".mp3"))return "audio/mpeg";if(p.endsWith(".woff2"))return "font/woff2";return "application/octet-stream";
    }
    private void hideBars(){getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_STABLE);}
    private void hideCustom(){if(customView==null)return;root.removeView(customView);customView=null;web.setVisibility(View.VISIBLE);if(customCallback!=null){customCallback.onCustomViewHidden();customCallback=null;}hideBars();}
    @Override public void onWindowFocusChanged(boolean hasFocus){super.onWindowFocusChanged(hasFocus);if(hasFocus)hideBars();}
    @Override public void onBackPressed(){
        if(customView!=null){hideCustom();return;}if(web==null){finish();return;}
        // Deliver LG-style Back to the existing controllers; the selector handles confirmation itself.
        web.evaluateJavascript("(function(){var e=new KeyboardEvent('keydown',{key:'Escape',code:'Escape',bubbles:true,cancelable:true});try{Object.defineProperty(e,'keyCode',{get:function(){return 461;}});Object.defineProperty(e,'which',{get:function(){return 461;}});}catch(x){}document.dispatchEvent(e);})();",null);
    }
    @Override protected void onPause(){if(web!=null){web.evaluateJavascript("document.querySelectorAll('video').forEach(function(v){v.pause();});",null);web.onPause();}super.onPause();}
    @Override protected void onResume(){super.onResume();if(web!=null)web.onResume();hideBars();}
    @Override protected void onDestroy(){if(customView!=null)hideCustom();if(web!=null){root.removeView(web);web.stopLoading();web.destroy();web=null;}if(relay!=null){relay.close();relay=null;}super.onDestroy();}
}
