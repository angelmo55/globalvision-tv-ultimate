package com.globalvision.ultimate.android;
import androidx.media3.datasource.*;import android.net.Uri;import java.io.*;import java.util.*;
/** Observes the actual playback response. No HEAD/Range validation request before playback. */
final class CapturingDataSource implements DataSource {
 static final class Signal{volatile String manifest="";}
 final DataSource source;final Signal signal;byte[] prefix=new byte[2048];int size;
 CapturingDataSource(DataSource source,Signal signal){this.source=source;this.signal=signal;}
 @Override public void addTransferListener(TransferListener listener){source.addTransferListener(listener);}
 @Override public long open(DataSpec spec)throws IOException{size=0;long length=source.open(spec);for(Map.Entry<String,List<String>> e:source.getResponseHeaders().entrySet())if(e.getKey()!=null&&e.getKey().equalsIgnoreCase("Content-Type")&&!e.getValue().isEmpty()){String hint=MediaRequestPolicy.sniff(e.getValue().get(0),null,0);if(!hint.isEmpty())signal.manifest=hint;}return length;}
 @Override public int read(byte[] b,int offset,int length)throws IOException{int n=source.read(b,offset,length);if(n>0&&size<prefix.length){int copy=Math.min(n,prefix.length-size);System.arraycopy(b,offset,prefix,size,copy);size+=copy;String hint=MediaRequestPolicy.sniff("",prefix,size);if(!hint.isEmpty())signal.manifest=hint;}return n;}
 @Override public Uri getUri(){return source.getUri();}
 @Override public Map<String,List<String>> getResponseHeaders(){return source.getResponseHeaders();}
 @Override public void close()throws IOException{source.close();}
}
