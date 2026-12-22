package studio.zolicat.eyes;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.io.*;

final class GuideView extends View {
    private final Bitmap[] heads=new Bitmap[2];
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Path path=new Path();
    private final RectF dest=new RectF();
    private final float d=getResources().getDisplayMetrics().density;
    private static final Xfermode MASK=new PorterDuffXfermode(PorterDuff.Mode.DST_IN);
    private int stage,beat=-1;
    private float phase;
    private Shader fade;
    GuideView(Context c){
        super(c);
        heads[0]=asset("plaster-head.png");heads[1]=asset("plaster-back-head-fengchi.png");
    }
    private Bitmap asset(String name){
        try(InputStream in=getContext().getAssets().open(name)){return BitmapFactory.decodeStream(in);}
        catch(IOException e){throw new IllegalStateException(e);}
    }
    void update(int s,int b,float part){
        if(s!=stage||b!=beat){
            setContentDescription(Routine.task(s,b)+"。"+Routine.hint(s,b));
        }
        stage=s;beat=b;phase=part;invalidate();
    }
    protected void onSizeChanged(int w,int h,int ow,int oh){
        float size=Math.min(w*0.95f,h*1.02f);
        float cx=w/2f,cy=h/2f;
        dest.set(cx-size/3,cy-size/2,cx+size/3,cy+size/2);
        fade=new RadialGradient(cx,cy,size*.52f,new int[]{0xffffffff,0xffffffff,0},
            new float[]{0,.72f,1},Shader.TileMode.CLAMP);
        Matrix m=new Matrix();m.setScale(.65f,1,cx,cy);fade.setLocalMatrix(m);
    }
    protected void onDraw(Canvas c){
        float x=getWidth()/2f,y=getHeight()/2f,r=Math.min(getWidth()*.415f,getHeight()*.44f);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(d);
        paint.setColor(0x55527c5c);c.drawCircle(x,y,r,paint);
        paint.setColor(0x35ffffff);c.drawCircle(x,y,r+5*d,paint);
        paint.setColor(0x99527c5c);
        for(int k=-1;k<=1;k+=2)c.drawCircle(x+k*r,y,2.5f*d,paint);
        paint.setStyle(Paint.Style.FILL);
        int layer=c.saveLayer(dest,null);
        paint.setColor(Color.WHITE);c.drawBitmap(heads[stage==2?1:0],null,dest,paint);
        paint.setShader(fade);paint.setXfermode(MASK);
        c.drawRect(dest,paint);paint.setShader(null);paint.setXfermode(null);
        c.restoreToCount(layer);
        if(Routine.DOT[stage].length==0)return;
        boolean sweep=Routine.sweep(stage,beat);
        float u=dest.width()/1024,x0=dest.left,y0=dest.top;
        if(sweep){
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2*d);paint.setStrokeCap(Paint.Cap.ROUND);paint.setColor(Ui.GREEN);
            for(int side=-1;side<=1;side+=2){
                path.reset();path.moveTo(x+side*62*u,y0+529*u);
                path.quadTo(x+side*113*u,y0+480*u,x+side*175*u,y0+530*u);c.drawPath(path,paint);
            }
        }
        for(int side=-1;side<=1;side+=2){
            float px=x+side*(512-Routine.DOT[stage][0])*u,py=y0+Routine.DOT[stage][1]*u;
            if(sweep){
                float t=((beat%2)+phase)*.5f;
                px=x+side*(62+102*t+11*t*t)*u;py=y0+(529-98*t+99*t*t)*u;
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0x42c07424);c.drawCircle(px,py,d*(9+4*(1-phase)),paint);
            paint.setColor(0xfffdf6df);c.drawCircle(px,py,6*d,paint);
            paint.setColor(0xffb34e15);c.drawCircle(px,py,4.1f*d,paint);
        }
    }
}
