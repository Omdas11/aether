package dev.odstudios.aether;
import android.content.*;
import android.os.IBinder;
import org.torproject.jni.TorService;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

final class Routes implements ServiceConnection {
    final Main app;
    private boolean bound,online;
    private TorService tor;
    private final BroadcastReceiver receiver=new BroadcastReceiver(){
        public void onReceive(Context c,Intent i){
            if(!bound)return;
            String state=i.getStringExtra(TorService.EXTRA_STATUS);
            online=TorService.STATUS_ON.equals(state);
            update();
            if(app.mode==2&&!app.busy)app.notice(port()>0?"Tor circuit established":"Tor is starting or offline. Web requests blocked.");
        }
    };
    Routes(Main a){
        app=a;
        LocalBroadcastManager.getInstance(a).registerReceiver(receiver,new IntentFilter(TorService.ACTION_STATUS));
    }
    int port(){return online&&tor!=null?tor.getSocksPort():-1;}
    void update(){
        if(app.mode==2)app.network.setText(port()>0?"Tor • On":"Tor • Wait");
    }
    void start(){
        if(bound)return;
        try{bound=app.bindService(new Intent(app,TorService.class),this,Context.BIND_AUTO_CREATE);}
        catch(RuntimeException ignored){}
        if(!bound)app.notice("Tor unavailable. Requests blocked.");
        update();
    }
    public void onServiceConnected(ComponentName name,IBinder b){
        tor=((TorService.LocalBinder)b).getService();update();
    }
    public void onServiceDisconnected(ComponentName name){online=false;tor=null;update();}
    void disconnect(){
        if(bound)app.unbindService(this);
        bound=online=false;tor=null;
    }
    void close(){disconnect();LocalBroadcastManager.getInstance(app).unregisterReceiver(receiver);}
    void tailscale(String action){
        String pkg="com.tailscale.ipn";
        Intent launch=app.getPackageManager().getLaunchIntentForPackage(pkg);
        if(launch==null){
            app.notice("Install and sign in to the Tailscale Android app first.");return;
        }
        try{
            if(action.isEmpty()){app.startActivity(launch);return;}
            Intent i=new Intent(pkg+"."+action+"_VPN").setPackage(pkg);
            if(i.resolveActivity(app.getPackageManager())!=null)app.startActivity(i);
            else app.sendBroadcast(i.setClassName(pkg,pkg+".IPNReceiver"));
            app.notice("Request sent. Check Tailscale for connection and exit node.");
        }catch(RuntimeException e){app.notice("Open Tailscale to manage access.");}
    }
}
