package dev.odstudios.aether;
import android.app.*;
import android.content.*;
import android.os.*;
import java.io.*;

public class Transfer extends Service {
    static volatile Web active;
    static volatile boolean running;
    static volatile int current=-1;
    static volatile String status="";
    static final String CHANNEL="models";
    static File part(Context c,int i){return new File(c.getFilesDir(),"model-"+Catalog.ALL[i][2]+".part");}
    static File installed(Context c,boolean lite){
        return new File(c.getFilesDir(),lite?"local.litertlm":"local.gguf");
    }
    static void install(Context c,File tmp,String name)throws IOException{
        boolean lite=Catalog.lite(name);
        File target=installed(c,lite);
        if(!tmp.renameTo(target))throw new IOException("Cannot install model");
        c.getSharedPreferences("local",0).edit().putString("model",name)
            .putLong("installed",System.currentTimeMillis()).commit();
        File other=installed(c,!lite);
        if(other.exists()&&!other.delete())throw new IOException("Installed, but could not remove the previous file");
    }
    static void pause(){
        Web client=active;
        if(client!=null){client.cancel();status="Paused";}
    }
    static void begin(Main a,int index){
        if(running||!a.ready())return;
        current=index;active=new Web(a.mode,a.routes.port());running=true;status="Connecting…";
        try{a.startForegroundService(new Intent(a,Transfer.class));}
        catch(RuntimeException e){active=null;running=false;status="Cannot start transfer. Open Aether and retry.";}
    }
    public IBinder onBind(Intent intent){return null;}
    Notification notification(String title,int pct,boolean work){
        PendingIntent open=PendingIntent.getActivity(this,14,new Intent(this,Main.class).setAction("downloads")
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder b=new Notification.Builder(this,CHANNEL).setSmallIcon(R.drawable.ic_download)
            .setContentTitle(title).setContentText(Catalog.ALL[current][0]).setOngoing(work).setAutoCancel(!work)
            .setContentIntent(open).setOnlyAlertOnce(true);
        if(work)b.setProgress(100,pct,pct<0).addAction(new Notification.Action.Builder((android.graphics.drawable.Icon)null,"Pause",
            PendingIntent.getService(this,15,new Intent(this,Transfer.class).setAction("pause"),PendingIntent.FLAG_IMMUTABLE)).build());
        return b.build();
    }
    public int onStartCommand(Intent intent,int flags,int start){
        if(intent!=null&&"pause".equals(intent.getAction())){pause();if(!running)stopSelf();return START_NOT_STICKY;}
        Web job=active;
        if(job==null){stopSelf();return START_NOT_STICKY;}
        int i=current;String[] entry=Catalog.ALL[i];
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Model downloads",NotificationManager.IMPORTANCE_LOW));
        startForeground(41,notification("Starting download",-1,true));
        Main.logs.record(Diagnostics.Event.DOWNLOAD);
        new Thread(()->{
            File file=part(this,i);
            String end;
            try{
                job.model(entry,file,n->{
                    status=n==100?"Verifying SHA-256…":"Downloading • "+n+"%";
                    nm.notify(41,notification(status,n,true));
                });
                if(job.stopped)throw new IOException("Paused");
                install(this,file,entry[0]);
                Main.logs.record(Diagnostics.Event.INSTALLED);end="Model installed";
            }catch(Exception e){Main.logs.record(job.stopped?Diagnostics.Event.INTERRUPTED:Diagnostics.Event.DOWNLOAD_ERROR);end=job.stopped?"Paused":e instanceof IOException&&e.getMessage()!=null?e.getMessage():"Transfer interrupted";}
            String msg=end;
            getMainExecutor().execute(()->{
                status=msg;stopForeground(STOP_FOREGROUND_REMOVE);
                nm.notify(42,notification(msg,0,false));active=null;running=false;stopSelf();
            });
        },"model-download").start();
        return START_NOT_STICKY;
    }
    public void onTimeout(int startId,int type){pause();stopSelf();}
    public void onDestroy(){pause();super.onDestroy();}
}
