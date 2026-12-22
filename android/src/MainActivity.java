package studio.zolicat.eyes;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.Locale;

public final class MainActivity extends Ui {
    private PlayerService player;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private GuideView guide;
    private ImageView wallpaper;
    private TextView label,title,detail,group,count,clock,duration,tempo;
    private ImageButton toggle,prev,next;
    private TextView[] beats=new TextView[8];
    private ProgressBar progress;
    private View base;
    private boolean visible,bound,wasPlaying;
    private long lastWallpaper=-1;
    private int lastBeat=-10,lastStage=-2,lastSecond=-1;
    private Routine shown;
    private final ServiceConnection link=new ServiceConnection(){
        public void onServiceConnected(ComponentName name,IBinder binder){
            player=((PlayerService.Local)binder).service();
            player.refresh();refresh();
        }
        public void onServiceDisconnected(ComponentName name){player=null;handler.removeCallbacks(update);}
    };
    private final Runnable update=()->tick();
    private void refresh(){shown=null;handler.removeCallbacks(update);tick();}
    public void onCreate(Bundle state){
        super.onCreate(state);
        int sw=getResources().getConfiguration().screenWidthDp;
        int sh=getResources().getConfiguration().screenHeightDp;
        boolean wide=sw>=580&&sw>sh;
        boolean compact=sh<(wide?510:730);
        boolean small=!wide&&sh<650;
        FrameLayout canvas=new FrameLayout(this);
        wallpaper=new ImageView(this);
        wallpaper.setScaleType(ImageView.ScaleType.CENTER_CROP);
        canvas.addView(wallpaper,new FrameLayout.LayoutParams(F,F));
        View wash=new View(this);wash.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0xb4faf9ec,0x86faf8e7,0x73f5f4de,0xa6f6f4e7}));
        canvas.addView(wash,new FrameLayout.LayoutParams(F,F));
        FrameLayout safe=new FrameLayout(this);insets(safe);canvas.addView(safe,new FrameLayout.LayoutParams(F,F));
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);
        safe.addView(scroll,new FrameLayout.LayoutParams(F,F));
        LinearLayout root=box(false);base=root;root.setPadding(dp(small?10:14),dp(small?0:3),dp(small?10:14),dp(small?4:10));
        scroll.addView(root,new ScrollView.LayoutParams(F,W));
        LinearLayout bar=box(true);bar.setPadding(dp(6),0,dp(2),0);
        ImageView logo=new ImageView(this);logo.setImageDrawable(new Icon("eye",GREEN,dp(26)));
        add(bar,logo,30,40,0);space(bar,7);TextView brand=txt("眼保健操",18,INK,true);
        brand.setLetterSpacing(.05f);add(bar,brand,0,46,1);
        add(bar,icon("sliders","播放设置",INK,0xcdfbfaf1,22,this::settings),46,46,0);
        row(root,bar,compact?49:56);
        LinearLayout layout=box(wide);layout.setGravity(Gravity.CENTER);
        add(root,layout,F,0,1);
        LinearLayout art=box(false);art.setGravity(Gravity.CENTER_HORIZONTAL);
        space(art,small?1:compact?4:13);
        label=txt("",13,GREEN,true);label.setLetterSpacing(.04f);center(label);row(art,label,small?18:24);
        title=txt("放松闭眼",compact?25:29,INK,true);center(title);title.setLetterSpacing(.035f);
        title.setAutoSizeTextTypeUniformWithConfiguration(17,compact?25:30,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        title.setSingleLine(true);row(art,title,small?31:compact?38:46);
        detail=txt("",14,INK,false);center(detail);detail.setMinHeight(dp(small?22:28));row(art,detail,W);
        guide=new GuideView(this);guide.setMinimumHeight(dp(wide?140:small?96:154));add(art,guide,F,0,1);
        if(wide)add(layout,art,0,F,1);else add(layout,art,F,0,1);
        LinearLayout panel=box(false);
        panel.setBackground(bg(0xf4fdfcf5,26));
        panel.setPadding(dp(small?12:18),dp(small?6:compact?12:18),dp(small?12:18),dp(small?1:6));
        LinearLayout meta=box(true);
        group=txt("",14,INK,true);count=txt("",13,MUTED,false);
        add(meta,group,0,28,1);add(meta,count,W,28,0);row(panel,meta,28);
        LinearLayout strip=box(true);strip.setGravity(Gravity.CENTER);
        for(int i=0;i<8;i++){
            TextView dot=txt(String.valueOf(i+1),15,INK,true);
            dot.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));center(dot);
            beats[i]=dot;FrameLayout cell=new FrameLayout(this);
            int width=Math.min(34,(Math.min(548,wide?sw/2:sw)-64)/8-2);
            cell.addView(dot,new FrameLayout.LayoutParams(dp(width),dp(width),Gravity.CENTER));
            add(strip,cell,0,42,1);
        }
        row(panel,strip,small?34:compact?40:47);space(panel,small?3:compact?7:12);
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(GREEN));
        progress.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(LINE));
        progress.setMax(10000);progress.setContentDescription("全程进度");row(panel,progress,8);
        LinearLayout timing=box(true);
        clock=txt("00:00",12,GREEN,true);duration=txt("",12,MUTED,false);
        for(TextView t:new TextView[]{clock,duration})t.setTypeface(Typeface.MONOSPACE);
        add(timing,clock,W,23,0);gap(timing);add(timing,duration,W,23,0);row(panel,timing,24);
        LinearLayout controls=box(true);controls.setGravity(Gravity.CENTER);
        prev=icon("prev","上一节",INK,0,26,()->skip(-1));next=icon("next","下一节",INK,0,26,()->skip(1));
        toggle=icon("play","开始",WHITE,GREEN,33,this::play);
        gap(controls);add(controls,prev,50,52,0);gap(controls);
        int playSize=small?52:compact?61:70;add(controls,toggle,playSize,playSize,0);
        gap(controls);add(controls,next,50,52,0);gap(controls);row(panel,controls,playSize+6);
        space(panel,small?2:compact?6:14);divider(panel);
        LinearLayout foot=box(true);
        TextView list=button("动作",INK,0,this::list);
        list.setCompoundDrawablesWithIntrinsicBounds(new Icon("list",GREEN,dp(17)),null,null,null);
        list.setCompoundDrawablePadding(dp(4));
        add(foot,list,W,48,0);gap(foot);tempo=button("48 BPM",GREEN,0,this::settings);
        add(foot,tempo,W,48,0);gap(foot);
        TextView restart=button("重置",INK,0,()->{if(player!=null){player.reset();refresh();}});
        restart.setCompoundDrawablesWithIntrinsicBounds(new Icon("reset",GREEN,dp(17)),null,null,null);
        restart.setCompoundDrawablePadding(dp(4));add(foot,restart,W,48,0);row(panel,foot,50);
        if(wide)add(layout,panel,Math.min(414,sw/2-12),W,0);
        else add(layout,panel,sw>560?520:F,W,0);
        setContentView(canvas);
    }
    private void settings(){
        if(player!=null)player.pause();
        startActivity(new Intent(this,SettingsActivity.class));
    }
    private void play(){
        if(player==null)return;
        if(player.playing())player.pause();
        else startForegroundService(new Intent(this,PlayerService.class).setAction(PlayerService.PLAY));
        refresh();handler.postDelayed(this::syncOnce,140);
    }
    private void syncOnce(){if(visible)refresh();}
    private void skip(int n){if(player!=null){player.skip(n);refresh();}}
    private void list(){
        if(player==null)return;
        Routine r=player.routine;int current=r.section(player.frame());
        LinearLayout content=box(false);content.setPadding(dp(12),dp(12),dp(12),dp(16));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("选择动作").setNegativeButton("返回",null).create();
        for(int i=0;i<Routine.N;i++){
            int s=i;
            LinearLayout line=box(true);line.setPadding(dp(12),dp(4),dp(12),dp(4));
            tappable(line,s==current?PALE:0,12,()->{if(player!=null){player.jump(s);refresh();}dialog.dismiss();});
            add(line,txt(Routine.LABEL[i],12,GREEN,true),54,45,0);
            add(line,txt(Routine.NAME[i],15,INK,s==current),0,W,1);space(line,5);
            add(line,txt(r.groups[i]+" 组",12,MUTED,false),W,45,0);row(content,line,W);
        }
        ScrollView scroll=new ScrollView(this);scroll.addView(content);dialog.setView(scroll);dialog.show();
        scroll.post(()->scroll.scrollTo(0,Math.max(0,content.getChildAt(current).getTop()-dp(100))));
    }
    protected void onStart(){
        super.onStart();visible=true;
        bound=bindService(new Intent(this,PlayerService.class),link,BIND_AUTO_CREATE);
        long stamp=opts.image.lastModified();
        if(lastWallpaper!=stamp){
            lastWallpaper=stamp;
            Bitmap bg=opts.image.exists()?BitmapFactory.decodeFile(opts.image.getPath()):null;
            if(bg==null)try(InputStream in=getAssets().open("zen-bamboo-bg.png")){bg=BitmapFactory.decodeStream(in);}catch(IOException ignored){}
            wallpaper.setImageBitmap(bg);
        }
    }
    protected void onStop(){
        visible=false;handler.removeCallbacksAndMessages(null);base.setKeepScreenOn(false);
        if(bound)unbindService(link);bound=false;player=null;super.onStop();
    }
    private void tick(){
        if(!visible||player==null)return;
        Routine r=player.routine;
        int at=player.frame(),s=r.section(at),b=r.beat(s,at);
        boolean done=at>=r.length,active=player.playing();
        boolean changed=shown!=r||s!=lastStage||active!=wasPlaying||done!=(lastSecond==-2);
        if(changed||lastBeat!=b){
            lastStage=s;wasPlaying=active;lastBeat=b;shown=r;
            label.setText(done?"本次练习已完成":Routine.LABEL[s]+"    ·    "+String.format(Locale.ROOT,"%02d / 12",s+1));
            title.setText(done?"练习结束":Routine.task(s,b));
            detail.setText(done?"可以休息一下了":Routine.hint(s,b));
            boolean ready=at==0&&!active;
            group.setText(done?"收势结束":ready?"准备开始":b<0?(active?"动作口令":"准备就绪"):"第 "+(b/8+1)+" / "+r.groups[s]+" 组");
            count.setText(done?"可重新开始":ready?"共 12 段":b<0?(active?"即将开始":r.groups[s]+" 组八拍"):(b+1)+" / "+r.groups[s]*8+" 拍");
            for(int k=0;k<8;k++){
                boolean selected=b>=0&&k==b%8&&!done;
                beats[k].setText(String.valueOf(Routine.number(Math.max(0,b)/8*8+k)));
                beats[k].setTextColor(selected?WHITE:GREEN);
                beats[k].setBackground(bg(selected?GREEN:PALE,30));
            }
            if(changed){
                tempo.setText(r.bpm+" BPM");duration.setText(Routine.time(r.length));
                toggle.setImageDrawable(new Icon(active?"pause":"play",WHITE,dp(33)));
                toggle.setContentDescription(active?"暂停":done?"重新开始":at==0?"开始":"继续");
                prev.setEnabled(s>0);prev.setAlpha(s>0?1:.32f);next.setEnabled(s<11);next.setAlpha(s<11?1:.32f);
                base.setKeepScreenOn(active);
            }
        }
        if(changed||lastSecond!=at/Routine.RATE){
            clock.setText(Routine.time(at));lastSecond=done?-2:at/Routine.RATE;
        }
        progress.setProgress((int)(10000L*at/r.length));
        if(active||changed)guide.update(s,b,b<0?1:(at-r.first[s]-r.beatTime(b))/(float)r.beatTime(1));
        handler.postDelayed(update,active?(Routine.sweep(s,b)?33:75):430);
    }
}
