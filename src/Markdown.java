package dev.odstudios.aether;

import android.graphics.*;
import android.text.*;
import android.text.method.LinkMovementMethod;
import android.text.style.*;
import android.view.*;
import android.widget.*;

/**
 * Native Markdown + LaTeX rendering for assistant bubbles.
 * No WebView, no bundled JS, no network: blocks come from Md.parse and
 * inline styles are Android spans, so it works fully offline and adds
 * nothing to the APK. The raw source stays in Main.messages for copy,
 * export and chat history.
 */
final class Markdown {
    private final Main app;
    Markdown(Main app){this.app=app;}

    View render(String raw){
        LinearLayout col=new LinearLayout(app);
        col.setOrientation(LinearLayout.VERTICAL);
        for(Md.Block blk:Md.parse(raw)){
            View v=block(blk);
            if(v!=null){
                var lp=new LinearLayout.LayoutParams(-1,-2);
                lp.bottomMargin=app.dp(blk.type==Md.ITEM?3:8);
                col.addView(v,lp);
            }
        }
        if(col.getChildCount()==0)col.addView(text(raw,16,app.fg));
        // Trim trailing gap so bubbles hug their content.
        var last=(LinearLayout.LayoutParams)col.getChildAt(col.getChildCount()-1).getLayoutParams();
        last.bottomMargin=0;
        return col;
    }

    private View block(Md.Block blk){
        switch(blk.type){
            case Md.HEAD:{
                int[] sizes={22,20,18,16,15,15};
                TextView t=text(blk.text,sizes[Math.min(blk.level,6)-1],app.fg);
                t.setTypeface(app.bold);
                return t;
            }
            case Md.CODE:return code(blk);
            case Md.QUOTE:{
                LinearLayout row=new LinearLayout(app);
                View bar=new View(app);bar.setBackground(app.shape(app.aqua,2));
                row.addView(bar,new LinearLayout.LayoutParams(app.dp(3),-1));
                TextView t=text(blk.text,15,app.muted);
                t.setTypeface(app.regular,Typeface.ITALIC);
                t.setPadding(app.dp(10),app.dp(2),0,app.dp(2));
                row.addView(t,new LinearLayout.LayoutParams(0,-2,1));
                return row;
            }
            case Md.ITEM:{
                LinearLayout row=new LinearLayout(app);
                row.setPadding(app.dp(6+blk.level*16),0,0,0);
                TextView mark=app.label(blk.extra,15,app.aqua);
                mark.setTypeface(app.bold);mark.setPadding(0,app.dp(1),app.dp(4),0);
                mark.setMinWidth(app.dp(blk.extra.length()>1?30:18));
                row.addView(mark);
                TextView t=text(blk.text,16,app.fg);t.setPadding(0,0,0,0);
                row.addView(t,new LinearLayout.LayoutParams(0,-2,1));
                return row;
            }
            case Md.TABLE:return table(blk);
            case Md.RULE:{
                View v=new View(app);
                v.setBackgroundColor((app.muted&0xffffff)|0x55000000);
                v.setLayoutParams(new LinearLayout.LayoutParams(-1,app.dp(1)));
                return v;
            }
            case Md.MATH:{
                TextView t=new TextView(app);
                t.setText(Md.latex(blk.text));
                t.setTextSize(17);t.setTextColor(app.fg);
                t.setTypeface(Typeface.create("serif",Typeface.ITALIC));
                t.setGravity(Gravity.CENTER);t.setTextIsSelectable(true);
                t.setBackground(app.shape(app.panel,14));
                t.setPadding(app.dp(12),app.dp(10),app.dp(12),app.dp(10));
                t.setLineSpacing(app.dp(3),1);
                return t;
            }
            default:return text(blk.text,16,app.fg);
        }
    }

    private View code(Md.Block blk){
        LinearLayout box=app.stack(app.panel,14);
        box.setPadding(app.dp(10),app.dp(6),app.dp(6),app.dp(8));
        LinearLayout head=new LinearLayout(app);head.setGravity(Gravity.CENTER_VERTICAL);
        TextView lang=app.label(blk.extra.isEmpty()?"code":blk.extra,11,app.muted);
        lang.setTypeface(Typeface.MONOSPACE);lang.setPadding(app.dp(4),0,0,0);
        head.addView(lang,new LinearLayout.LayoutParams(0,-2,1));
        Button copy=app.button("Copy",()->app.copyText(blk.text,"Code copied"));
        copy.setTextSize(12);copy.setMinHeight(app.dp(34));
        head.addView(copy);
        box.addView(head);
        TextView body=new TextView(app);
        body.setText(blk.text);body.setTextSize(13);body.setTextColor(app.fg);
        body.setTypeface(Typeface.MONOSPACE);body.setTextIsSelectable(true);
        body.setPadding(app.dp(4),app.dp(2),app.dp(10),app.dp(2));
        body.setLineSpacing(app.dp(2),1);
        HorizontalScrollView scroll=new HorizontalScrollView(app);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.addView(body);
        box.addView(scroll);
        return box;
    }

