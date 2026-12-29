package dev.odstudios.aether;

import android.app.Dialog;
import android.content.DialogInterface.*;
import android.view.*;
import android.widget.*;

final class ActionBox {
    private final Main a;
    private final Dialog dialog;
    private final LinearLayout content;
    private String title,message;
    private View field;
    private String[] items;
    private OnClickListener choice;
    private final String[] labels=new String[3];
    private final OnClickListener[] callbacks=new OnClickListener[3];

    ActionBox(Main a){
        this.a=a;
        dialog=new Dialog(a,android.R.style.Theme_Material_Dialog_NoActionBar);
        dialog.setCanceledOnTouchOutside(true);
        content=a.stack(a.panel,26);
        content.setPadding(a.dp(18),a.dp(18),a.dp(18),a.dp(14));
    }
    ActionBox setTitle(String t){title=t;return this;}
    ActionBox setMessage(String m){message=m;return this;}
    ActionBox setView(View v){field=v;return this;}
    ActionBox setOnDismissListener(OnDismissListener l){dialog.setOnDismissListener(l);return this;}
    ActionBox setItems(String[] values,OnClickListener l){items=values;choice=l;return this;}
    ActionBox setPositiveButton(String label,OnClickListener l){labels[0]=label;callbacks[0]=l;return this;}
    ActionBox setNegativeButton(String label,OnClickListener l){labels[1]=label;callbacks[1]=l;return this;}
    ActionBox setNeutralButton(String label,OnClickListener l){labels[2]=label;callbacks[2]=l;return this;}
    private void finish(OnClickListener l,int which){
        if(l!=null)l.onClick(dialog,which);
        dialog.dismiss();
    }
    void show(){
        if(a.isFinishing()||a.isDestroyed())return;
        LinearLayout top=a.line();
        a.flex(top,a.heading(title==null?"Confirm action":title,20));
        top.addView(a.command(R.drawable.ic_close,"Dismiss",dialog::dismiss),a.dp(48),a.dp(48));
        content.addView(top);
        if(message!=null)content.addView(a.label(message,15,a.fg));
        if(field instanceof EditText){
            EditText t=(EditText)field;
            t.setTextColor(a.fg);t.setHintTextColor(a.muted);t.setBackground(a.shape(a.tint,16));
            t.setPadding(a.dp(14),a.dp(14),a.dp(14),a.dp(14));t.setTypeface(a.regular);
        }
        if(field!=null)content.addView(field,-1,-2);
        if(items!=null)for(int i=0;i<items.length;i++){
            int k=i;
            Button b=a.button(items[i],()->finish(choice,k));
            b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);b.setMinHeight(a.dp(50));
            b.setTextColor(a.fg);a.decorate(b,0,R.drawable.ic_chevron_right,a.muted);
            content.addView(b,-1,-2);
        }
        for(int i:new int[]{0,2,1})if(labels[i]!=null){
            int k=i;
            Button b=a.button(labels[i],()->finish(callbacks[k],-1-k));
            b.setMinHeight(a.dp(48));
            boolean destructive=labels[i].matches("Delete|Remove|Clear|Reset");
            a.ripple(b,i==0?(destructive?a.gold:a.lavender):a.panel,22);
            b.setTextColor(i==0?a.ink:destructive?a.gold:a.fg);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=a.dp(i==0?16:4);
            content.addView(b,lp);
        }
        ScrollView scroll=new ScrollView(a);scroll.addView(content);
        dialog.setContentView(scroll);
        Window w=dialog.getWindow();a.protect(w);w.setBackgroundDrawableResource(android.R.color.transparent);
        w.setDimAmount(.55f);w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        dialog.show();
        w.setLayout(Math.min(a.dp(440),a.getWindowManager().getCurrentWindowMetrics().getBounds().width()-a.dp(32)),-2);
    }
}
