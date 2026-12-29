package dev.odstudios.aether;

import com.google.ai.edge.litertlm.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** A single private turn. No Main, preferences, history, URL dispatcher or tool providers. */
final class TorInference {
    private native String run(String model,byte[] prompt,int threads);
    private final byte[] output=new byte[65536];
    private int length;
    private volatile boolean cancelled;
    synchronized void clear(){
        cancelled=true;
        Arrays.fill(output,(byte)0);
        length=0;
    }
    synchronized boolean piece(byte[] chunk){
        if(cancelled||length+chunk.length>output.length)return false;
        System.arraycopy(chunk,0,output,length,chunk.length);
        length+=chunk.length;
        return true;
    }
    String answer(String path,String name,int threads,String excerpt,String question)throws Exception{
        try{
            if(cancelled)return "";
            String input=TorText.prompt(excerpt,question);
            if(Catalog.lite(name))gemma(path,threads,input);
            else{
                byte[] prompt=Prompt.build(name,"","","",input,0).getBytes(StandardCharsets.UTF_8);
                try{if(run(path,prompt,threads)!=null)throw new IOException("Local inference failed");}
                finally{Arrays.fill(prompt,(byte)0);}
            }
            synchronized(this){
                if(length==0)throw new IOException("No answer");
                return new String(output,0,length,StandardCharsets.UTF_8);
            }
        }finally{clear();}
    }
    private void gemma(String path,int threads,String input)throws Exception{
        try(Engine engine=new Engine(LiteChat.engineConfig(path,threads,":nocache"))){
            engine.initialize();
            if(cancelled)return;
            ConversationConfig cfg=LiteChat.config("","","",new int[]{40,110,40,90,768});
            try(Conversation chat=engine.createConversation(cfg)){
                CountDownLatch done=new CountDownLatch(1);
                AtomicBoolean failed=new AtomicBoolean();
                chat.sendMessageAsync(input,new MessageCallback(){
                    public void onMessage(Message message){
                        if(!piece(message.toString().getBytes(StandardCharsets.UTF_8)))failed.set(true);
                    }
                    public void onDone(){done.countDown();}
                    public void onError(Throwable error){failed.set(true);done.countDown();}
                },Collections.emptyMap(),null,null,null,768);
                while(!done.await(100,TimeUnit.MILLISECONDS)){
                    if(cancelled||failed.get()){chat.cancelProcess();done.await();break;}
                }
                if(failed.get())throw new IOException("Local inference failed");
            }
        }
    }
}
