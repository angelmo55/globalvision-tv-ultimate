package com.globalvision.ultimate.android;
import java.util.*;import java.net.*;import java.nio.charset.StandardCharsets;import org.json.*;
/** Uses the provider's own request properties. Does not fabricate auth, cookies or origins. */
final class MediaRequestPolicy {
 static Map<String,String> headers(JSONObject item){Map<String,String> out=new LinkedHashMap<>();JSONObject hints=item.optJSONObject("behaviorHints"),proxy=hints==null?null:hints.optJSONObject("proxyHeaders");merge(out,proxy==null?null:proxy.optJSONObject("request"));merge(out,item.optJSONObject("headers"));merge(out,item.optJSONObject("requestHeaders"));return out;}
 static void merge(Map<String,String> out,JSONObject json){if(json==null)return;Iterator<String> keys=json.keys();while(keys.hasNext()&&out.size()<40){String name=keys.next(),v=json.optString(name,"");if(!name.matches("[A-Za-z0-9-]{1,80}")||v.length()>8192||v.contains("\r")||v.contains("\n"))continue;
  if(Arrays.asList("host","connection","content-length","transfer-encoding","proxy-authorization").contains(name.toLowerCase(Locale.ROOT)))continue;String old=null;for(String k:out.keySet())if(k.equalsIgnoreCase(name)){old=k;break;}if(old!=null)out.remove(old);out.put(name,v);
 }}
 static String initialMime(String url,JSONObject item){String hint=item.optString("mimeType",item.optString("mime",""));String detected=sniff(hint,null,0);if(!detected.isEmpty())return detected;try{String path=new URL(url).getPath().toLowerCase(Locale.ROOT);if(path.endsWith(".m3u8"))return "application/x-mpegURL";if(path.endsWith(".mpd"))return "application/dash+xml";}catch(Exception ignored){}return "";}
 static String sniff(String type,byte[] b,int length){String ct=type==null?"":type.toLowerCase(Locale.ROOT);if(ct.contains("mpegurl"))return "application/x-mpegURL";if(ct.contains("dash+xml"))return "application/dash+xml";
  if(b!=null&&length>0){String prefix=new String(b,0,Math.min(length,b.length),StandardCharsets.UTF_8).replace("\uFEFF","").trim();if(prefix.startsWith("#EXTM3U"))return "application/x-mpegURL";if(prefix.contains("<MPD"))return "application/dash+xml";}
  return "";
 }
}
