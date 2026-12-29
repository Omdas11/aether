package dev.odstudios.aether;

import java.util.Locale;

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
        boolean prior=!answer.isEmpty();
        if(family(name).contains("gemma")){
            String note=memory.isEmpty()?"":memory+"\n\n";
            return "<bos>"+(prior?pair(note+previous,clean(answer)+"<end_of_turn>\n"):"")
                +pair((prior?"":note)+query,"");
        }
        boolean think=thinking(name);
        return (memory.isEmpty()?"":turn("system",memory))
            +(prior?turn("user",previous)+turn("assistant",answer):"")
            +turn("user",query+(think?(limit>0?" /think":" /no_think"):""))
            +"<|im_start|>assistant\n"+(think?"<think>\n"+(limit>0?"":"\n</think>\n\n"):"");
    }
}
