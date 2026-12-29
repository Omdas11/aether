package dev.odstudios.aether;

import android.graphics.*;
import android.view.View;

/** Density-independent vector art shared by the chat and profile. */
final class Art extends View {
    final Main app;
    final long[] values;
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    Art(Main app,long[] values){super(app);this.app=app;this.values=values;}
    protected void onDraw(Canvas canvas){
        float scale=Math.min(getWidth(),getHeight())/120f;
        canvas.translate(getWidth()/2f,getHeight()/2f);canvas.scale(scale,scale);
        p.setStyle(Paint.Style.STROKE);
        if(values!=null){
            long sum=values[1]+values[2]+values[3];
            p.setStrokeWidth(10);p.setColor(app.tint);
            canvas.drawCircle(0,0,47,p);
            float start=-90;
            int[] colors={app.lavender,app.aqua,app.gold};
            for(int i=0;sum>0&&i<3;i++){
                float angle=360f*values[i+1]/sum;
                p.setColor(colors[i]);canvas.drawArc(-47,-47,47,47,start,Math.max(0,angle-2),false,p);start+=angle;
            }
            p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);p.setColor(app.fg);
            p.setTextSize(21);p.setFakeBoldText(true);canvas.drawText(String.valueOf(values[0]),0,0,p);
            p.setFakeBoldText(false);p.setColor(app.muted);p.setTextSize(12);canvas.drawText("runs",0,17,p);
            return;
        }
        p.setStrokeCap(Paint.Cap.ROUND);
        for(int i=0;i<3;i++){
            canvas.save();canvas.rotate(20+60*i);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);
            p.setShader(new LinearGradient(-48,0,48,0,app.lavender,app.aqua,Shader.TileMode.CLAMP));
            canvas.drawOval(-51,-17,51,17,p);p.setShader(null);
            p.setStyle(Paint.Style.FILL);p.setColor(i==1?app.aqua:app.lavender);canvas.drawCircle(51,0,4,p);
            canvas.restore();
        }
        p.setColor(app.fg);canvas.drawCircle(0,0,6,p);
    }
}
