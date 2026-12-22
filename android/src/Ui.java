package studio.zolicat.eyes;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.content.res.ColorStateList;

abstract class Ui extends Activity {
    static final int INK=0xff143e33, GREEN=0xff15664f, MUTED=0xff526b61, PALE=0xffe6eee3,
        PAPER=0xfffaf9f2, LINE=0xffdee2d7, WHITE=0xfffffff9, W=-2, F=-1;
    Options opts;
    int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    public void onCreate(Bundle b){
        super.onCreate(b);opts=new Options(this);
        if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(false);
        else getWindow().getDecorView().setSystemUiVisibility(0x500|0x2000|0x10);
        if(Build.VERSION.SDK_INT>=29)getWindow().setNavigationBarContrastEnforced(false);
    }
    void insets(View v){
        v.setOnApplyWindowInsetsListener((view,i)->{
            int l=i.getSystemWindowInsetLeft(),t=i.getSystemWindowInsetTop(),r=i.getSystemWindowInsetRight(),b=i.getSystemWindowInsetBottom();
            if(Build.VERSION.SDK_INT>=30){
                Insets s=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                l=s.left;t=s.top;r=s.right;b=s.bottom;
            }
            view.setPadding(l,t,r,b);return i;
        });
    }
    LinearLayout box(boolean row){
        LinearLayout v=new LinearLayout(this);
        v.setOrientation(row?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        v.setGravity(row?Gravity.CENTER_VERTICAL:Gravity.CENTER_HORIZONTAL);return v;
    }
    void add(LinearLayout root,View v,int w,int h,float weight){
        root.addView(v,new LinearLayout.LayoutParams(w>0?dp(w):w,h>0?dp(h):h,weight));
    }
    void row(LinearLayout root,View v,int h){add(root,v,F,h,0);}
    void space(LinearLayout v,int n){add(v,new Space(this),n,n,0);}
    void gap(LinearLayout v){add(v,new Space(this),0,0,1);}
    TextView txt(String label,int size,int col,boolean bold){
        TextView t=new TextView(this);
        t.setText(label);t.setTextSize(size);t.setTextColor(col);t.setGravity(Gravity.CENTER_VERTICAL);
        t.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));
        t.setIncludeFontPadding(false);return t;
    }
    void center(TextView t){t.setGravity(Gravity.CENTER);}
    GradientDrawable bg(int color,float radius){
        GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;
    }
    void tappable(View v,int color,float radius,Runnable act){
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x292c7458),bg(color,radius),bg(0xffffffff,radius)));
        v.setOnClickListener(x->act.run());v.setFocusable(true);
    }
    TextView button(String title,int color,int fill,Runnable act){
        TextView t=txt(title,14,color,true);center(t);t.setMinHeight(dp(46));
        t.setPadding(dp(10),0,dp(10),0);tappable(t,fill,15,act);
        t.setAccessibilityDelegate(new View.AccessibilityDelegate(){
            public void onInitializeAccessibilityNodeInfo(View view,android.view.accessibility.AccessibilityNodeInfo i){
                super.onInitializeAccessibilityNodeInfo(view,i);i.setClassName(Button.class.getName());
            }
        });return t;
    }
    ImageButton icon(String name,String label,int color,int fill,int size,Runnable action){
        ImageButton b=new ImageButton(this);b.setImageDrawable(new Icon(name,color,dp(size)));
        b.setScaleType(ImageView.ScaleType.CENTER);b.setPadding(0,0,0,0);b.setContentDescription(label);
        tappable(b,fill,60,action);return b;
    }
    void divider(LinearLayout parent){View v=new View(this);v.setBackgroundColor(LINE);parent.addView(v,new LinearLayout.LayoutParams(F,1));}
    void note(String t){Toast.makeText(this,t,Toast.LENGTH_SHORT).show();}
    static class Icon extends Drawable{
        final String name;final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);final int size;
        Icon(String n,int color,int px){
            name=n;size=px;p.setColor(color);p.setStrokeWidth(1.8f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
        }
        public int getIntrinsicWidth(){return size;}
        public int getIntrinsicHeight(){return size;}
        public void draw(Canvas c){
            c.save();c.translate(getBounds().left,getBounds().top);
            c.scale(getBounds().width()/24f,getBounds().height()/24f);
            p.setStyle(Paint.Style.STROKE);
            Path f=new Path();
            switch(name){
                case "sliders":
                    for(int y=5;y<=19;y+=7){
                        int x=y==12?8:16;c.drawLine(3,y,x-2,y,p);c.drawLine(x+2,y,21,y,p);c.drawCircle(x,y,2.1f,p);
                    }break;
                case "eye":
                    f.moveTo(1,12);f.cubicTo(7,1,17,1,23,12);f.cubicTo(17,23,7,23,1,12);c.drawPath(f,p);
                    p.setStyle(Paint.Style.FILL);c.drawCircle(12,12,4,p);break;
                case "reset":
                    c.drawArc(new RectF(4,4,20,20),-140,283,false,p);
                    f.moveTo(4,2.8f);f.lineTo(4,8);f.lineTo(9,8);c.drawPath(f,p);break;
                case "list":
                    for(int y=5;y<=19;y+=7){c.drawPoint(3,y,p);c.drawLine(8,y,21,y,p);}break;
                case "back":
                    f.moveTo(15,4);f.lineTo(7,12);f.lineTo(15,20);c.drawPath(f,p);break;
                case "pause":
                    p.setStyle(Paint.Style.FILL);for(int x=6;x<=14;x+=8)c.drawRoundRect(x,4,x+4,20,1,1,p);break;
                default:
                    if(name.equals("prev")){c.scale(-1,1,12,12);}
                    boolean skip=!name.equals("play");
                    if(skip)c.drawLine(19,5,19,19,p);
                    p.setStyle(Paint.Style.FILL_AND_STROKE);p.setStrokeWidth(1.35f);
                    f.moveTo(skip?5:7,5);f.lineTo(skip?15:19,12);f.lineTo(skip?5:7,19);f.close();c.drawPath(f,p);
            }
            c.restore();
        }
        public void setAlpha(int a){p.setAlpha(a);}
        public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
        public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
}
