package dev.odstudios.aether;

import android.app.Service;
import android.content.Intent;
import android.os.*;
import java.io.*;

/** Separate isolated UID, without Aether's files or permissions. One command per request. */
public final class ShellService extends Service {
    final Handler ui=new Handler(Looper.getMainLooper());
    volatile java.lang.Process running;
    volatile boolean cancelled;
    Thread worker;
    void stopCommand(){
        cancelled=true;
        java.lang.Process p=running;
        if(p!=null)p.destroyForcibly();
    }
    public IBinder onBind(Intent intent){
        return new Messenger(new Handler(Looper.getMainLooper(),m->{
            if(m.what==2){stopCommand();return true;}
            if(worker!=null&&worker.isAlive())return true;
            Messenger reply=m.replyTo;
            String command=m.getData().getString("command","");
            cancelled=false;
            worker=new Thread(()->{
                String result;
                try{
                    ProcessBuilder builder=new ProcessBuilder("/system/bin/sh","-c",command);
                    builder.environment().clear();
                    builder.environment().put("PATH","/system/bin");
                    builder.directory(new File("/"));
                    java.lang.Process p=builder.redirectErrorStream(true).start();
                    running=p;
                    if(cancelled)p.destroyForcibly();
                    p.getOutputStream().close();
                    ui.postDelayed(()->{if(running==p)stopCommand();},15000);
                    ByteArrayOutputStream out=new ByteArrayOutputStream();
                    try(InputStream in=p.getInputStream()){
                        byte[] bytes=new byte[1024];
                        for(int n;(n=in.read(bytes))!=-1;){
                            out.write(bytes,0,n);
                            if(out.size()>=16384){p.destroyForcibly();break;}
                        }
                    }
                    result=out.toString("UTF-8")+(out.size()>=16384?"\nOutput capped":"\nExit "+p.waitFor());
                }catch(Exception e){result="Shell unavailable in this device’s isolated process. Try Termux.";}
                finally{if(running!=null)running.destroyForcibly();running=null;}
                Message response=Message.obtain();
                response.getData().putString("output",cancelled?"Stopped or timed out":result);
                try{reply.send(response);}catch(RemoteException ignored){}
            });
            worker.start();
            return true;
        })).getBinder();
    }
    public void onDestroy(){stopCommand();super.onDestroy();}
}
