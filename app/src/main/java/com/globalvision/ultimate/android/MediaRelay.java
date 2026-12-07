package com.globalvision.ultimate.android;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;

/** Private, loopback-only relay for provider-supplied HTTP headers and HLS playlists. */
final class MediaRelay implements Closeable {
    private final ServerSocket server;
    private final ExecutorService pool=Executors.newFixedThreadPool(8);
    private final Map<String,Map<String,String>> tickets=new LinkedHashMap<>();
    private volatile boolean closed;
    MediaRelay() throws IOException {
        server=new ServerSocket();server.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"),0),16);
        Thread accept=new Thread(()->{while(!closed){try{Socket s=server.accept();try{pool.execute(()->serve(s));}catch(RejectedExecutionException e){s.close();}}catch(IOException e){if(!closed)break;}}},"ultimate-relay");accept.setDaemon(true);accept.start();
    }
    synchronized String register(String address,Map<String,String> headers) throws IOException {
        Network.checked(address);String token=UUID.randomUUID().toString();tickets.put(token,new LinkedHashMap<>(headers));
        while(tickets.size()>16)tickets.remove(tickets.keySet().iterator().next());return proxy(token,address);
    }
    private String proxy(String token,String address) throws IOException {
        return "http://127.0.0.1:"+server.getLocalPort()+"/media/"+token+"/"+URLEncoder.encode(address,"UTF-8");
    }
    private static String line(InputStream in) throws IOException {
        ByteArrayOutputStream b=new ByteArrayOutputStream();int ch;
        while((ch=in.read())!=-1&&ch!='\n'){if(b.size()>=32768)throw new IOException("Cabecera demasiado grande");if(ch!='\r')b.write(ch);}
        if(ch==-1&&b.size()==0)return null;return new String(b.toByteArray(),StandardCharsets.ISO_8859_1);
    }
    private static String clean(String s){return s==null?"":s.replace("\r","").replace("\n","");}
    private static void head(OutputStream out,int code,String type,Long length,Map<String,String> headers) throws IOException {
        String reason=code==200?"OK":code==206?"Partial Content":code==404?"Not Found":code==416?"Range Not Satisfiable":code==400?"Bad Request":"Upstream Response";
        StringBuilder b=new StringBuilder("HTTP/1.1 "+code+" "+reason+"\r\nConnection: close\r\nAccess-Control-Allow-Origin: *\r\n");
        if(type!=null&&!type.isEmpty())b.append("Content-Type: ").append(clean(type)).append("\r\n");
        if(length!=null&&length>=0)b.append("Content-Length: ").append(length).append("\r\n");
        for(Map.Entry<String,String> e:headers.entrySet())if(e.getValue()!=null)b.append(e.getKey()).append(": ").append(clean(e.getValue())).append("\r\n");
        b.append("\r\n");out.write(b.toString().getBytes(StandardCharsets.ISO_8859_1));out.flush();
    }
    private static void error(OutputStream out,int code) throws IOException {byte[] b="Media unavailable".getBytes(StandardCharsets.UTF_8);head(out,code,"text/plain",(long)b.length,Collections.emptyMap());out.write(b);out.flush();}
    private void serve(Socket socket){
        HttpURLConnection upstream=null;boolean started=false;
        try(Socket s=socket){s.setSoTimeout(25000);InputStream in=new BufferedInputStream(s.getInputStream());OutputStream out=new BufferedOutputStream(s.getOutputStream());
            try {
                String first=line(in);if(first==null)return;String[] request=first.split(" ",3);
                if(request.length<2||(!request[0].equals("GET")&&!request[0].equals("HEAD"))){error(out,400);return;}
                String range=null;for(int i=0;i<100;i++){String h=line(in);if(h==null||h.isEmpty())break;if(h.toLowerCase(Locale.ROOT).startsWith("range:"))range=h.substring(6).trim();if(i==99)throw new IOException("Too many headers");}
                String[] parts=request[1].split("/",4);if(parts.length!=4||!parts[1].equals("media")){error(out,404);return;}
                Map<String,String> headers; synchronized(this){Map<String,String> t=tickets.get(parts[2]);headers=t==null?null:new LinkedHashMap<>(t);}
                if(headers==null){error(out,404);return;}
                String address=URLDecoder.decode(parts[3],"UTF-8");Network.checked(address);
                if(range!=null&&range.matches("bytes=[0-9, -]+"))headers.put("Range",range);
                boolean isHead=request[0].equals("HEAD");upstream=Network.open(address,headers,isHead);int code=upstream.getResponseCode();String mime=upstream.getContentType();
                boolean hls=(mime!=null&&mime.toLowerCase(Locale.ROOT).contains("mpegurl"))||upstream.getURL().getPath().toLowerCase(Locale.ROOT).endsWith(".m3u8");
                if(hls&&code==200&&!isHead){
                    String raw;try(InputStream media=upstream.getInputStream()){raw=new String(Network.read(media,2*1024*1024),StandardCharsets.UTF_8);}
                    URL base=upstream.getURL();StringBuilder body=new StringBuilder();Pattern attr=Pattern.compile("URI=\"([^\"]+)\"");
                    for(String l:raw.split("\\r?\\n",-1)){
                        if(!l.trim().isEmpty()&&!l.startsWith("#"))l=rewrite(parts[2],base,l.trim());
                        else{Matcher m=attr.matcher(l);StringBuffer buf=new StringBuffer();while(m.find())m.appendReplacement(buf,Matcher.quoteReplacement("URI=\""+rewrite(parts[2],base,m.group(1))+"\""));m.appendTail(buf);l=buf.toString();}
                        body.append(l).append('\n');
                    }
                    byte[] data=body.toString().getBytes(StandardCharsets.UTF_8);started=true;head(out,200,"application/vnd.apple.mpegurl",(long)data.length,Collections.emptyMap());out.write(data);out.flush();return;
                }
                Map<String,String> response=new LinkedHashMap<>();for(String h:Arrays.asList("Content-Range","Accept-Ranges"))response.put(h,upstream.getHeaderField(h));
                long len=-1;try{len=Long.parseLong(upstream.getHeaderField("Content-Length"));}catch(Exception ignored){}
                started=true;head(out,code,mime,len,response);
                if(!isHead){InputStream media=code>=400?upstream.getErrorStream():upstream.getInputStream();if(media!=null)try(InputStream body=media){byte[] b=new byte[32768];int n;while((n=body.read(b))!=-1)out.write(b,0,n);}}
                out.flush();
            }catch(Exception e){if(!started)try{error(out,502);}catch(IOException ignored){}}
        }catch(IOException ignored){}finally{if(upstream!=null)upstream.disconnect();}
    }
    private String rewrite(String token,URL base,String value) throws IOException {
        if(value.startsWith("data:"))return value;
        URL resolved=new URL(base,value);Network.checked(resolved.toExternalForm());return proxy(token,resolved.toExternalForm());
    }
    @Override public void close(){closed=true;try{server.close();}catch(IOException ignored){}pool.shutdownNow();synchronized(this){tickets.clear();}}
}
