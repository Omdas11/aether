package dev.odstudios.aether;
import java.io.*;
import java.util.*;

final class DeviceCpu {
    static int fastCores(){
        try{
            File[] cores=new File("/sys/devices/system/cpu").listFiles(f->f.getName().matches("cpu[0-9]+"));
            if(cores==null||cores.length==0)return 4;
            int max=0,n=0;
            for(File f:cores)try(BufferedReader in=new BufferedReader(new FileReader(new File(f,"cpufreq/cpuinfo_max_freq")))){
                int hz=Integer.parseInt(in.readLine().trim());
                if(hz>max){max=hz;n=0;}
                if(hz==max)n++;
            }
            return n>0&&n<cores.length?n:4;
        }catch(Exception e){return 4;}
    }
}
