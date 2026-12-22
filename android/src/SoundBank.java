package studio.zolicat.eyes;

import java.io.*;
import java.nio.*;

final class SoundBank {
    final short[][] clips=new short[21][];
    final int[] sizes=new int[21];
    final short[][] tick=new short[3][];
    SoundBank(InputStream raw)throws IOException{
        try(DataInputStream in=new DataInputStream(new BufferedInputStream(raw))){
            for(int i=0;i<clips.length;i++){
                int n=in.readInt();
                if(n<=0||n>Routine.RATE*12)throw new IOException("Invalid voice length");
                sizes[i]=n;
                byte[] bytes=new byte[2*n]; in.readFully(bytes);
                clips[i]=new short[n];
                ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(clips[i]);
            }
        }
        for(int i=0;i<3;i++){
            int n=Routine.RATE*(i==0?16:8)/100;
            tick[i]=new short[n];
            double omega=2*Math.PI*(i==0?880:i==1?620:440)/Routine.RATE;
            for(int j=0;j<n;j++){
                double envelope=Math.min(1,j/150.0)*Math.exp(-6.0*j/n);
                tick[i][j]=(short)(Math.sin(omega*j)*envelope*(i==0?5300:2400));
            }
        }
    }
    // All transitions occur in PCM frames, independent of UI scheduling.
    int render(Routine r, int frame, short[] out, boolean clicks, boolean counts, float voice){
        int filled=0;
        while(filled<out.length && frame<r.length){
            int i=r.section(frame), b=r.beat(i,frame);
            int offset=frame-(b<0?r.start[i]:r.first[i]+r.beatTime(b));
            int end=b<0?r.first[i]:r.first[i]+r.beatTime(b+1);
            int n=Math.min(out.length-filled,end-frame);
            int clip=b<0?Routine.CUE[i]:counts&&Routine.spoken(i)?Routine.number(b)-1:-1;
            short[] tone=clicks&&b>=0?tick[b%8==0?0:b%8==4?1:2]:null;
            for(int j=0;j<n;j++,offset++){
                float v=clip>=0&&offset<sizes[clip]?clips[clip][offset]*voice:0;
                if(tone!=null&&offset<tone.length)v+=tone[offset];
                out[filled++]=(short)Routine.clamp(Math.round(v),-32768,32767);
            }
            frame+=n;
        }
        return filled;
    }
}
