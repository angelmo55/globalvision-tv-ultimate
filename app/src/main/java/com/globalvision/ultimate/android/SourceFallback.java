package com.globalvision.ultimate.android;
import java.util.*;
/** Bounded automatic fallback. Manual source selection remains available for every source. */
final class SourceFallback {
 final Set<Integer> tried=new HashSet<>();long began;
 void reset(int index,long now){tried.clear();tried.add(index);began=-1;}
 int next(int current,int total,long now){if(began<0)began=now;if(total<2||tried.size()>=6||now-began>=60000)return -1;for(int i=1;i<total;i++){int n=(current+i)%total;if(!tried.contains(n)){tried.add(n);return n;}}return -1;}
}
