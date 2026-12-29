package dev.odstudios.aether;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Locale;
import java.util.function.Consumer;

/** Only fixed event templates and numeric measurements may reach the log. */
final class Diagnostics {
    enum Event {
        START("App","Started offline"),
        RESUME("App","Foreground"), PAUSE("App","Background"),
        OFFLINE("App","Offline mode"), HTTPS("App","HTTPS mode"), TOR("App","Tor requested"),
        FAILURE("App","Task failed after %d ms",true), STOP("App","Task stopped after %d ms"),
        IMPORT("Model","GGUF imported"), REMOVE("Model","Model removed"),
        DOWNLOAD("Model","Download started"), INSTALLED("Model","Download verified and installed"),
        INTERRUPTED("Model","Download paused"), DOWNLOAD_ERROR("Model","Download failed",true),
        LOCAL("Model","Local generation started · %d threads"),
        LOAD_ERROR("Model","Cannot load model · %d ms",true),
        MEMORY_ERROR("Model","Insufficient memory · %d ms",true),
        LIMIT_ERROR("Model","Context full · %d ms",true),
        EMPTY("Model","No output · %d ms",true),
        FIRST("Model","First visible token · %d ms"),
        PROGRESS("Model","Generating · %d output tokens"),
        DONE("Model","Finished in %d ms · %d in · %d thinking · %d out"),
        CANCEL("Model","Generation stopped · %d ms · %d out"),
        ERROR("Model","Generation failed · %d ms",true),
        CATALOG("Cloud","Model list · HTTP %d"),
        SEND("Cloud","Generation requested"),
        RESPONSE("Cloud","Response · HTTP %d · %d ms · %d in · %d out"),
        CLOUD_ERROR("Cloud","Request failed · HTTP %d",true),
        CONNECTION_ERROR("Cloud","Request failed before a response",true);
        final String source,pattern;
        final boolean error;
        Event(String s,String p){this(s,p,false);}
        Event(String s,String p,boolean error){source=s;pattern=p;this.error=error;}
    }
    private static final DateTimeFormatter TIME=DateTimeFormatter.ofPattern("MM-dd HH:mm:ss",Locale.US);
    private final ArrayDeque<String> lines=new ArrayDeque<>();
    private final Consumer<String> persist;
    private int capacity;
    private boolean enabled;
    private long revision;
    Diagnostics(String saved,Consumer<String> persist,boolean enabled,int capacity){
        this.persist=persist;
        this.enabled=enabled;
        this.capacity=capacity;
        for(String row:saved.split("\n"))if(!row.isEmpty()&&lines.size()<capacity)lines.addLast(row);
    }
    synchronized void configure(boolean on,int limit){
        enabled=on;capacity=limit;
        while(lines.size()>limit)lines.removeLast();
        save();
    }
    synchronized void localStart(String name,int threads){
        String tag="Imported GGUF";
        for(String[] model:Catalog.ALL)if(model[0].equals(name))tag=model[0];
        append(Event.LOCAL,tag+" · ",threads);
    }
    synchronized void cloudStart(int kind){
        append(Event.SEND,Cloud.names[kind]+" · ");
    }
    synchronized void record(Event event,Number... values){
        append(event,"",values);
    }
    private void append(Event event,String prefix,Number... values){
        if(!enabled)return;
        String message=String.format(Locale.US,event.pattern,(Object[])values);
        lines.addFirst(LocalDateTime.now().format(TIME)+"  "+event.source+"  "+(event.error?"ERROR  ":"")+prefix+message);
        if(lines.size()>capacity)lines.removeLast();
        save();
    }
    private void save(){revision++;persist.accept(String.join("\n",lines));}
    synchronized void clear(){lines.clear();save();}
    synchronized long revision(){return revision;}
    synchronized int count(){return lines.size();}
    synchronized String view(String filter){
        StringBuilder text=new StringBuilder();
        for(String row:lines){
            if(!filter.equals("All")&&!row.contains("  "+filter+"  "))continue;
            if(text.length()>0)text.append("\n\n");
            text.append(row);
        }
        return text.toString();
    }
}
