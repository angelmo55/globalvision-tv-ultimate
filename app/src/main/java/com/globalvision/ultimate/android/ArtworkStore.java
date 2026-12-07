package com.globalvision.ultimate.android;
import java.io.*;import java.net.*;import java.util.*;import java.security.*;import java.nio.charset.StandardCharsets;
/** Small disk cache of actual image responses. Never caches HTML/error pages as covers. */
final class ArtworkStore {
 static final int MAX=8*1024*1024;final File directory;
 ArtworkStore(File cache){directory=new File(cache,"artwork-v1");directory.mkdirs();}
 static final class Image {final byte[] bytes;final String mime;Image(byte[] b,String m){bytes=b;mime=m;}}
 static String type(byte[] b){if(b.length>8&&b[0]==(byte)137&&b[1]==80&&b[2]==78&&b[3]==71)return "image/png";if(b.length>3&&b[0]==(byte)255&&b[1]==(byte)216)return "image/jpeg";String p=new String(b,0,Math.min(b.length,512),StandardCharsets.UTF_8).trim();if(p.startsWith("GIF8"))return "image/gif";if(p.startsWith("RIFF")&&p.contains("WEBP"))return "image/webp";if(p.contains("<svg"))return "image/svg+xml";if(p.contains("ftypavif")||p.contains("ftypavis"))return "image/avif";return "";}
 Image load(String address)throws Exception {Network.checked(address);StringBuilder key=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(address.getBytes(StandardCharsets.UTF_8)))key.append(String.format(Locale.ROOT,"%02x",b&255));File target=new File(directory,key+".img");byte[] bytes=null;
  if(target.exists()&&System.currentTimeMillis()-target.lastModified()<7L*86400000){try(InputStream in=new FileInputStream(target)){bytes=Network.read(in,MAX);}catch(IOException ignored){target.delete();}}
  if(bytes!=null&&!type(bytes).isEmpty())return new Image(bytes,type(bytes));
  HttpURLConnection c=Network.open(address,Collections.emptyMap(),false);try{int code=c.getResponseCode();if(code<200||code>=300)throw new IOException("Imagem HTTP "+code);try(InputStream in=c.getInputStream()){bytes=Network.read(in,MAX);}}finally{c.disconnect();}
  String mime=type(bytes);if(mime.isEmpty())throw new IOException("A fonte não devolveu uma imagem");File temp=File.createTempFile("cover-",".tmp",directory);try(FileOutputStream out=new FileOutputStream(temp)){out.write(bytes);}if(!temp.renameTo(target))temp.delete();trim();return new Image(bytes,mime);
 }
 synchronized void trim(){File[] files=directory.listFiles();if(files==null)return;long total=0;for(File f:files)total+=f.length();if(total<48L*1024*1024)return;Arrays.sort(files,Comparator.comparingLong(File::lastModified));for(File f:files){if(total<36L*1024*1024)break;long n=f.length();if(f.delete())total-=n;}}
}
