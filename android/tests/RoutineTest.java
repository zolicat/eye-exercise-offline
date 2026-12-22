package studio.zolicat.eyes;
import java.io.*;
import java.util.*;
public final class RoutineTest {
    public static void main(String[] args)throws Exception{
        SoundBank bank=new SoundBank(new FileInputStream(args[0]));
        int total=0;
        for(int n:Routine.DEFAULT)total+=n*8;
        assert total==616:total;
        int[] seq={1,2,3,4,5,6,7,8,2,2,3,4,5,6,7,8,3};
        for(int b=0;b<seq.length;b++)assert Routine.number(b)==seq[b];
        assert Routine.number(64)==1;
        assert !Routine.spoken(0)&&!Routine.spoken(11)&&Routine.spoken(1);
        assert !Routine.sweep(10,3)&&Routine.sweep(10,4)&&Routine.sweep(10,7)&&!Routine.sweep(10,8);
        Routine base=new Routine(48,Routine.DEFAULT,false,bank.sizes);
        assert Routine.time(base.length).equals("12:50");
        for(int speed=40;speed<=84;speed+=2){
            for(boolean cues:new boolean[]{true,false}){
                Routine r=new Routine(speed,Routine.DEFAULT,cues,bank.sizes);
                for(int s=0;s<Routine.N;s++){
                    assert r.section(r.start[s])==s;
                    assert r.section(r.start[s+1]-1)==s;
                    if(cues)assert r.beat(s,r.first[s]-1)==-1;
                    assert r.beat(s,r.first[s])==0;
                    for(int b=0;b<r.groups[s]*8;b++){
                        int f=r.first[s]+r.beatTime(b);
                        assert r.beat(s,f)==b;
                        assert r.beat(s,r.first[s]+r.beatTime(b+1)-1)==b;
                        assert base.beat(s,base.map(f,r))==b;
                        assert bank.sizes[Routine.number(b)-1]<r.beatTime(1);
                    }
                    short[] audio=new short[911];
                    int len=bank.render(r,r.start[s+1]-370,audio,true,true,1);
                    assert len==(s==11?370:911);
                    if(s<11 && cues)assert audio[700]==bank.clips[Routine.CUE[s+1]][330];
                }
            }
        }
        int[] large=new int[12]; Arrays.fill(large,32);
        Routine max=new Routine(40,large,true,bank.sizes);
        assert max.length>0&&max.section(max.length)==11;
        short[] test=new short[15000];
        bank.render(base,base.first[2]+base.beatTime(8),test,false,true,1);
        for(int i=0;i<bank.sizes[1];i++)assert test[i]==bank.clips[1][i];
        bank.render(base,base.first[2],test,false,false,1);
        for(short x:test)assert x==0;
        System.out.println("PASS 21 voice files, 12 stages, 23 speeds, timing, transitions, mix and mute");
        System.out.println("Default time with cues: "+Routine.time(new Routine(48,Routine.DEFAULT,true,bank.sizes).length));
    }
}
