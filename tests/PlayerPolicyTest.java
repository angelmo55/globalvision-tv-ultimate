package com.globalvision.ultimate.android;
import java.util.*;import java.nio.charset.StandardCharsets;import org.json.*;
/** Host regression tests for provider metadata and bounded native source recovery. */
public final class PlayerPolicyTest {
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 public static void main(String[] args)throws Exception{
  JSONObject item=new JSONObject("{\"behaviorHints\":{\"proxyHeaders\":{\"request\":{\"User-Agent\":\"ProviderPlayer\",\"Referer\":\"https://fonte.example.invalid/\"}}},\"headers\":{\"user-agent\":\"SpecificPlayer\",\"Host\":\"invalid\"},\"requestHeaders\":{\"Authorization\":\"fixture-token\"}}");
  item.getJSONObject("headers").put("X-Invalid","bad\r\nInjected: 1");Map<String,String> h=MediaRequestPolicy.headers(item);
  check(h.size()==3,"case-insensitive header merge must drop Host and CRLF");check("SpecificPlayer".equals(h.get("user-agent")),"source header overrides provider hint");check("https://fonte.example.invalid/".equals(h.get("Referer")),"retain provider Referer");check("fixture-token".equals(h.get("Authorization")),"retain supplied authorization");
  check(MediaRequestPolicy.initialMime("https://fonte.example.invalid/stream?token=1",new JSONObject()).isEmpty(),"unknown URL must not be forced to MP4");
  check(MediaRequestPolicy.initialMime("https://fonte.example.invalid/VIDEO.M3U8?token=1",new JSONObject()).equals("application/x-mpegURL"),"manifest extension before query");
  byte[] hls="\ufeff \n#EXTM3U\n#EXT-X-VERSION:3".getBytes(StandardCharsets.UTF_8);check(MediaRequestPolicy.sniff("",hls,hls.length).equals("application/x-mpegURL"),"HLS from actual response including BOM");
  byte[] dash="<?xml version='1.0'?><MPD xmlns='urn:mpeg:dash:schema:mpd:2011'>".getBytes(StandardCharsets.UTF_8);check(MediaRequestPolicy.sniff("",dash,dash.length).equals("application/dash+xml"),"DASH actual response");
  check(MediaRequestPolicy.sniff("application/vnd.apple.mpegurl; charset=utf-8",null,0).equals("application/x-mpegURL"),"response content type");check(MediaRequestPolicy.sniff("text/html", "<html>Denied</html>".getBytes(),19).isEmpty(),"do not classify error HTML as media");
  SourceFallback f=new SourceFallback();f.reset(2,0);check(f.next(2,4,3600000)==3,"long playback must not consume failure budget");check(f.next(3,4,3600001)==0,"wrap source order");check(f.next(0,4,3600002)==1,"try every untried source");check(f.next(1,4,3600003)==-1,"no repeated source loop");
  f.reset(0,0);int current=0;for(int i=0;i<5;i++){current=f.next(current,13,i);check(current==i+1,"bounded sequential retry");}check(f.next(current,13,6)==-1,"stop after six total attempts");
  f.reset(0,0);check(f.next(0,3,100)==1,"first failure");check(f.next(1,3,60100)==-1,"60 second failure budget");f.reset(1,60101);check(f.next(1,3,60102)==2,"manual retry resets budget");f.reset(0,0);check(f.next(0,1,1)==-1,"single source error must surface");
  System.out.println("PASS: header preservation, MIME detection, error HTML rejection, source wrapping, six-attempt/time bounds, manual reset, long-playback recovery.");
 }
}
