package dev.odstudios.aether;
import java.io.*;
import java.util.*;
import org.json.*;
public class UpdateCheck {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        Map<String,String> state=new HashMap<>();
        String id="chat."+UUID.randomUUID();
        state.put(id,"{\"title\":\"My chat\",\"pin\":true,\"messages\":[[\"YOU\",\"Hello\"]]}");
        state.put("name","Om");state.put("usage.demo","1,2,3,4");state.put("memory","short answers");state.put("apiKey","not-exported");
        String data=Archive.export(state);
        check(!data.contains("not-exported"));
        JSONObject r=Archive.parse(data);check(r.length()==4&&r.getString("memory").equals("short answers"));
        JSONObject chat=new JSONObject(r.getString(id));check(chat.getBoolean("pin")&&Archive.markdown(chat).startsWith("# My chat")&&Archive.markdown(chat).contains("Hello"));
        check(Web.resumeAllowed(206,128,"bytes 128-255/256",256));
        check(!Web.resumeAllowed(200,128,null,256));
        try{Web.resumeAllowed(206,128,"bytes 12-255/256",256);throw new AssertionError();}catch(IOException ok){}
        Web w=new Web(1);
        File file=File.createTempFile("gguf","part");java.nio.file.Files.writeString(file.toPath(),"abc");
        String[] entry={"test","3","ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad","https://huggingface.co/example"};
        w.model(entry,file,i->{});
        entry[2]="bad";try{w.verify(file,entry);throw new AssertionError();}catch(IOException ok){}check(!file.exists());
        var f=new CloudCheck.Fake();
        Cloud g=new Cloud(3,"","example-key","","");
        f.response="{\"models\":[{\"name\":\"models/gemini-test\",\"supportedGenerationMethods\":[\"generateContent\"]}]}";
        g.check(f);check(g.model.equals("gemini-test"));check(f.last.header("x-goog-api-key").equals("example-key"));
        check(f.last.url().host().equals("generativelanguage.googleapis.com"));
        f.response="{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"Answer\"}]},\"groundingMetadata\":{\"groundingChunks\":[{\"web\":{\"uri\":\"https://example.org\"}}]}}]}";
        g.ground=true;check(g.send(f,"Test",new int[3]).contains("https://example.org"));
        okio.Buffer body=new okio.Buffer();f.last.body().writeTo(body);check(body.readUtf8().contains("google_search"));
        Cloud custom=new Cloud(5,"https://example.org/api/v1","k","","");
        check(custom.request("/models",null).url().encodedPath().equals("/api/v1/models"));
        System.out.println("Archive, resume validation, checksum, Gemini grounding and custom URL checks passed");
    }
}
