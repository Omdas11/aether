package dev.odstudios.aether;

import android.content.*;
import android.os.*;
import android.widget.*;

final class Console implements ServiceConnection {
    final Main app;
    final Main.Sheet sheet;
    final TextView output;
    final EditText input;
    Messenger service;
    boolean busy;
    final Messenger receiver=new Messenger(new Handler(Looper.getMainLooper(),m->{
        finish(m.getData().getString("output",""));return true;
    }));
    void finish(String result){busy=false;output.setText(result);}
    Console(Main a){
        app=a;sheet=a.new Sheet("Terminal");
        sheet.block("Isolated Android shell • 15 seconds • 16 KB output. Each command starts fresh. No package manager or interactive programs. AI drafts go to chat for review.");
        output=sheet.block("Starting…");output.setTypeface(android.graphics.Typeface.MONOSPACE);
        output.setTextIsSelectable(true);
        input=sheet.field("Command or question",false);
        LinearLayout row=a.line();sheet.add(row);
        a.flex(row,a.button("Run",this::run));
        a.flex(row,a.button("Stop",()->send(2,"")));
        a.flex(row,a.button("Clear",()->{input.setText("");output.setText("");}));
        sheet.item("Ask AI in chat",()->{
            a.switchTab(0);
            a.input.setText("Explain this Android shell task and suggest a safe command for review:\n"+input.getText());
        });
        sheet.item("Open Termux",()->{
            Intent launch=a.getPackageManager().getLaunchIntentForPackage("com.termux");
            if(launch!=null)a.startActivity(launch);
            else a.openBrowser("https://termux.dev/");
        });
        boolean bound=a.bindService(new Intent(a,ShellService.class),this,Context.BIND_AUTO_CREATE);
        if(!bound)finish("Shell unavailable");
        sheet.setOnDismissListener(d->{if(bound){if(busy)send(2,"");a.unbindService(this);}});
        sheet.show();
    }
    void run(){
        String cmd=input.getText().toString().trim();
        if(busy||cmd.isEmpty()||service==null)return;
        if(cmd.length()>2048){input.setError("Limit 2048 characters");return;}
        app.builder().setTitle("Run this shell command?").setMessage(cmd)
            .setNegativeButton("Cancel",null).setPositiveButton("Run",(d,i)->{
                busy=true;output.setText("Running…");send(1,cmd);
            }).show();
    }
    void send(int what,String cmd){
        if(service==null)return;
        Message m=Message.obtain();m.what=what;m.replyTo=receiver;
        m.getData().putString("command",cmd);
        try{service.send(m);}catch(RemoteException e){finish("Shell disconnected");}
    }
    public void onServiceConnected(ComponentName n,IBinder binder){
        service=new Messenger(binder);finish("Ready • Try uname -a or date");
    }
    public void onServiceDisconnected(ComponentName n){service=null;finish("Shell disconnected");}
}
