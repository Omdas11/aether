package dev.odstudios.aether;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

final class ReplyBuffer extends ByteArrayOutputStream {
    private int drawn;
    boolean first(){return drawn==0;}
    String delta(){
        int end=count;
        int lead=count-1;
        while(lead>=drawn&&(buf[lead]&192)==128)lead--;
        if(lead>=drawn){
            int c=buf[lead]&255;
            int need=c>=240?4:c>=224?3:c>=192?2:1;
            if(count-lead<need)end=lead;
        }
        String text=new String(buf,drawn,end-drawn,StandardCharsets.UTF_8);
        drawn=end;
        return text;
    }
}
