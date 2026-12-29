package dev.odstudios.aether;

import com.google.ai.edge.litertlm.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** Confined to Main's inference worker except for LiteRT's streaming callbacks. */
final class LiteChat {
    private Engine engine;
    private int threads;
    void release(){
        Engine old=engine;
        engine=null;
        if(old!=null&&old.isInitialized())try{old.close();}catch(RuntimeException ignored){}
    }
    static EngineConfig engineConfig(String path,int threads,String cache){
        return new EngineConfig(path,new Backend.CPU(threads,null),null,null,4096,null,cache);
    }
    static ConversationConfig config(String memory,String previous,String answer,int[] settings){
        List<Message> history=answer.isEmpty()?Collections.emptyList():
            Arrays.asList(Message.Companion.user(previous),Message.Companion.model(answer));
        return conversation(memory,history,settings);
    }
    private static ConversationConfig conversation(String memory,List<Message> history,int[] settings){
        SamplerConfig sampler=new SamplerConfig(settings[2],settings[3]/100d,settings[0]/100d,
            ThreadLocalRandom.current().nextInt(Integer.MAX_VALUE));
        return new ConversationConfig(memory.isEmpty()?null:Contents.Companion.of(memory),
            history,Collections.emptyList(),sampler,false);
    }
    String reply(Main app,String query,int[] settings,int count,List<String[]> turns){
        try{
            if(engine==null||threads!=count){
                release();
                ExperimentalFlags.INSTANCE.setEnableBenchmark(true);
                EngineConfig cfg=engineConfig(app.model().getAbsolutePath(),count,app.getCacheDir().getAbsolutePath());
                engine=new Engine(cfg);
                engine.initialize();
                threads=count;
            }
            if(app.stop)return "Stopped";
            List<Message> history=new ArrayList<>();
            for(String[] t:turns){
                history.add(Message.Companion.user(t[0]));
                history.add(Message.Companion.model(t[1]));
            }
            ConversationConfig cfg=conversation(app.chats.get("memory",""),history,settings);
            try(Conversation chat=engine.createConversation(cfg)){
                CountDownLatch done=new CountDownLatch(1);
                AtomicBoolean failed=new AtomicBoolean();
                chat.sendMessageAsync(query,new MessageCallback(){
                    public void onMessage(Message message){
                        if(!app.stop)app.piece(message.toString().getBytes(StandardCharsets.UTF_8));
                    }
                    public void onDone(){done.countDown();}
                    public void onError(Throwable error){failed.set(true);done.countDown();}
                },Collections.emptyMap(),new RepetitionPenaltyConfig(settings[1]/100f,null,null,128),
                    null,null,settings[4]>0?settings[4]:null);
                while(!done.await(100,TimeUnit.MILLISECONDS)){
                    if(app.stop){chat.cancelProcess();done.await();break;}
                }
                if(app.stop)return "Stopped";
                if(failed.get())return "LiteRT-LM could not finish. Try a shorter message or a new chat.";
                try{
                    BenchmarkInfo info=chat.getBenchmarkInfo();
                    app.stats[0]=Math.max(0,info.getLastPrefillTokenCount());
                    app.stats[1]=Math.max(0,info.getLastDecodeTokenCount());
                }catch(RuntimeException unavailable){/* Optional backend telemetry. */}
                return null;
            }
        }catch(OutOfMemoryError oom){
            release();return "Insufficient memory for Gemma 4. Close other apps or choose a smaller model.";
        }catch(Exception|LinkageError error){
            boolean loaded=engine!=null&&engine.isInitialized();
            release();
            return loaded?"LiteRT-LM failed. Try a shorter prompt or a new chat.":
                "Cannot open model with LiteRT-LM. Check free memory or reinstall Gemma 4 E2B.";
        }
    }
}
