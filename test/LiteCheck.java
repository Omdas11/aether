package dev.odstudios.aether;
import com.google.ai.edge.litertlm.*;
import java.util.*;

public class LiteCheck {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        for(int threads:new int[]{1,4,8,10}){
            EngineConfig cfg=LiteChat.engineConfig("/private/local.litertlm",threads,"/cache");
            check(((Backend.CPU)cfg.getBackend()).getThreadCount()==threads);
            check(cfg.getMaxNumTokens()==4096&&cfg.getVisionBackend()==null&&cfg.getAudioBackend()==null);
        }
        ConversationConfig cfg=LiteChat.config("note","Hi","Hello",new int[]{75,110,40,90,0});
        check(cfg.getInitialMessages().size()==2&&!cfg.getAutomaticToolCalling());
        check(cfg.getSamplerConfig().getTopK()==40&&cfg.getSamplerConfig().getTemperature()==0.75);
        check(cfg.getSamplerConfig().getTopP()==0.9&&cfg.getSystemInstruction()!=null);
        check(LiteChat.config("","","",new int[]{0,100,1,5,0}).getInitialMessages().isEmpty());
        String[] entry=Catalog.gemma4();
        check(Long.parseLong(entry[1])>Integer.MAX_VALUE&&entry[3].endsWith("gemma-4-E2B-it.litertlm"));
        for(String[] row:Catalog.ALL){
            check(Catalog.lite(row[0])==row[3].endsWith(".litertlm"));
            check(!Catalog.group(row[0]).equals("Other models"));
        }
        List<String> ids=Arrays.asList("gemini-2.5-flash","Qwen/Qwen3","gemini-pro");
        check(Catalog.grouped(ids).equals(Arrays.asList("Qwen/Qwen3","gemini-2.5-flash","gemini-pro")));
        check(Catalog.matches("gemini-pro","google")&&Catalog.matches("qwen3","alibaba"));
        System.out.println("Family grouping, Gemma catalog, LiteRT CPU configuration and chat settings passed");
    }
}
