package studio.zolicat.eyes;

import android.app.*;
import android.content.*;
import android.content.res.AssetFileDescriptor;
import android.database.Cursor;
import android.graphics.*;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.provider.OpenableColumns;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

public final class SettingsActivity extends Ui {
    private static final ExecutorService FILES=Executors.newSingleThreadExecutor();
    private static final int MUSIC=10,PHOTO=11;
    private LinearLayout content;
    private TextView preview,musicState,imageState;
    private MediaPlayer voiceSample,songSample;
    private Switch musicSwitch;
    private AudioManager audioManager;
    private AudioFocusRequest focus;
    private boolean busy;
    public void onCreate(Bundle state){
        super.onCreate(state);
        audioManager=getSystemService(AudioManager.class);
        focus=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
            .setOnAudioFocusChangeListener(f->{if(f<0)stopPreview();}).build();
        LinearLayout root=box(false);root.setBackgroundColor(PAPER);insets(root);
        LinearLayout top=box(true);top.setPadding(dp(8),0,dp(16),0);
        add(top,icon("back","返回",INK,0,20,this::finish),48,48,0);
        add(top,txt("播放设置",20,INK,true),0,54,1);
        add(top,button("完成",GREEN,PALE,this::finish),68,42,0);row(root,top,60);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
        content=box(false);content.setPadding(dp(22),dp(2),dp(22),dp(38));
        FrameLayout center=new FrameLayout(this);
        center.addView(content,new FrameLayout.LayoutParams(getResources().getConfiguration().screenWidthDp>590?dp(580):F,W,Gravity.CENTER_HORIZONTAL));
        scroll.addView(center);add(root,scroll,F,0,1);

        section("节拍速度");
        slider("每分钟节拍","bpm",40,84,2);
        text("设置自动保存。返回后点播放，从暂停处继续。");
        space(content,14);divider(content);section("声音");
        slider("总音量","master",0,100,5);
        slider("中文人声","voice",0,100,1);
        slider("背景音乐","music",0,100,1);
        LinearLayout toggles=box(true);
        add(toggles,toggle("动作口令","cue"),0,48,1);space(toggles,16);
        add(toggles,toggle("逐拍数拍","count"),0,48,1);row(content,toggles,48);
        LinearLayout toggles2=box(true);
        add(toggles2,toggle("节拍音","click"),0,48,1);space(toggles2,16);
        musicSwitch=toggle("背景音乐","musicOn");add(toggles2,musicSwitch,0,48,1);row(content,toggles2,48);
        space(content,10);
        preview=button("试听人声与配乐",GREEN,PALE,this::preview);row(content,preview,48);
        text("Qwen Serena 中文女声，预录音频可离线使用。");
        section("本地素材");
        musicState=txt("",14,MUTED,false);musicState.setMaxLines(2);row(content,musicState,W);
        buttons("选择音乐",()->choose(MUSIC),"移除音乐",()->clear(MUSIC));
        space(content,12);
        imageState=txt("",14,MUTED,false);imageState.setMaxLines(2);row(content,imageState,W);
        buttons("选择背景图片",()->choose(PHOTO),"恢复默认",()->clear(PHOTO));
        text("只保存所选文件的本机副本，移除不会删除原文件。");
        space(content,14);divider(content);
        section("动作与时长");
        row(content,button("每节八拍数",WHITE,GREEN,this::groups),48);
        text("每节可设 1 至 32 组，一组八拍。总时长包含开启的口令和间隔。");
        section("练习说明");
        text("图中标记只表示大致位置。不要按压眼球或揉捏颈前、颈侧血管区。出现疼痛或不适时请停止。练习时长可自定，不代表医学推荐疗程。本应用不提供诊断或治疗。");
        space(content,8);
        text("眼保健操  1.0.0   ·   离线版\n改编自 zolicat/eye-exercise-offline，原版动作编排参考小地雷冬瓜的教学。");
        row(content,button("查看许可与素材说明",GREEN,0,this::credits),48);
        setContentView(root);describe();
    }
    private void section(String s){
        space(content,15);row(content,txt(s,17,INK,true),36);
    }
    private void text(String s){
        TextView t=txt(s,13,MUTED,false);t.setPadding(0,dp(6),0,dp(4));t.setLineSpacing(dp(3),1);row(content,t,W);
    }
    private void buttons(String a,Runnable x,String b,Runnable y){
        LinearLayout l=box(true);space(content,8);
        add(l,button(a,GREEN,PALE,x),0,46,1);space(l,12);
        add(l,button(b,MUTED,0xffeeeee6,y),0,46,1);row(content,l,W);
    }
    private void slider(String name,String key,int low,int high,int step){
        boolean speed=key.equals("bpm");
        LinearLayout l=box(true);add(l,txt(name,14,INK,false),0,28,1);
        TextView value=txt("",14,GREEN,true);value.setTypeface(Typeface.MONOSPACE);
        add(l,value,W,28,0);row(content,l,28);
        SeekBar bar=new SeekBar(this);bar.setContentDescription(name);
        bar.setMax((high-low)/step);
        int v=speed?opts.speed():Math.round(opts.volume(key)*100);
        bar.setProgress((v-low)/step);
        String unit=speed?" BPM":"%";value.setText(v+unit);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
            public void onProgressChanged(SeekBar b,int i,boolean user){
                if(!user)return;
                int n=i*step+low;value.setText(n+unit);
                opts.prefs.edit().putInt(key,n).apply();setVolume();
            }
        });
        row(content,bar,40);
    }
    private Switch toggle(String name,String key){
        Switch sw=new Switch(this);sw.setText(name);sw.setTextColor(INK);sw.setTextSize(14);
        sw.setChecked(opts.enabled(key));
        sw.setOnCheckedChangeListener((b,checked)->{
            opts.prefs.edit().putBoolean(key,checked).apply();setVolume();
        });return sw;
    }
    private void groups(){
        stopPreview();
        LinearLayout holder=box(false);holder.setPadding(dp(15),dp(6),dp(15),dp(8));
        int[] values=new int[Routine.N];
        TextView[] labels=new TextView[Routine.N];
        for(int i=0;i<Routine.N;i++){
            int s=i;values[i]=opts.groups(i);
            LinearLayout line=box(true);TextView title=txt(Routine.NAME[s],14,INK,false);
            add(line,title,0,W,1);
            labels[s]=txt(""+values[i],16,GREEN,true);center(labels[s]);
            for(int delta:new int[]{-1,1}){
                TextView btn=button(delta<0?"−":"＋",INK,PALE,()->{
                    values[s]=Routine.clamp(values[s]+delta,1,32);labels[s].setText(""+values[s]);
                });
                btn.setTextSize(18);
                btn.setContentDescription((delta<0?"减少":"增加")+Routine.NAME[s]+"八拍数");
                add(line,btn,44,44,0);if(delta==-1)add(line,labels[s],37,45,0);
            }
            row(holder,line,56);
        }
        ScrollView sc=new ScrollView(this);sc.addView(holder);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("每节八拍数").setView(sc)
            .setNegativeButton("取消",null).setNeutralButton("恢复默认",null)
            .setPositiveButton("保存",(d,v)->{
                SharedPreferences.Editor e=opts.prefs.edit();
                for(int i=0;i<Routine.N;i++)e.putInt("bars"+i,values[i]);
                e.apply();note("八拍数已保存");
            }).create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
            for(int i=0;i<Routine.N;i++){values[i]=Routine.DEFAULT[i];labels[i].setText(""+values[i]);}
        });
    }
    private void describe(){
        musicState.setText(opts.song.exists()?"音乐 · "+opts.prefs.getString("track","本地音乐"):"未选择音乐 · 最大 100 MB");
        imageState.setText(opts.image.exists()?"背景 · 自选图片":"背景 · 竹林");
    }
    private void clear(int kind){
        if(busy)return;
        stopPreview();File f=kind==MUSIC?opts.song:opts.image;
        if(!f.exists())return;
        if(!f.delete()){note("移除失败，请重试");return;}
        if(kind==MUSIC)opts.prefs.edit().remove("track").apply();
        describe();
    }
    private void choose(int kind){
        if(busy)return;
        stopPreview();
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType(kind==MUSIC?"audio/*":"image/*");
        try{startActivityForResult(i,kind);}
        catch(ActivityNotFoundException e){note("未找到系统文件选择器");}
    }
    protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(result!=RESULT_OK||data==null||data.getData()==null||!(code==PHOTO||code==MUSIC))return;
        Uri uri=data.getData();
        if(!ContentResolver.SCHEME_CONTENT.equals(uri.getScheme())){note("无法读取所选文件");return;}
        busy=true;(code==MUSIC?musicState:imageState).setText("正在读取…");
        FILES.execute(()->{
            String msg;
            try{copy(uri,code==MUSIC);msg=code==MUSIC?"背景音乐已设置":"背景图片已设置";}
            catch(IOException|RuntimeException e){msg="文件过大、损坏或格式不支持，已保留原设置";}
            final String feedback=msg;
            runOnUiThread(()->{
                busy=false;if(isDestroyed())return;
                describe();musicSwitch.setChecked(opts.enabled("musicOn"));note(feedback);
            });
        });
    }
    protected void onResume(){super.onResume();if(!busy)describe();}
    private void copy(Uri uri,boolean song)throws IOException{
        File dst=song?opts.song:opts.image;
        File tmp=File.createTempFile("import",".tmp",getCacheDir());
        int limit=(song?100:24)*1024*1024;
        try{
            int total=0;
            try(InputStream in=getContentResolver().openInputStream(uri);FileOutputStream out=new FileOutputStream(tmp)){
                if(in==null)throw new IOException();
                byte[] buf=new byte[65536];int n;
                while((n=in.read(buf))!=-1){total+=n;if(total>limit)throw new IOException();out.write(buf,0,n);}
            }
            if(total==0)throw new IOException();
            String name="本地音乐";
            if(song){
                MediaPlayer p=new MediaPlayer();
                try{p.setDataSource(tmp.getPath());p.prepare();if(p.getDuration()<1)throw new IOException();}
                finally{p.release();}
                try(Cursor c=getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
                    if(c!=null&&c.moveToFirst()&&!c.isNull(0))name=c.getString(0);
                }catch(RuntimeException ignored){}
            }else{
                BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;
                BitmapFactory.decodeFile(tmp.getPath(),opt);
                if(opt.outWidth<1||opt.outHeight<1||Math.max(opt.outWidth,opt.outHeight)>65536)throw new IOException();
                opt.inJustDecodeBounds=false;opt.inSampleSize=1;
                while(Math.max(opt.outWidth,opt.outHeight)/opt.inSampleSize>2048)opt.inSampleSize*=2;
                Bitmap img=BitmapFactory.decodeFile(tmp.getPath(),opt);
                if(img==null)throw new IOException();
                try(FileOutputStream out=new FileOutputStream(tmp)){
                    if(!img.compress(Bitmap.CompressFormat.JPEG,92,out))throw new IOException();
                }finally{img.recycle();}
            }
            if(!tmp.renameTo(dst))throw new IOException();
            if(song)opts.prefs.edit().putString("track",name).putBoolean("musicOn",true).apply();
        }finally{tmp.delete();}
    }
    private void setVolume(){
        float m=opts.volume("master"),v=m*opts.volume("voice"),bg=opts.enabled("musicOn")?m*opts.volume("music"):0;
        if(voiceSample!=null)voiceSample.setVolume(v,v);
        if(songSample!=null)songSample.setVolume(bg,bg);
    }
    private void preview(){
        if(voiceSample!=null){stopPreview();return;}
        if(busy)return;
        if(audioManager.requestAudioFocus(focus)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED){note("暂时无法试听");return;}
        try(AssetFileDescriptor fd=getAssets().openFd("preview.wav")){
            voiceSample=new MediaPlayer();voiceSample.setDataSource(fd);voiceSample.prepare();
            voiceSample.setOnCompletionListener(mp->stopPreview());
            if(opts.song.exists()){
                songSample=new MediaPlayer();songSample.setDataSource(opts.song.getPath());songSample.prepare();
            }
            setVolume();if(songSample!=null)songSample.start();
            voiceSample.start();preview.setText("停止试听");
        }catch(IOException|RuntimeException bad){stopPreview();note("试听失败，请检查音频文件");}
    }
    private void stopPreview(){
        if(voiceSample!=null){voiceSample.release();voiceSample=null;}
        if(songSample!=null){songSample.release();songSample=null;}
        audioManager.abandonAudioFocusRequest(focus);
        preview.setText("试听人声与配乐");
    }
    protected void onPause(){stopPreview();super.onPause();}
    private void credits(){
        StringBuilder sb=new StringBuilder();
        for(String file:new String[]{"ASSETS.md","LICENSE"}){
            try(BufferedReader r=new BufferedReader(new InputStreamReader(getAssets().open(file),"UTF-8"))){
                String s;while((s=r.readLine())!=null)sb.append(s).append('\n');
            }catch(IOException ignored){}
        }
        new AlertDialog.Builder(this).setTitle("素材与许可").setMessage(sb).setPositiveButton("关闭",null).show();
    }
}
