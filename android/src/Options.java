package studio.zolicat.eyes;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.File;

final class Options {
    final SharedPreferences prefs;
    final File song, image;
    Options(Context c){
        prefs=c.getSharedPreferences("player",Context.MODE_PRIVATE);
        song=new File(c.getFilesDir(),"music");
        image=new File(c.getFilesDir(),"wallpaper");
    }
    float volume(String key){
        return Routine.clamp(prefs.getInt(key,key.equals("master")?70:key.equals("voice")?72:42),0,100)/100f;
    }
    boolean enabled(String key){return prefs.getBoolean(key,true);}
    int speed(){return Routine.clamp(prefs.getInt("bpm",48),40,84);}
    int groups(int i){return Routine.clamp(prefs.getInt("bars"+i,Routine.DEFAULT[i]),1,32);}
    Routine routine(int[] sizes){
        int[] g=new int[Routine.N];
        for(int i=0;i<g.length;i++)g[i]=groups(i);
        return new Routine(speed(),g,enabled("cue")&&volume("voice")>0&&volume("master")>0,sizes);
    }
}
