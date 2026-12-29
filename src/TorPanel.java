package dev.odstudios.aether;

import android.text.*;
import android.content.Intent;
import android.content.ActivityNotFoundException;
import android.view.*;
import android.widget.*;
import java.util.*;

/** A separate window and transient view tree. No messages enter Main's transcript. */
final class TorPanel {
    private static final String ENABLE="tor.reader.enabled", PROXY="tor.reader.proxy",
        ALLOW="tor.reader.allowed", LIMIT="tor.reader.limit";
    private static final String ORBOT="org.torproject.android";
    private final Main app;
    private Intent orbot(){return app.getPackageManager().getLaunchIntentForPackage(ORBOT);}
    private boolean available(String endpoint){
        // The embedded daemon may take 9050 if it starts before Orbot.
        return orbot()!=null&&(app.mode!=2||(app.routes.port()>0&&app.routes.port()!=TorFetcher.port(endpoint)));
    }
    private Session session;
    TorPanel(Main app){this.app=app;}
    private boolean enabled(){return app.prefs.getBoolean(ENABLE,false);}
    private String proxy(){return app.prefs.getString(PROXY,TorFetcher.DEFAULT);}
    private int limit(){return app.prefs.getInt(LIMIT,8000);}
    private Set<String> domains(){return new TreeSet<>(app.prefs.getStringSet(ALLOW,Collections.emptySet()));}
    private Main.Sheet sheet(String name){
        Main.Sheet s=app.new Sheet(name);
        s.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        s.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        s.list.setSaveFromParentEnabled(false);
        s.list.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        s.list.setImportantForContentCapture(View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS);
        return s;
    }
    private Button action(Main.Sheet s,String title,Runnable r){
        Button b=app.button(title,r);app.ripple(b,app.tint,20);b.setTextColor(app.lavender);s.add(b);return b;
    }
    private EditText field(Main.Sheet s,String hint,int max){
        EditText t=s.field(hint,false);
        t.setTextClassifier(android.view.textclassifier.TextClassifier.NO_OP);
        t.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});
        t.setInputType(t.getInputType()|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        return t;
    }
    void settings(){
        clear();
        Main.Sheet s=sheet("Tor / Privacy");
        s.caption("ORBOT · LOCAL TOR DAEMON");
        TextView orbotState=s.block("Start Tor in Orbot and confirm its SOCKS port. Aether sends no page address when opening Orbot. A SOCKS greeting alone cannot verify who owns the port.");
        action(s,"Open Orbot",()->{
            Intent launch=orbot();
            if(launch!=null)try{app.startActivity(launch);return;}
            catch(ActivityNotFoundException|SecurityException ignored){}
            orbotState.setText("Install the official Orbot app (org.torproject.android) and return here.");
        });
        Switch toggle=new Switch(app);
        toggle.setText("Enable Tor proxy");toggle.setTextColor(app.fg);toggle.setChecked(enabled());
        toggle.setMinimumHeight(app.dp(48));s.add(toggle);
        s.caption("ORBOT SOCKS5 PROXY URL");
        EditText address=field(s,TorFetcher.DEFAULT,64);address.setText(proxy());
        TextView feedback=s.block("Test sends only a local SOCKS5 greeting.");
        TorFetcher[] testing={null};
        Runnable cancel=()->{if(testing[0]!=null)testing[0].cancel();testing[0]=null;};
        s.setOnDismissListener(d->cancel.run());
        toggle.setOnCheckedChangeListener((v,on)->{
            cancel.run();app.prefs.edit().putBoolean(ENABLE,on).apply();
            feedback.setText(on?"Reader enabled. Save changes before reading.":"Reader disabled.");
        });
        action(s,"Test connection",()->{
            if(!enabled()){feedback.setText("Enable the proxy first.");return;}
            String value=address.getText().toString().trim();
            try{TorFetcher.port(value);}catch(IllegalArgumentException e){feedback.setText(e.getMessage());return;}
            if(!available(value)){feedback.setText("Open Orbot first. Its port must be separate from Aether’s built-in Tor listener.");return;}
            cancel.run();
            TorFetcher test=new TorFetcher(3000);testing[0]=test;feedback.setText("Checking loopback…");
            app.worker.execute(()->{
                boolean ok;
                try{test.test(value);ok=true;}catch(Exception e){ok=false;}
                String result=ok?"SOCKS5 responded on "+value+".":"No SOCKS5 response. Check Orbot and its port.";
                app.runOnUiThread(()->{if(testing[0]==test&&s.isShowing())feedback.setText(result);});
            });
        });
        s.caption("MAX CONTENT LENGTH · 1–32,000 CHARACTERS");
        EditText length=field(s,"8000",5);length.setInputType(InputType.TYPE_CLASS_NUMBER);length.setText(""+limit());
        action(s,"Save proxy and length",()->{
            String value=address.getText().toString().trim();
            try{TorFetcher.port(value);}catch(IllegalArgumentException e){feedback.setText(e.getMessage());return;}
            int n;
            try{n=Integer.parseInt(length.getText().toString());}catch(NumberFormatException e){n=0;}
            if(n<1||n>32000){length.setError("Use 1–32,000");return;}
            app.prefs.edit().putString(PROXY,value).putInt(LIMIT,n).apply();
            feedback.setText("Saved on this device.");
        });
        s.caption("APPROVED V3 DOMAINS");
        s.block("Only exact hostnames are allowed. Approved domains persist until removed. URLs, page text and answers are never saved.");
        EditText domain=field(s,"56 base32 characters + .onion",256);
        LinearLayout rows=new LinearLayout(app);rows.setOrientation(LinearLayout.VERTICAL);
        Runnable refresh=()->{
            rows.removeAllViews();
            if(domains().isEmpty())rows.addView(app.label("All domains blocked",14,app.muted));
            for(String host:domains()){
                TextView t=app.label(host,13,app.fg);rows.addView(t);
                rows.addView(app.button("Remove domain",()->{
                    Set<String> set=domains();set.remove(host);app.prefs.edit().putStringSet(ALLOW,set).apply();
                    rows.removeAllViews();s.dismiss();settings();
                }));
            }
        };
        action(s,"Approve domain",()->{
            try{
                String host=TorFetcher.domain(domain.getText().toString().trim());
                Set<String> set=domains();set.add(host);app.prefs.edit().putStringSet(ALLOW,set).apply();
                domain.setText("");refresh.run();
            }catch(IllegalArgumentException e){domain.setError(e.getMessage());}
        });
        s.add(rows);refresh.run();
        s.item("Open private Tor reader",this::open);
        action(s,"Clear Tor session data",()->{
            cancel.run();clear();domain.setText("");feedback.setText("Session cleared. Approved domains kept.");
        });
        s.show();
    }
    void clear(){
        Session old=session;
        if(old!=null){session=null;old.wipe();old.window.dismiss();}
    }
    void open(){
        if(app.busy){app.notice("Finish the current task first.");return;}
        clear();
        if(!enabled()||domains().isEmpty()||orbot()==null){
            Main.Sheet s=sheet("Private Tor reader");
            s.block("Install and start Orbot, enable the proxy and approve a v3 domain in Tor / Privacy before reading.");
            s.item("Tor / Privacy",this::settings);s.show();return;
        }
        if(app.mode==0){
            Main.Sheet s=sheet("Aether is offline");
            s.block("Enable networking first. The reader always uses Orbot’s configured local SOCKS5 port, even in HTTPS mode.");
            s.item("Open Connections",app::choose);s.show();return;
        }
        if(!available(proxy())){
            Main.Sheet s=sheet("Orbot port unavailable");
            s.block("Aether’s built-in Tor is starting or using the same port. Wait for it to connect or set a different Orbot port.");
            s.item("Tor / Privacy",this::settings);s.show();return;
        }
        session=new Session();session.window.show();
    }

    private final class Session {
        final Main.Sheet window=sheet("Private Tor reader");
        final TorFetcher fetcher=new TorFetcher();
        final EditText url,question;
        final TextView status,page,part;
        final Button fetch,ask,back,next;
        final LinearLayout replies=new LinearLayout(app);
        TorInference turn;
        String text="";
        int offset;
        static final int SIZE=2200;
        Session(){
            window.setOnDismissListener(d->{if(session==this)clear();});
            window.block("Private · RAM only · No tools or cloud\nLeaving this screen clears the page and answers. Treat all output as untrusted. Each question uses only the displayed passage.");
            window.item("Tor / Privacy",()->{clear();settings();});
            action(window,"Clear Tor session data",()->{clear();app.notice("Private session cleared");});
            url=field(window,"http://…onion/path",4097);
            fetch=action(window,"Read through Orbot",this::read);
            status=window.block("No page loaded. Only one request per session.");
            part=app.label("",13,app.aqua);window.add(part);
            page=window.block("");
            LinearLayout nav=app.line();window.add(nav);
            back=app.button("Previous",()->show(offset-SIZE));app.flex(nav,back);
            next=app.button("Next",()->show(offset+SIZE));app.flex(nav,next);
            replies.setOrientation(LinearLayout.VERTICAL);window.add(replies);
            question=field(window,"Ask about this passage",320);
            ask=action(window,"Summarize or ask locally",this::ask);
            show(0);
        }
        boolean live(){return session==this&&window.isShowing();}
        void wipe(){
            fetcher.cancel();
            if(turn!=null)turn.clear();
            turn=null;text="";offset=0;
            url.setText("");question.setText("");page.setText("");status.setText("");
            for(int i=0;i<replies.getChildCount();i++)((TextView)replies.getChildAt(i)).setText("");
            replies.removeAllViews();
        }
        void read(){
            boolean active=enabled()&&app.mode!=0;
            if(!live()||!active||app.busy)return;
            String value=url.getText().toString().trim(),endpoint=proxy();
            if(!available(endpoint)){status.setText("Check Orbot and its port in Tor / Privacy.");return;}
            Set<String> allowed=domains();int max=limit();
            try{TorFetcher.target(value,allowed);TorFetcher.port(endpoint);}
            catch(IllegalArgumentException e){status.setText("Check the URL and approve the exact v3 domain in Tor / Privacy.");return;}
            fetch.setEnabled(false);url.setEnabled(false);status.setText("Reading through local SOCKS5…");
            app.worker.execute(()->{
                try{
                    String result=fetcher.fetch(active,endpoint,allowed,value,max);
                    app.runOnUiThread(()->{
                        if(!live())return;
                        text=result;url.setText("");url.setVisibility(View.GONE);fetch.setVisibility(View.GONE);
                        status.setText(app.model().exists()?"Local answers only · "+app.displayModel(app.current()):"Reading only. Install a local model to ask questions.");
                        show(0);
                    });
                }catch(Exception e){
                    app.runOnUiThread(()->{if(live())status.setText("Blocked or unreachable. Check the proxy and page format. Close and reopen to retry.");});
                }
            });
        }
        int boundary(int n){
            n=Math.max(0,Math.min(n,text.length()));
            return n>0&&Character.isHighSurrogate(text.charAt(n-1))?n-1:n;
        }
        void show(int start){
            offset=start;
            boolean loaded=!text.isEmpty();
            for(View v:new View[]{part,page,back,next,question,ask})v.setVisibility(loaded?View.VISIBLE:View.GONE);
            if(!loaded)return;
            part.setText("Passage "+(start/SIZE+1)+" of "+((text.length()+SIZE-1)/SIZE)+" · Untrusted text");
            page.setText(text.substring(boundary(start),boundary(start+SIZE)));
            back.setEnabled(start>0&&turn==null);next.setEnabled(start+SIZE<text.length()&&turn==null);
            ask.setEnabled(turn==null&&app.model().exists());question.setEnabled(turn==null);
        }
        void ask(){
            if(!live()||turn!=null||text.isEmpty()||app.busy||!app.model().exists())return;
            if(Transfer.running){status.setText("Pause the model transfer first.");return;}
            String q=question.getText().toString().trim();
            String request=q.isEmpty()?"Summarize this passage.":q;
            String excerpt=page.getText().toString(),name=app.current(),path=app.model().getAbsolutePath();
            int count=app.threadCount();
            TorInference job=new TorInference();turn=job;
            question.setText("");show(offset);
            replies.addView(app.label("Passage "+(offset/SIZE+1)+" · "+request,14,app.aqua));
            TextView answer=app.label("Answering locally…",15,app.fg);replies.addView(answer);
            app.worker.execute(()->{
                String result;
                try{
                    app.lite.release();
                    result=job.answer(path,name,count,excerpt,request);
                }catch(Exception|LinkageError|OutOfMemoryError e){result="Local answer unavailable. Try a shorter page limit or a smaller model.";}
                String display=result;
                app.runOnUiThread(()->{
                    if(!live()||turn!=job)return;
                    answer.setText(display);turn=null;show(offset);
                });
            });
        }
    }
}
