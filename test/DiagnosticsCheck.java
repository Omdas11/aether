package dev.odstudios.aether;

import dev.odstudios.aether.Diagnostics.Event;

public class DiagnosticsCheck {
    static void check(boolean value){if(!value)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        String[] disk={""};
        Diagnostics d=new Diagnostics("",v->disk[0]=v,true,4);
        d.record(Event.START);
        d.localStart("private-name.gguf",3);
        d.cloudStart(3);
        d.record(Event.CLOUD_ERROR,429);
        check(!disk[0].contains("private-name")&&d.view("Model").contains("Imported GGUF"));
        check(d.view("Cloud").contains("Gemini")&&!d.view("App").contains("429"));
        check(d.view("ERROR").contains("429")&&!d.view("ERROR").contains("threads"));
        d.record(Event.DONE,1400L,8,1,50);
        check(d.count()==4&&d.view("App").isEmpty()&&disk[0].startsWith(d.view("All").split("\n")[0]));
        Diagnostics restored=new Diagnostics(disk[0],v->disk[0]=v,true,4);
        check(restored.view("All").equals(d.view("All")));
        restored.configure(false,2);
        String saved=disk[0];
        restored.record(Event.START);
        check(saved.equals(disk[0])&&restored.count()==2);
        restored.clear();
        check(disk[0].isEmpty()&&restored.count()==0);
        restored.configure(true,50);
        Runnable generate=()->{for(int i=0;i<50;i++)restored.record(Event.PROGRESS,i);};
        Thread worker=new Thread(generate);
        worker.start();generate.run();worker.join();
        check(restored.count()==50&&disk[0].split("\n").length==50);
        System.out.println("Diagnostic persistence, filtering, retention, privacy and concurrency passed");
    }
}
