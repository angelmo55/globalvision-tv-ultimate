package com.globalvision.ultimate.android;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** HTTP(S) using the operating system's trust store, without certificate bypasses. */
final class Network {
    private Network() {}
    static URL checked(String address) throws IOException {
        if (address == null || address.length() > 24000) throw new IOException("URL inválida");
        URL u = new URL(address);
        if (!(u.getProtocol().equalsIgnoreCase("https") || u.getProtocol().equalsIgnoreCase("http")) || u.getHost().isEmpty() || u.getUserInfo() != null)
            throw new IOException("Solo se permiten enlaces HTTP(S) sin credenciales en la URL");
        return u;
    }
    static HttpURLConnection open(String address, Map<String,String> headers, boolean head) throws IOException {
        URL target = checked(address);
        Map<String,String> safe = new LinkedHashMap<>(headers);
        for (int i=0;i<9;i++) {
            HttpURLConnection conn = (HttpURLConnection) target.openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(18000); conn.setReadTimeout(25000);
            conn.setRequestMethod(head ? "HEAD" : "GET");
            conn.setRequestProperty("User-Agent","GlobalVisionUltimate/2.1.3 Android");
            conn.setRequestProperty("Accept-Encoding","identity");
            for (Map.Entry<String,String> entry : safe.entrySet()) {
                String k=entry.getKey(),v=entry.getValue();
                if (k == null || v == null || !k.matches("[A-Za-z0-9-]{1,80}") || v.indexOf('\r')>=0 || v.indexOf('\n')>=0 || v.length()>8192) continue;
                if (Arrays.asList("host","connection","content-length","transfer-encoding","accept-encoding","proxy-authorization").contains(k.toLowerCase(Locale.ROOT))) continue;
                conn.setRequestProperty(k,v);
            }
            int code;
            try {code=conn.getResponseCode();} catch(IOException e){conn.disconnect();throw e;}
            if (code==301||code==302||code==303||code==307||code==308) {
                String loc=conn.getHeaderField("Location");conn.disconnect();
                if (loc==null || loc.isEmpty()) throw new IOException("Redirección inválida");
                URL next=checked(new URL(target,loc).toExternalForm());
                if ("https".equalsIgnoreCase(target.getProtocol()) && !"https".equalsIgnoreCase(next.getProtocol())) throw new IOException("Redirección HTTPS no segura");
                if (!target.getHost().equalsIgnoreCase(next.getHost()) || target.getPort()!=next.getPort()) {
                    Iterator<String> it=safe.keySet().iterator();while(it.hasNext()){String k=it.next();if(k.equalsIgnoreCase("authorization")||k.equalsIgnoreCase("cookie"))it.remove();}
                }
                target=next;continue;
            }
            return conn;
        }
        throw new IOException("Demasiadas redirecciones");
    }
    static byte[] read(InputStream in,int max) throws IOException {
        ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[8192];int n;
        while((n=in.read(buf))!=-1){if(out.size()>max-n)throw new IOException("Respuesta demasiado grande");out.write(buf,0,n);}return out.toByteArray();
    }
    static byte[] text(String address) throws IOException {
        HttpURLConnection c=open(address,Collections.emptyMap(),false);
        try{if(c.getResponseCode()<200||c.getResponseCode()>=300)throw new IOException("HTTP "+c.getResponseCode());try(InputStream in=c.getInputStream()){return read(in,16*1024*1024);}}finally{c.disconnect();}
    }
}