    private View table(Md.Block blk){
        LinearLayout grid=new LinearLayout(app);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setBackground(app.shape(app.panel,12));
        grid.setPadding(app.dp(4),app.dp(4),app.dp(4),app.dp(4));
        for(int r=0;r<blk.rows.size();r++){
            LinearLayout row=new LinearLayout(app);
            if(r==0)row.setBackground(app.shape(app.tint,8));
            for(String cell:blk.rows.get(r)){
                TextView t=text(cell,14,app.fg);
                if(r==0)t.setTypeface(app.bold);
                t.setMinWidth(app.dp(92));
                t.setPadding(app.dp(8),app.dp(6),app.dp(8),app.dp(6));
                row.addView(t,new LinearLayout.LayoutParams(0,-2,1));
            }
            grid.addView(row);
        }
        HorizontalScrollView scroll=new HorizontalScrollView(app);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.addView(grid,new ViewGroup.LayoutParams(-2,-2));
        return scroll;
    }

    TextView text(String inline,int size,int color){
        TextView t=new TextView(app);
        t.setText(inline(inline));
        t.setTextSize(size);t.setTextColor(color);
        t.setTypeface(app.regular);
        t.setLineSpacing(app.dp(3),1);
        t.setTextIsSelectable(true);
        t.setMovementMethod(LinkMovementMethod.getInstance());
        t.setHighlightColor((app.lavender&0xffffff)|0x44000000);
        return t;
    }

    /** Inline styles: **bold**, *italic*, `code`, ~~strike~~, [label](url),
     *  $math$, \(math\) and bare https links. */
    CharSequence inline(String s){
        SpannableStringBuilder out=new SpannableStringBuilder();
        int i=0,n=s.length();
        while(i<n){
            char c=s.charAt(i);
            // Inline code (single or double backtick)
            if(c=='`'){
                int ticks=s.startsWith("``",i)?2:1;
                int end=s.indexOf(ticks==2?"``":"`",i+ticks);
                if(end>i){
                    int start=out.length();
                    out.append(s,i+ticks,end);
                    out.setSpan(new TypefaceSpan("monospace"),start,out.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    out.setSpan(new BackgroundColorSpan(app.tint),start,out.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    out.setSpan(new ForegroundColorSpan(app.aqua),start,out.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    i=end+ticks;continue;
                }
            }
            // Inline math $...$ or \(...\)
            if((c=='$'&&i+1<n&&s.charAt(i+1)!='$')||s.startsWith("\\(",i)){
                boolean dollar=c=='$';
                int from=i+(dollar?1:2);
                int end=dollar?s.indexOf('$',from):s.indexOf("\\)",from);
                String math=end>from?s.substring(from,end):"";
                // Guard against prices: "$5 and $10" is not math.
                boolean looksMath=!math.isEmpty()&&!math.contains("\n")
                    &&!Character.isWhitespace(math.charAt(0))
                    &&!Character.isWhitespace(math.charAt(math.length()-1))
                    &&(math.contains("\\")||math.contains("^")||math.contains("_")
                        ||!math.contains(" "));
                if(looksMath){
                    int start=out.length();
                    out.append(Md.latex(s.substring(from,end)));
                    out.setSpan(new TypefaceSpan("serif"),start,out.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    out.setSpan(new StyleSpan(Typeface.ITALIC),start,out.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    i=end+(dollar?1:2);continue;
                }
            }
            // Bold / italic / strike
            String[] marks={"**","__","~~","*","_"};
            boolean styled=false;
            for(String mark:marks){
                if(!s.startsWith(mark,i))continue;
                if(mark.equals("_")&&i>0&&Character.isLetterOrDigit(s.charAt(i-1)))continue;
                int end=s.indexOf(mark,i+mark.length());
                if(end<=i+mark.length())continue;
                String inner=s.substring(i+mark.length(),end);
                if(inner.contains("\n\n"))continue;
                int start=out.length();
                out.append(inline(inner));
                Object span=mark.equals("~~")?new StrikethroughSpan()
                    :new StyleSpan(mark.length()==2?Typeface.BOLD:Typeface.ITALIC);
                out.setSpan(span,start,out.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                i=end+mark.length();styled=true;break;
            }
            if(styled)continue;
            // [label](https://...)
            if(c=='['){
                int mid=s.indexOf("](",i),end=mid<0?-1:s.indexOf(')',mid);
                if(mid>i&&end>mid){
                    String label=s.substring(i+1,mid),url=s.substring(mid+2,end).trim();
                    if(url.startsWith("https://")){
                        int start=out.length();out.append(inline(label));
                        out.setSpan(link(url),start,out.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                        i=end+1;continue;
                    }
                }
            }
            // Bare https link
            if(s.startsWith("https://",i)&&(i==0||Character.isWhitespace(s.charAt(i-1)))){
                int end=i;while(end<n&&!Character.isWhitespace(s.charAt(end)))end++;
                String url=s.substring(i,end).replaceAll("[).,;]+$","");
                int start=out.length();out.append(url);
                out.setSpan(link(url),start,out.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                i=i+url.length();continue;
            }
            out.append(c);i++;
        }
        return out;
    }
    private ClickableSpan link(String url){
        return new ClickableSpan(){
            public void onClick(View v){
                // Downloaded/model text never launches anything on its own:
                // a tap is required, and offline mode blocks the browser too.
                if(app.mode==0)app.notice("Offline • link not opened");
                else app.openBrowser(url);
            }
            public void updateDrawState(TextPaint ds){
                ds.setColor(app.aqua);ds.setUnderlineText(true);
            }
        };
    }
}
