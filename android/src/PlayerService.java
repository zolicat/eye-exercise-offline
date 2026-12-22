package studio.zolicat.eyes;

import android.app.*;
import android.content.*;
import android.media.*;
import android.media.session.*;
import android.os.*;
import android.widget.Toast;
import java.io.IOException;

public final class PlayerService extends Service {
    static final String PLAY="play", PAUSE="pause", STOP="stop", NEXT="next", PREV="prev";
    private static final String CHANNEL="exercise";
    private static final AudioAttributes ATTR=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build();
    final class Local extends Binder { PlayerService service(){return PlayerService.this;} }
    private final Local binder=new Local();
    private final Handler main=new Handler(Looper.getMainLooper());
    private Options opts;
    private SoundBank bank;
    private AudioManager manager;
    private AudioFocusRequest focus;
    private MediaSession session;
    private PowerManager.WakeLock wake;
    private AudioTrack track;
    private MediaPlayer music;
    private boolean foreground;
    private int position, origin, previousBar=-1, previousStep=-1;
    private long lastAdvance;
    private int lastHead;
    Routine routine;
    private final Runnable timeout=()->{if(!playing())dismiss();};
    private final BroadcastReceiver unplug=new BroadcastReceiver(){
        public void onReceive(Context c,Intent i){if(AudioManager.ACTION_AUDIO_BECOMING_NOISY.equals(i.getAction()))pause();}
    };
    public void onCreate(){
        super.onCreate();
        opts=new Options(this);
        try{bank=new SoundBank(getAssets().open("voice.bin"));}
        catch(IOException ex){throw new IllegalStateException("Bundled voice missing",ex);}
        routine=opts.routine(bank.sizes);
        int s=Routine.clamp(opts.prefs.getInt("stage",0),0,11);
        int b=Routine.clamp(opts.prefs.getInt("beat",-1),-1,routine.groups[s]*8-1);
        position=b<0?routine.start[s]:routine.first[s]+routine.beatTime(b);
        manager=getSystemService(AudioManager.class);
        focus=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(ATTR)
            .setOnAudioFocusChangeListener(value->{if(value<0)pause();},main).setWillPauseWhenDucked(true).build();
        wake=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"eyes:guide");
        wake.setReferenceCounted(false);
        session=new MediaSession(this,"Eye exercise");
        session.setCallback(new MediaSession.Callback(){
            public void onPlay(){if(foreground)play();}
            public void onPause(){pause();}
            public void onStop(){reset();}
            public void onSkipToNext(){skip(1);}
            public void onSkipToPrevious(){skip(-1);}
        },main);
        getSystemService(NotificationManager.class).createNotificationChannel(
            new NotificationChannel(CHANNEL,"跟练播放",NotificationManager.IMPORTANCE_LOW));
        IntentFilter filter=new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(unplug,filter,Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(unplug,filter);
    }
    public IBinder onBind(Intent intent){return binder;}
    public int onStartCommand(Intent intent,int flags,int id){
        String a=intent==null?"":intent.getAction();
        if(PLAY.equals(a))play();
        else if(PAUSE.equals(a))pause();
        else if(STOP.equals(a))reset();
        else if(NEXT.equals(a))skip(1);
        else if(PREV.equals(a))skip(-1);
        if(!foreground)stopSelf();
        return START_NOT_STICKY;
    }
    boolean playing(){return track!=null;}
    int frame(){
        return track==null?position:Math.min(routine.length,origin+Math.max(0,track.getPlaybackHeadPosition()));
    }
    private void save(){
        int s=position==routine.length?0:routine.section(position);
        int b=position==routine.length?-1:routine.beat(s,position);
        opts.prefs.edit().putInt("stage",s).putInt("beat",b).apply();
    }
    void refresh(){
        if(playing())return;
        Routine next=opts.routine(bank.sizes);
        position=next.map(position,routine);
        routine=next;save();
        if(foreground)notifyPlayback();
    }
    void jump(int step){
        boolean was=playing();
        halt();
        position=routine.start[Routine.clamp(step,0,11)];
        save();
        if(was)play();else if(foreground)notifyPlayback();
    }
    void skip(int dir){jump(routine.section(frame())+dir);}
    void reset(){halt();position=0;save();dismiss();}
    void pause(){
        if(!playing())return;
        halt();save();notifyPlayback();main.postDelayed(timeout,600000);
    }
    private void halt(){
        main.removeCallbacks(monitor);
        if(track!=null){
            position=frame();
            AudioTrack old=track;track=null;
            old.pause();old.flush();
            // A completed writer can leave the final buffered frames playing.
            if(draining==old){old.release();draining=null;}
        }
        if(music!=null){music.release();music=null;}
        manager.abandonAudioFocusRequest(focus);
        if(wake.isHeld())wake.release();
    }
    private void dismiss(){
        main.removeCallbacks(timeout);
        session.setPlaybackState(new PlaybackState.Builder().setActions(0)
            .setState(PlaybackState.STATE_STOPPED,(long)position*1000/Routine.RATE,0).build());
        session.setActive(false);foreground=false;
        stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();
    }
    private void play(){
        if(playing())return;
        main.removeCallbacks(timeout);
        if(position>=routine.length)position=0;
        foreground=true;
        session.setActive(true);
        startForeground(9,notification());
        if(manager.requestAudioFocus(focus)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED){
            dismiss();message("其他应用正在使用音频，请稍后再试");return;
        }
        int size=Math.max(9600,AudioTrack.getMinBufferSize(Routine.RATE,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT));
        AudioFormat format=new AudioFormat.Builder().setSampleRate(Routine.RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build();
        try{
            track=new AudioTrack.Builder().setAudioAttributes(ATTR).setAudioFormat(format).setBufferSizeInBytes(size)
                .setTransferMode(AudioTrack.MODE_STREAM).build();
            origin=position;
            track.setVolume(opts.volume("master"));track.play();
        }catch(RuntimeException bad){
            if(track!=null){track.release();track=null;}
            halt();dismiss();message("无法开始播放，请检查音频设备");return;
        }
        previousStep=previousBar=lastHead=-1;
        lastAdvance=SystemClock.elapsedRealtime();
        wake.acquire((long)(routine.length-position)*1000/Routine.RATE+60000);
        final AudioTrack output=track;
        final Routine plan=routine;
        final int from=position;
        final boolean clicks=opts.enabled("click"),counts=opts.enabled("count");
        final float voice=opts.volume("voice");
        new Thread(()->write(output,plan,from,clicks,counts,voice),"eye-pcm").start();
        playMusic();
        monitor.run();
    }
    private void write(AudioTrack output,Routine plan,int from,boolean clicks,boolean counts,float voice){
        android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_AUDIO);
        try{
            short[] block=new short[960];
            int next=from;
            while(next<plan.length&&output.getPlayState()==AudioTrack.PLAYSTATE_PLAYING){
                int n=bank.render(plan,next,block,clicks,counts,voice);
                int written=output.write(block,0,n,AudioTrack.WRITE_BLOCKING);
                if(written<=0)break;
                next+=written;
            }
        }catch(RuntimeException e){
            main.post(()->{if(track==output){pause();message("播放已中断，请重试");}});
        }finally{
            main.post(()->{
                if(track!=output)output.release();
                else draining=output;
            });
        }
    }
    private AudioTrack draining;
    private void finishPlayback(){
        halt();position=routine.length;save();dismiss();
    }
    private final Runnable monitor=new Runnable(){
        public void run(){
            if(!playing())return;
            int at=frame();
            if(at>=routine.length){finishPlayback();return;}
            if(at!=lastHead){lastAdvance=SystemClock.elapsedRealtime();lastHead=at;}
            else if(SystemClock.elapsedRealtime()-lastAdvance>5000){pause();message("声音输出中断，跟练已暂停");return;}
            int step=routine.section(at);
            int bar=(at>=routine.first[step]?routine.beat(step,at)/8:-1);
            if(previousStep!=step||bar!=previousBar){
                position=at;save();
                if(previousStep!=step)notifyPlayback();
                previousStep=step;previousBar=bar;
            }
            main.postDelayed(this,90);
        }
    };
    private void playMusic(){
        if(!opts.enabled("musicOn")||!opts.song.isFile()||opts.volume("music")==0)return;
        MediaPlayer p=new MediaPlayer();
        music=p;
        p.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
        p.setOnErrorListener((mp,what,extra)->{musicFailed(mp);return true;});
        p.setOnPreparedListener(mp->{
            if(mp!=music)return;
            try{
                int len=mp.getDuration();
                if(len>0)mp.seekTo((int)((long)frame()*1000/Routine.RATE%len));
                mp.setLooping(true);
                float vol=opts.volume("music")*opts.volume("master");
                mp.setVolume(vol,vol);mp.start();
            }catch(RuntimeException bad){musicFailed(mp);}
        });
        try{p.setDataSource(opts.song.getPath());p.prepareAsync();}
        catch(IOException|RuntimeException bad){musicFailed(p);}
    }
    private void musicFailed(MediaPlayer p){
        if(p==music){p.release();music=null;message("背景音乐不可用，已继续播放口令");}
    }
    private void message(String text){Toast.makeText(this,text,Toast.LENGTH_SHORT).show();}
    private Notification.Action action(String id,int icon,String title){
        PendingIntent p=PendingIntent.getService(this,0,new Intent(this,PlayerService.class).setAction(id),
            PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Action.Builder(icon,title,p).build();
    }
    private Notification notification(){
        int s=routine.section(frame());
        PendingIntent intent=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this,CHANNEL).setSmallIcon(R.drawable.eye).setContentIntent(intent)
            .setContentTitle(Routine.LABEL[s]+" · "+Routine.NAME[s]).setContentText("眼保健操")
            .setOnlyAlertOnce(true).setOngoing(playing()).setDeleteIntent(action(STOP,android.R.drawable.ic_media_pause,"结束").actionIntent)
            .setStyle(new Notification.MediaStyle().setMediaSession(session.getSessionToken()).setShowActionsInCompactView(0,1,2))
            .addAction(action(PREV,android.R.drawable.ic_media_previous,"上一节"))
            .addAction(playing()?action(PAUSE,android.R.drawable.ic_media_pause,"暂停"):action(PLAY,android.R.drawable.ic_media_play,"继续"))
            .addAction(action(NEXT,android.R.drawable.ic_media_next,"下一节"))
            .addAction(action(STOP,android.R.drawable.ic_menu_close_clear_cancel,"结束")).build();
    }
    private void notifyPlayback(){
        int at=frame(),s=routine.section(at);
        session.setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE,Routine.LABEL[s]+" · "+Routine.NAME[s])
            .putString(MediaMetadata.METADATA_KEY_ARTIST,"眼保健操").putLong(MediaMetadata.METADATA_KEY_DURATION,(long)routine.length*1000/Routine.RATE).build());
        session.setPlaybackState(new PlaybackState.Builder().setActions(PlaybackState.ACTION_PLAY|PlaybackState.ACTION_PAUSE|
            PlaybackState.ACTION_PLAY_PAUSE|PlaybackState.ACTION_SKIP_TO_NEXT|PlaybackState.ACTION_SKIP_TO_PREVIOUS|PlaybackState.ACTION_STOP)
            .setState(playing()?PlaybackState.STATE_PLAYING:PlaybackState.STATE_PAUSED,(long)at*1000/Routine.RATE,playing()?1:0).build());
        getSystemService(NotificationManager.class).notify(9,notification());
    }
    public void onDestroy(){
        if(playing()){halt();save();}
        main.removeCallbacks(timeout);unregisterReceiver(unplug);session.release();super.onDestroy();
    }
}
