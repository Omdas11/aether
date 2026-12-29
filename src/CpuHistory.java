package dev.odstudios.aether;

import java.util.ArrayDeque;

final class CpuHistory {
    static final int WINDOW=300000;
    static final class Sample {
        final long time;
        final int percent;
        Sample(long t,int p){time=t;percent=p;}
    }
    final ArrayDeque<Sample> points=new ArrayDeque<>();
    int peak;
    void add(long now,int value){
        while(!points.isEmpty()&&now-points.getFirst().time>WINDOW)points.removeFirst();
        if(value<0)return;
        points.addLast(new Sample(now,value));
        peak=Math.max(peak,value);
    }
    int recentPeak(){
        int max=0;
        for(Sample sample:points)max=Math.max(max,sample.percent);
        return max;
    }
}
