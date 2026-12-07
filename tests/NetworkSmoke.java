package com.globalvision.ultimate.android;
import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;

/** Desktop JDK smoke test, no Android SDK or real providers needed. */
public final class NetworkSmoke {
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/text",e->{byte[] b="hello".getBytes(StandardCharsets.UTF_8);e.sendResponseHeaders(200,b.length);e.getResponseBody().write(b);e.close();});
        server.createContext("/playlist.m3u8",e->{
            if(!"fixture".equals(e.getRequestHeaders().getFirst("X-Test"))){e.sendResponseHeaders(403,-1);e.close();return;}
            byte[] b="#EXTM3U\n#EXT-X-KEY:METHOD=AES-128,URI=\"key.bin\"\n#EXTINF:4,\nsegment.ts\n".getBytes(StandardCharsets.UTF_8);
            e.getResponseHeaders().set("Content-Type","application/vnd.apple.mpegurl");e.sendResponseHeaders(200,b.length);e.getResponseBody().write(b);e.close();
        });
        server.createContext("/segment.ts",e->{
            if(!"fixture".equals(e.getRequestHeaders().getFirst("X-Test"))||!"bytes=0-3".equals(e.getRequestHeaders().getFirst("Range"))){e.sendResponseHeaders(403,-1);e.close();return;}
            byte[] b={1,2,3,4};e.getResponseHeaders().set("Content-Type","video/mp2t");e.getResponseHeaders().set("Content-Range","bytes 0-3/4");e.sendResponseHeaders(206,b.length);e.getResponseBody().write(b);e.close();
        });server.start();
        try(MediaRelay relay=new MediaRelay()){
            String base="http://127.0.0.1:"+server.getAddress().getPort();
            check(new String(Network.text(base+"/text"),StandardCharsets.UTF_8).equals("hello"),"metadata request");
            String ticket=relay.register(base+"/playlist.m3u8",Collections.singletonMap("X-Test","fixture"));
            String playlist=new String(Network.text(ticket),StandardCharsets.UTF_8);
            check(playlist.contains("#EXTM3U")&&playlist.contains("URI=\"http://127.0.0.1:")&&playlist.contains("%2Fkey.bin"),"HLS URI rewrite");
            String segment=Arrays.stream(playlist.split("\\r?\\n")).filter(l->l.startsWith("http://127.0.0.1:")).findFirst().orElseThrow(AssertionError::new);
            HttpURLConnection c=Network.open(segment,Collections.singletonMap("Range","bytes=0-3"),false);
            try{check(c.getResponseCode()==206,"range forwarding");check("bytes 0-3/4".equals(c.getHeaderField("Content-Range")),"range response");try(InputStream in=c.getInputStream()){check(Arrays.equals(Network.read(in,100),new byte[]{1,2,3,4}),"segment content");}}finally{c.disconnect();}
            System.out.println("PASS: native HTTP text, HLS rewriting, header forwarding and Range response");
        }finally{server.stop(0);}
    }
}
