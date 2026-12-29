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
    private boolean external(){return app.prefs.getBoolean("tor.reader.orbot",false);}
    private String endpoint(String custom){
        boolean useOrbot=external();
        return TorFetcher.route(useOrbot,app.mode,app.routes.port(),useOrbot&&orbot()!=null,custom);
    }
    void lostCircuit(){if(!external())clear();}
    private void start(){
        if(!app.busy&&enabled()&&!external())app.selectMode(2);
    }
    private void daemon(Main.Sheet s){
        TextView state=s.block("");
        Runnable update=new Runnable(){
            public void run(){
                if(!s.isShowing())return;
                state.setText(app.mode!=2?"Built-in Tor is off. Starting it switches Aether’s network to Tor and pauses transfers.":
                    app.routes.torState()+(app.routes.port()>0?" · Local port "+app.routes.port():""));
                state.postDelayed(this,1000);
            }
        };
        state.post(update);
        action(s,"Start or retry built-in Tor",()->{
            if(!enabled()||app.busy){app.notice("Enable the proxy and finish active tasks first.");return;}
            start();
        });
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
        s.caption("READER ROUTE");
        boolean custom=external();
        for(int i=0;i<2;i++){
            boolean choice=i==1;
            s.link(R.drawable.ic_hub,choice?"Orbot":"Built-in Tor",choice?"External app · Custom SOCKS port":"Default · Automatic local port",
                app.lavender,custom==choice,()->{
                    app.prefs.edit().putBoolean("tor.reader.orbot",choice).apply();settings();
                });
        }
        Switch toggle=new Switch(app);
        toggle.setText("Enable Tor proxy");toggle.setTextColor(app.fg);toggle.setChecked(enabled());
        toggle.setMinimumHeight(app.dp(48));s.add(toggle);
        EditText address;
        if(custom){
            s.caption("ORBOT · LOCAL TOR DAEMON");
            TextView orbotState=s.block("Start Tor in Orbot and confirm its SOCKS port. Aether sends no page address when opening Orbot. A SOCKS greeting alone cannot verify who owns the port.");
            action(s,"Open Orbot",()->{
                Intent launch=orbot();
                if(launch!=null)try{app.startActivity(launch);return;}
                catch(ActivityNotFoundException|SecurityException ignored){}
                orbotState.setText("Install the official Orbot app (org.torproject.android) and return here.");
            });
            s.caption("ORBOT SOCKS5 PROXY URL");
            address=field(s,TorFetcher.DEFAULT,64);address.setText(proxy());
        }else{
            address=null;
            s.block("Opening the enabled reader starts Aether’s Tor network. This changes the app route and pauses active transfers. Use Offline to stop Tor.");
            daemon(s);
        }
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
            String value;
            try{value=endpoint(custom?address.getText().toString().trim():"");}
            catch(IllegalArgumentException e){feedback.setText(e.getMessage());return;}
            cancel.run();
            TorFetcher test=new TorFetcher(3000);testing[0]=test;feedback.setText("Checking loopback…");
            app.worker.execute(()->{
                boolean ok;
                try{test.test(value);ok=true;}catch(Exception e){ok=false;}
                String result=ok?"SOCKS5 responded on "+value+".":"No SOCKS5 response. Check the selected Tor route.";
                app.runOnUiThread(()->{if(testing[0]==test&&s.isShowing())feedback.setText(result);});
            });
        });
        s.caption("MAX CONTENT LENGTH · 1–32,000 CHARACTERS");
        EditText length=field(s,"8000",5);length.setInputType(InputType.TYPE_CLASS_NUMBER);length.setText(""+limit());
        action(s,custom?"Save proxy and length":"Save length",()->{
            String value=custom?address.getText().toString().trim():proxy();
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
        s.item("Open private Tor browser",this::open);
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
        if(!enabled()){
            Main.Sheet s=sheet("Private Tor browser");
            s.block("Enable the proxy and approve a v3 domain in Tor / Privacy before reading.");
            s.item("Tor / Privacy",this::settings);s.show();return;
        }
        if(!external()){
            if(app.mode!=2)start();
            if(app.routes.port()<=0){
                Main.Sheet waiting=sheet("Connecting to Tor");
                daemon(waiting);
                waiting.item("Tor / Privacy",this::settings);
                TextView hint=waiting.block("Waiting for a circuit. No page will be requested automatically.");
                waiting.show();
                hint.post(new Runnable(){
                    public void run(){
                        if(!waiting.isShowing()||!enabled()||external()||app.mode!=2)return;
                        if(app.routes.port()>0){waiting.dismiss();open();}
                        else hint.postDelayed(this,500);
                    }
                });
                return;
            }
        }else if(app.mode==0){
            Main.Sheet s=sheet("Aether is offline");
            s.block("Enable networking first. The reader uses Orbot’s local SOCKS5 port even in HTTPS mode.");
            s.item("Open Connections",app::choose);s.show();return;
        }
        try{endpoint(proxy());}catch(IllegalArgumentException e){
            Main.Sheet s=sheet("Route unavailable");
            s.block(e.getMessage());s.item("Tor / Privacy",this::settings);s.show();return;
        }
        session=new Session();session.window.show();
    }

    private final class Session {
        final Main.Sheet window=sheet("Private Tor browser");
        TorFetcher fetcher;
        final ArrayList<String> history=new ArrayList<>();
        int index=-1;
        final LinearLayout links=app.line();
        final LinearLayout viewport=app.line();
        ChromiumView web;
        boolean reading;
        final Button layout;
        void closePage(){
            if(web!=null){web.dispose();web=null;}
            reading=false;
        }
        final Button older,newer,reload;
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
            window.caption(external()?"ORBOT · PRIVATE":"BUILT-IN TOR · PRIVATE");
            LinearLayout bar=app.line();window.add(bar);
            older=app.button("‹ Back",()->visit(index-1));app.flex(bar,older);
            newer=app.button("Forward ›",()->visit(index+1));app.flex(bar,newer);
            reload=app.button("Reload",()->visit(index));app.flex(bar,reload);
            url=field(window,"https://example.org or approved .onion",4097);
            url.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_GO|android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
            url.setOnEditorActionListener((v,id,event)->{if(id==android.view.inputmethod.EditorInfo.IME_ACTION_GO){read();return true;}return false;});
            LinearLayout controls=app.line();window.add(controls);
            fetch=app.button("Go",this::read);app.ripple(fetch,app.tint,20);app.flex(controls,fetch);
            app.flex(controls,app.button("Privacy",()->{clear();settings();}));
            app.flex(controls,app.button("Clear",()->{clear();app.notice("Private session cleared");}));
            status=window.block("Chromium · Private browsing through Tor. Scripts and remote resources blocked.");
            layout=action(window,"Reader & local AI",()->{reading=!reading;show(offset);});
            window.add(viewport);
            part=app.label("",13,app.aqua);window.add(part);
            page=window.block("");
            LinearLayout nav=app.line();window.add(nav);
            back=app.button("Previous",()->show(offset-SIZE));app.flex(nav,back);
            next=app.button("Next",()->show(offset+SIZE));app.flex(nav,next);
            replies.setOrientation(LinearLayout.VERTICAL);window.add(replies);
            question=field(window,"Ask about this passage",320);
            ask=action(window,"Summarize or ask locally",this::ask);
            links.setOrientation(LinearLayout.VERTICAL);window.add(links);
            show(0);
        }
        void visit(int pos){
            if(pos>=0&&pos<history.size())navigate(history.get(pos),pos);
        }
        void controls(){
            boolean idle=turn==null&&fetcher==null;
            older.setEnabled(idle&&index>0);newer.setEnabled(idle&&index+1<history.size());
            reload.setEnabled(idle&&index>=0);fetch.setEnabled(idle);url.setEnabled(idle);
        }
        boolean live(){return session==this&&window.isShowing();}
        void wipe(){
            if(fetcher!=null)fetcher.cancel();
            closePage();history.clear();links.removeAllViews();
            if(turn!=null)turn.clear();
            turn=null;text="";offset=0;
            url.setText("");question.setText("");page.setText("");status.setText("");
            for(int i=0;i<replies.getChildCount();i++)((TextView)replies.getChildAt(i)).setText("");
            replies.removeAllViews();
        }
        void read(){
            String value=url.getText().toString().trim();
            if(!value.contains("://"))value="https://"+value;
            navigate(value,-1);
        }
        void navigate(String value,int pos){
            if(turn!=null||fetcher!=null)return;
            boolean active=enabled()&&app.mode!=0;
            if(!live()||!active||app.busy)return;
            String endpoint;
            try{endpoint=endpoint(proxy());}catch(IllegalArgumentException e){status.setText(e.getMessage());return;}
            Set<String> allowed=domains();int max=limit();
            try{TorFetcher.browserTarget(value,allowed);TorFetcher.port(endpoint);}
            catch(IllegalArgumentException e){status.setText("Use public HTTPS or an approved v3 onion address.");return;}
            TorFetcher job=new TorFetcher();fetcher=job;
            Set<String> targets=new LinkedHashSet<>();
            closePage();url.setText(value);text="";page.setText("");question.setText("");
            replies.removeAllViews();links.removeAllViews();show(0);
            status.setText("Loading through Tor…");
            app.worker.execute(()->{
                String result;
                try{result=job.browse(endpoint,allowed,value,max,targets);}
                catch(Exception error){result=null;}
                String loaded=result;
                app.runOnUiThread(()->{
                    if(!live()||fetcher!=job)return;
                    fetcher=null;
                    if(loaded==null){
                        status.setText("Blocked or unreachable. Check Tor, the address and page format.");controls();return;
                    }
                    if(pos<0){
                        history.subList(index+1,history.size()).clear();history.add(value);
                        if(history.size()>40)history.remove(0);
                        index=history.size()-1;
                    }else index=pos;
                    text=loaded;
                    try{
                        web=new ChromiumView(app,job.page,dest->{if(live()&&turn==null)navigate(dest,-1);});
                        viewport.addView(web,-1,Math.max(app.dp(360),app.getResources().getDisplayMetrics().heightPixels-app.dp(330)));
                    }catch(RuntimeException|LinkageError failure){closePage();}
                    ((View)window.list.getParent()).scrollTo(0,0);
                    status.setText("Viewing "+java.net.URI.create(value).getHost()+" · "+(app.model().exists()?"Local AI":"Reading only"));
                    if(!targets.isEmpty())links.addView(app.label("PAGE LINKS · THROUGH TOR",12,app.aqua));
                    for(String target:targets){
                        TextView t=app.label(target,14,app.aqua);
                        t.setMaxLines(4);app.ripple(t,app.panel,14);
                        t.setOnClickListener(v->{if(turn==null){navigate(target,-1);window.list.scrollTo(0,0);((View)window.list.getParent()).scrollTo(0,0);}});
                        links.addView(t);
                    }
                    show(0);
                });
            });
        }
        int boundary(int n){
            n=Math.max(0,Math.min(n,text.length()));
            return n>0&&Character.isHighSurrogate(text.charAt(n-1))?n-1:n;
        }
        void show(int start){
            controls();offset=start;
            boolean loaded=!text.isEmpty();
            boolean visual=loaded&&web!=null&&!reading;
            viewport.setVisibility(visual?View.VISIBLE:View.GONE);
            layout.setVisibility(loaded&&web!=null?View.VISIBLE:View.GONE);
            layout.setText(visual?"Reader & local AI":"Return to Chromium");
            layout.setEnabled(turn==null);
            loaded=loaded&&!visual;
            for(View v:new View[]{part,page,back,next,question,ask,replies,links})v.setVisibility(loaded?View.VISIBLE:View.GONE);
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
