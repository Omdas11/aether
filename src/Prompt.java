package dev.odstudios.aether;

import java.util.*;
import java.nio.charset.StandardCharsets;

final class Prompt {
    static String family(String name){return name.toLowerCase(Locale.ROOT);}
    static boolean thinking(String name){
        String id=family(name);
        return !id.contains("gemma")&&!id.contains("smollm")&&!id.contains("qwen2");
    }
    static String clean(String text){
        return text.replace("<|","< |").replace("<start_of_turn>","< start_of_turn>")
            .replace("<end_of_turn>","< end_of_turn>").replace("<bos>","< bos>").replace("<eos>","< eos>");
    }
    static String turn(String who,String text){
        return "<|im_start|>"+who+"\n"+clean(text)+"<|im_end|>\n";
    }
    static String pair(String q,String a){
        return "<start_of_turn>user\n"+clean(q)+"<end_of_turn>\n<start_of_turn>model\n"+a;
    }
    static String build(String name,String memory,String previous,String answer,String query,int limit){
        List<String[]> turns=new ArrayList<>();
        if(!answer.isEmpty())turns.add(new String[]{previous,answer});
        return build(name,memory,turns,query,limit);
    }
    // Reserve a conservative byte-token budget for previous turns and their role markers.
    static List<String[]> recent(List<String[]> messages,String previous,String answer){
        List<String[]> turns=new ArrayList<>();
        int remaining=1024;
        for(int i=messages.size()-2;i>=0&&turns.size()<4;i-=2){
            String[] q=messages.get(i),a=messages.get(i+1);
            if(!"YOU".equals(q[0])||!"AETHER".equals(a[0])||a[1].isEmpty())break;
            if(turns.isEmpty()&&(!q[1].equals(previous)||!a[1].equals(answer)))break;
            remaining-=96+clean(q[1]).getBytes(StandardCharsets.UTF_8).length+clean(a[1]).getBytes(StandardCharsets.UTF_8).length;
            if(remaining<0)break;
            turns.add(0,new String[]{q[1],a[1]});
        }
        return turns;
    }
    static String build(String name,String memory,List<String[]> turns,String query,int limit){
        StringBuilder history=new StringBuilder();
        if(family(name).contains("gemma")){
            String note=memory.isEmpty()?"":memory+"\n\n";
            for(String[] t:turns){
                history.append(pair(note+t[0],clean(t[1])+"<end_of_turn>\n"));
                note="";
            }
            return "<bos>"+history+pair(note+query,"");
        }
        for(String[] t:turns)history.append(turn("user",t[0])).append(turn("assistant",t[1]));
        boolean think=thinking(name);
        return (memory.isEmpty()?"":turn("system",memory))
            +history
            +turn("user",query+(think?(limit>0?" /think":" /no_think"):""))
            +"<|im_start|>assistant\n"+(think?"<think>\n"+(limit>0?"":"\n</think>\n\n"):"");
    }
}
