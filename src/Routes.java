package dev.odstudios.aether;

import android.app.AlertDialog;
import android.content.*;
import android.net.*;
import android.os.*;
import java.util.concurrent.*;
import java.util.regex.*;
import org.torproject.jni.TorService;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

final class Routes {
    private static final String PKG="com.tailscale.ipn";
    private final Main app;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private ServiceConnection binding;
    private TorService tor;
    private int socks=-1;
    private String state="Stopped";
    private long started;
    private final BroadcastReceiver errors=new BroadcastReceiver(){
        public void onReceive(Context c,Intent i){
            if(binding!=null&&app.mode==2)poll();
        }
    };
    Routes(Main a){
        app=a;
        LocalBroadcastManager.getInstance(a).registerReceiver(errors,new IntentFilter(TorService.ACTION_ERROR));
    }
    int port(){return socks;}
    String torState(){return state;}
    private void show(String text){
        state=text;
        if(app.mode==2){
            app.network.setText(socks>0?"Tor • On":text.startsWith("Retry")?"Tor • Retry":"Tor …");
            if(!app.busy)app.notice(text);
        }
    }
    private final Runnable tick=this::poll;
    private void poll(){
        ui.removeCallbacks(tick);
        if(binding==null)return;
        if(socks<=0 && SystemClock.elapsedRealtime()-started>120000){
            fail("connection timed out");return;
        }
        TorService service=tor;
        ServiceConnection session=binding;
        if(service==null){ui.postDelayed(tick,1000);return;}
        io.execute(()->{
            int percent=0, listener=-1;
            boolean circuit=false;
            try{
                if(service.getTorControlConnection()!=null){
                    String phase=service.getInfo("status/bootstrap-phase");
                    Matcher m=Pattern.compile("PROGRESS=(\\d+)").matcher(String.valueOf(phase));
                    if(m.find())percent=Integer.parseInt(m.group(1));
                    circuit="1".equals(String.valueOf(service.getInfo("status/circuit-established")).trim());
                    String ports=service.getInfo("net/listeners/socks");
                    Matcher p=Pattern.compile("127[.]0[.]0[.]1:(\\d+)").matcher(String.valueOf(ports));
                    if(p.find())listener=Integer.parseInt(p.group(1));
                }
            }catch(RuntimeException ignored){}
            int result=circuit&&listener>0&&listener<=65535?listener:-1;
            String progress="Connecting to Tor   ·   "+percent+"%";
            ui.post(()->{
                if(session!=binding||service!=tor)return;
                boolean lost=socks>0&&result<0;
                if(lost){started=SystemClock.elapsedRealtime();cancelWeb();}
                socks=result;
                String next=socks>0?"Tor circuit ready":progress;
                if(!next.equals(state))show(next);
                ui.removeCallbacks(tick);ui.postDelayed(tick,socks>0?5000:1500);
            });
        });
    }
    void start(){
        disconnect();
        started=SystemClock.elapsedRealtime();
        show("Starting Tor…");
        ServiceConnection link=new ServiceConnection(){
            public void onServiceConnected(ComponentName n,IBinder b){
                if(binding!=this)return;
                tor=((TorService.LocalBinder)b).getService();poll();
            }
            public void onServiceDisconnected(ComponentName n){if(binding==this)fail("service stopped");}
            public void onBindingDied(ComponentName n){onServiceDisconnected(n);}
            public void onNullBinding(ComponentName n){onServiceDisconnected(n);}
        };
        try{
            if(app.bindService(new Intent(app,TorService.class),link,Context.BIND_AUTO_CREATE)){
                binding=link;ui.postDelayed(tick,1200);return;
            }
        }catch(RuntimeException ignored){}
        fail("service unavailable");
    }
    private void cancelWeb(){Transfer.pause();if(app.web!=null)app.web.cancel();}
    private void fail(String why){cancelWeb();disconnect();show("Retry Tor in Connections • "+why);}
    void disconnect(){
        ui.removeCallbacks(tick);
        ServiceConnection old=binding;
        binding=null;tor=null;socks=-1;state="Stopped";
        if(old!=null)app.unbindService(old);
    }
    void close(){
        disconnect();ui.removeCallbacksAndMessages(null);io.shutdownNow();
        LocalBroadcastManager.getInstance(app).unregisterReceiver(errors);
    }
    boolean installed(){return app.getPackageManager().getLaunchIntentForPackage(PKG)!=null;}
    int vpn(){
        ConnectivityManager cm=app.getSystemService(ConnectivityManager.class);
        Network n=cm.getActiveNetwork();
        NetworkCapabilities cap=cm.getNetworkCapabilities(n);
        if(cap==null||!cap.hasTransport(NetworkCapabilities.TRANSPORT_VPN))return 0;
        try{
            int uid=app.getPackageManager().getApplicationInfo(PKG,0).uid;
            if(cap.getOwnerUid()==uid)return 2;
        }catch(Exception ignored){}
        return 1;
    }
    String vpnState(){
        int i=vpn();return i==2?"Tailscale active":i==1?"VPN active • provider unconfirmed":"No VPN detected for Aether";
    }
    private void open(){
        Intent launch=app.getPackageManager().getLaunchIntentForPackage(PKG);
        if(launch==null)launch=new Intent(Intent.ACTION_VIEW,Uri.parse("https://play.google.com/store/apps/details?id="+PKG));
        try{app.startActivity(launch);}catch(ActivityNotFoundException e){app.notice("Install Tailscale from Google Play.");}
    }
    void tailscale(String action){
        if(action.isEmpty()||!installed()){open();return;}
        boolean connect=action.equals("CONNECT");
        Intent i=new Intent(PKG+"."+action+"_VPN").setClassName(PKG,PKG+".AutomationActivity");
        try{
            if(i.resolveActivityInfo(app.getPackageManager(),0)!=null)app.startActivity(i);
            else{
                i.setClassName(PKG,PKG+".IPNReceiver");
                if(app.getPackageManager().queryBroadcastReceivers(i,0).isEmpty()){open();return;}
                app.sendBroadcast(i);
            }
            app.notice("Checking Android VPN status…");
            ui.postDelayed(()->{
                if(app.isDestroyed()||app.isFinishing())return;
                int v=vpn();
                if(!app.busy)app.notice(vpnState());
                if(app.hasWindowFocus()&&(connect?v!=2:v!=0)){
                    new AlertDialog.Builder(app).setTitle(vpnState())
                    .setMessage("Open Tailscale to verify the connection, sign in or approve VPN access. Aether’s web mode is unchanged.")
                    .setPositiveButton("Open Tailscale",(d,k)->open()).setNegativeButton("Close",null).show();
                }
            },5000);
        }catch(RuntimeException e){open();}
    }
}
