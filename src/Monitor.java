package dev.odstudios.aether;

import android.app.*;
import android.content.*;
import android.os.*;
import java.io.*;
import java.util.Locale;

final class Monitor {
    private long wall=SystemClock.elapsedRealtime(), cpu=android.os.Process.getElapsedCpuTime();
    int percent;
    void reset(){wall=SystemClock.elapsedRealtime();cpu=android.os.Process.getElapsedCpuTime();}
    private String gpu(){
        try(BufferedReader f=new BufferedReader(new FileReader("/sys/class/kgsl/kgsl-3d0/gpubusy"))){
            String[] parts=f.readLine().trim().split("\\s+");
            long active=Long.parseLong(parts[0]),total=Long.parseLong(parts[1]);
            if(active>=0&&total>0&&active<=total)return Math.round(100d*active/total)+"%";
        }catch(Exception ignored){}
        return "Unavailable";
    }
    String[] read(Context c){
        long now=SystemClock.elapsedRealtime(),used=android.os.Process.getElapsedCpuTime();
        int cores=Runtime.getRuntime().availableProcessors();
        percent=now-wall<200?-1:(int)Math.min(100,Math.round(100d*(used-cpu)/((now-wall)*cores)));
        wall=now;cpu=used;
        var info=new ActivityManager.MemoryInfo();
        c.getSystemService(ActivityManager.class).getMemoryInfo(info);
        var battery=c.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int level=c.getSystemService(BatteryManager.class).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        String power=level>=0&&level<=100?level+"%":"—",heat="—";
        if(battery!=null&&battery.hasExtra(BatteryManager.EXTRA_TEMPERATURE))
            heat=battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,0)/10f+"°C";
        return new String[]{power,heat,percent<0?"—":percent+"%",gpu().replace("Unavailable","—"),
            String.format(Locale.US,"%.1f GB",info.availMem/1e9)};
    }
}
