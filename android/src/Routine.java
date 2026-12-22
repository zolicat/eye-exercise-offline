package studio.zolicat.eyes;

import java.util.Arrays;
import java.util.Locale;

final class Routine {
    static final int RATE=24000, N=12;
    static final int[] DEFAULT={1,2,4,16,6,6,6,6,6,6,16,2};
    static final int[] CUE={8,19,9,10,11,12,13,14,15,16,17,18};
    static final String[] NAME={"放松闭眼","揉捏脖颈","按揉风池穴","按压睛明穴","按揉攒竹穴","按揉鱼腰穴",
        "按揉丝竹空穴","按揉瞳子髎穴","按揉太阳穴","按揉四白穴","太阳穴与上眼眶","慢慢睁眼"};
    static final String[] DESC={"闭上双眼，放松肩颈","轻柔放松后颈，避开颈前和颈侧","枕骨下方，后颈两侧的凹陷",
        "内眼角稍上方、鼻根旁，勿压眼球","眉毛内侧起点的凹陷，避开上眼皮","眉毛中央",
        "眉梢外侧的凹陷","外眼角外侧的骨性凹陷，避开眼睑","眉梢与外眼角之间向后一横指","瞳孔正下方的眶下凹陷，避开下眼睑",
        "前四拍按揉太阳穴，后四拍刮上眼眶","收势，慢慢睁开双眼"};
    static final String[] LABEL={"准备","放松","第一节","第二节","第三节","第四节","第五节","第六节","第七节","第八节","第九节","收势"};
    static final int[][] DOT={{},{},{392,724},{459,553},{452,498},{399,490},{330,516},{325,562},{292,535},{399,639},{292,535},{}};
    final int[] groups=new int[N], start=new int[N+1], first=new int[N];
    final int bpm, length;
    final boolean cues;
    Routine(int speed, int[] bars, boolean cue, int[] sizes) {
        bpm=clamp(speed,40,84);
        cues=cue;
        for(int i=0;i<N;i++){
            groups[i]=clamp(bars[i],1,32);
            first[i]=start[i]+(cue?sizes[CUE[i]]+RATE:0);
            start[i+1]=first[i]+beatTime(groups[i]*8);
        }
        length=start[N];
    }
    int beatTime(int beat){return (int)Math.round(beat*(60.0*RATE/bpm));}
    int section(int frame){
        int k=Arrays.binarySearch(start,clamp(frame,0,length-1));
        return k>=0?k:-k-2;
    }
    int beat(int i,int frame){
        int elapsed=frame-first[i];
        if(elapsed<0)return -1;
        int b=(int)((long)elapsed*bpm/(60*RATE));
        if(beatTime(b+1)<=elapsed)b++;
        return Math.min(groups[i]*8-1,b);
    }
    int map(int frame,Routine old){
        if(frame>=old.length)return length;
        int i=old.section(frame), b=old.beat(i,frame);
        if(b<0)return start[i];
        int local=Math.min(b,groups[i]*8-1);
        int part=frame-old.first[i]-old.beatTime(b);
        return first[i]+beatTime(local)+Math.min(beatTime(local+1)-beatTime(local)-1,(int)((long)part*old.bpm/bpm));
    }
    static int number(int beat){return beat%8==0?(beat/8)%8+1:beat%8+1;}
    static boolean spoken(int i){return i>=1&&i<=10;}
    static boolean sweep(int i,int b){return i==10 && b>=0 && b%8>=4;}
    static int clamp(int v,int min,int max){return Math.max(min,Math.min(max,v));}
    static String time(int frames){
        int n=Math.max(0,frames)/RATE;
        return String.format(Locale.ROOT,"%02d:%02d",n/60,n%60);
    }
    static String task(int i,int beat){
        if(i==10&&beat>=0)return sweep(i,beat)?"刮上眼眶":"按揉太阳穴";
        return NAME[i];
    }
    static String hint(int i,int b){
        if(i==10 && b>=0)return sweep(i,b)?"沿上眼眶骨缘，由内向外  ·  "+((b%8-4)/2+1)+" / 2 次":"轻柔按揉太阳穴  ·  "+(b%8+1)+" / 4 圈";
        return DESC[i];
    }
}
