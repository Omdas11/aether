package dev.odstudios.aether;

import android.content.Intent;
import android.webkit.*;
import android.widget.*;
import android.util.Base64;
import java.io.*;
import java.net.*;
import java.security.SecureRandom;
import java.util.concurrent.*;
import java.nio.charset.StandardCharsets;

/** Only the packaged terminal renderer sees this bridge. No browser or AI input. */
final class TermSession {
    static final String PERMISSION="com.termux.permission.RUN_COMMAND";

    final Main app;
    final Main.Sheet sheet;
    final WebView view;
    final ExecutorService writes=Executors.newSingleThreadExecutor();
    volatile ServerSocket listener;
    volatile Socket socket;
    volatile boolean closed;
    final TextView status;
    static void setup(Main a){
        Main.Sheet s=a.new Sheet("Termux terminal");
        s.block("Interactive Termux shell inside Aether. Commands have Termux permissions and use its network independently of Aether. Only connect to a trusted Termux installation.");
        s.caption("ONE-TIME SETUP IN TERMUX");
        String setup="pkg install python\nmkdir -p ~/.termux\necho 'allow-external-apps=true' >> ~/.termux/termux.properties\ntermux-reload-settings";
        s.block(setup).setTextIsSelectable(true);
        s.block("This setting lets apps with Termux’s Run commands permission execute programs. Grant it only to trusted apps. Close the session to disconnect.");
        s.item("Copy setup",()->a.copyText(setup,"Setup copied"));
        s.item("Open or install Termux",()->{
            Intent i=a.getPackageManager().getLaunchIntentForPackage("com.termux");
            if(i==null)a.openBrowser("https://termux.dev/");else a.startActivity(i);
        });
        s.item("Connect Termux",()->{
            if(a.getPackageManager().getLaunchIntentForPackage("com.termux")==null){a.notice("Install and open Termux first");return;}
            if(a.checkSelfPermission(PERMISSION)!=0)a.requestPermissions(new String[]{PERMISSION},92);
            else new TermSession(a);
        });
        s.item("Basic isolated shell • Ask AI",()->new Console(a));
        s.show();
    }
    TermSession(Main a){
        app=a;sheet=a.new Sheet("Termux");
        sheet.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        status=sheet.block("Starting Termux…");
        view=new WebView(a);
        WebSettings cfg=view.getSettings();
        cfg.setJavaScriptEnabled(true);cfg.setAllowContentAccess(false);cfg.setAllowFileAccess(false);
        cfg.setBlockNetworkLoads(true);
        view.setWebViewClient(new WebViewClient(){
            public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest req){return true;}
            public WebResourceResponse shouldInterceptRequest(WebView w,WebResourceRequest req){
                return new WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream(new byte[0]));
            }
        });
        view.addJavascriptInterface(this,"Session");
        LinearLayout keys=a.line();sheet.add(keys);
        String[] labels={"Ctrl","Esc","Tab","←","↑","↓","→"};
        String[] sequences={"ctrl=true","send('\\x1b')","send('\\t')","send('\\x1b[D')","send('\\x1b[A')","send('\\x1b[B')","send('\\x1b[C')"};
        for(int i=0;i<labels.length;i++){
            String code=sequences[i];
            Button key=a.button(labels[i],()->view.evaluateJavascript(code+";term.focus()",null));
            key.setPadding(0,0,0,0);a.flex(keys,key);
        }
        sheet.list.addView(view,-1,a.dp(360));

        view.setOnTouchListener((v,e)->{v.getParent().requestDisallowInterceptTouchEvent(true);return false;});
        sheet.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        sheet.setOnDismissListener(d->close());sheet.show();
        ((android.view.View)sheet.list.getParent()).addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            int height=Math.max(a.dp(110),b-t-view.getTop()-a.dp(12));
            if(view.getLayoutParams().height!=height){view.getLayoutParams().height=height;view.requestLayout();}
        });
        new Thread(this::connect,"termux-pty").start();
    }
    static String hex(byte[] b){
        StringBuilder s=new StringBuilder();
        for(byte v:b)s.append(String.format(java.util.Locale.ROOT,"%02x",v&255));
        return s.toString();
    }
    String asset(String name)throws IOException{
        try(InputStream in=app.getAssets().open("terminal/"+name)){
            ByteArrayOutputStream content=new ByteArrayOutputStream();
            byte[] block=new byte[8192];
            for(int n;(n=in.read(block))!=-1;)content.write(block,0,n);
            return content.toString("UTF-8");
        }
    }
    String renderer()throws IOException{
        String html=asset("index.html").replace("<link rel=\"stylesheet\" href=\"xterm.css\">","<style>"+asset("xterm.css")+"</style>");
        for(String file:new String[]{"xterm.js","addon-fit.js"})
            html=html.replace("<script src=\""+file+"\"></script>","<script>"+asset(file)+"\n</script>");
        return html;
    }
    void connect(){
        boolean started=false;
        try(ServerSocket server=new ServerSocket(0,1,InetAddress.getByName("127.0.0.1"))){
            listener=server;
            if(closed)return;
            byte[] proof=new byte[32],reply=new byte[32];
            SecureRandom random=new SecureRandom();random.nextBytes(proof);random.nextBytes(reply);
            String html=renderer();
            String source=asset("pty.py");
            byte[] buffer=new byte[8192];
            String prefix="com.termux.RUN_COMMAND";
            Intent command=new Intent(prefix).setClassName("com.termux","com.termux.app.RunCommandService")
                .putExtra(prefix+"_PATH","/data/data/com.termux/files/usr/bin/python")
                .putExtra(prefix+"_WORKDIR","/data/data/com.termux/files/home")
                .putExtra(prefix+"_BACKGROUND",true)
                .putExtra(prefix+"_ARGUMENTS",new String[]{"-I","-c",source})
                .putExtra(prefix+"_STDIN",server.getLocalPort()+" "+hex(proof)+" "+hex(reply)+"\n");
            if(closed||app.startService(command)==null)return;
            server.setSoTimeout(20000);
            try(Socket peer=server.accept()){
                socket=peer;
                server.close();
                peer.setSoTimeout(5000);
                DataInputStream in=new DataInputStream(peer.getInputStream());
                byte[] received=new byte[32];in.readFully(received);
                if(closed||!java.security.MessageDigest.isEqual(received,proof))return;
                peer.getOutputStream().write(reply);
                peer.setSoTimeout(0);peer.setTcpNoDelay(true);
                started=true;
                CountDownLatch loaded=new CountDownLatch(1);
                ready=loaded;
                app.runOnUiThread(()->{if(!closed){status.setText("Connected • Back closes the shell");view.loadDataWithBaseURL(null,html,"text/html","UTF-8",null);}});
                if(!loaded.await(15,TimeUnit.SECONDS))return;
                for(int n;!closed&&(n=in.read(buffer))!=-1;){
                    String data=Base64.encodeToString(buffer,0,n,Base64.NO_WRAP);
                    CountDownLatch sent=new CountDownLatch(1);
                    app.runOnUiThread(()->{if(!closed)view.evaluateJavascript("receive('"+data+"')",v->sent.countDown());});
                    if(!sent.await(30,TimeUnit.SECONDS))break;
                }
            }
        }catch(Exception ignored){
        }finally{
            String message=started?"Session ended":"Connection failed. Check Python, Termux permissions and allow-external-apps.";
            app.runOnUiThread(()->{if(!closed)status.setText(message);});
        }
    }
    volatile CountDownLatch ready;
    void write(byte[] data,int rows,int cols){
        if(closed||socket==null)return;
        try{writes.execute(()->{
            try{
                DataOutputStream out=new DataOutputStream(socket.getOutputStream());
                if(data==null){out.writeInt(0);out.writeShort(rows);out.writeShort(cols);}
                else{out.writeInt(data.length);out.write(data);}
            }catch(IOException ignored){}
        });}catch(RejectedExecutionException ignored){}
    }
    @JavascriptInterface public void input(String text){
        if(text!=null&&!text.isEmpty()&&text.length()<=250000)write(text.getBytes(StandardCharsets.UTF_8),0,0);
    }
    @JavascriptInterface public void resize(int rows,int cols){
        if(rows>0&&cols>0&&rows<=1000&&cols<=1000){write(null,rows,cols);ready.countDown();}
    }
    void close(){
        closed=true;
        try{if(listener!=null)listener.close();}catch(IOException ignored){}
        try{if(socket!=null)socket.close();}catch(IOException ignored){}
        writes.shutdownNow();view.removeJavascriptInterface("Session");sheet.list.removeView(view);view.destroy();
    }
}
