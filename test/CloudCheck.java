package dev.odstudios.aether;
import java.io.*;
import okhttp3.Request;
import org.json.JSONObject;

public class CloudCheck {
    static void expect(boolean ok){if(!ok)throw new AssertionError();}
    static class Fake implements Cloud.Transport {
        Request last;
        String response;
        public String api(Request r){last=r;return response;}
    }
    public static void main(String[] args)throws Exception{
        Fake mock=new Fake();
        for(String url:new String[]{"http://a.example","https://u:p@a.example","https://a.example?api=key","https://test-8.app.github.dev.example.com"}){
            try{new Cloud(1,url,"token","","");throw new AssertionError();}catch(IOException expected){}
        }
        Cloud space=new Cloud(1,"https://work-8080.app.github.dev","token","","modelKey");
        mock.response="{\"data\":[{\"id\":\"demo\"}]}";
        space.check(mock);
        expect(mock.last.url().encodedPath().equals("/v1/models"));
        expect(mock.last.header("X-Github-Token").equals("token"));
        expect(mock.last.header("Authorization").equals("Bearer modelKey"));
        Cloud tunnel=new Cloud(0,"https://ai.example.org/v1/","api","id","secret");
        tunnel.check(mock);
        expect(mock.last.header("CF-Access-Client-Secret").equals("secret"));
        expect(mock.last.header("X-Github-Token")==null);
        mock.response="{\"choices\":[{\"message\":{\"content\":\"Hello\"}}],\"usage\":{\"prompt_tokens\":3,\"completion_tokens\":1}}";
        int[] stats=new int[3];
        expect(tunnel.send(mock,"First prompt",stats).equals("Hello"));
        expect(stats[0]==3&&stats[1]==1);
        expect(mock.last.url().encodedPath().equals("/v1/chat/completions"));
        okio.Buffer b=new okio.Buffer();mock.last.body().writeTo(b);
        expect(new JSONObject(b.readUtf8()).getJSONArray("messages").length()==1);
        Cloud kaggle=new Cloud(2,"test/notebook","api","","");
        mock.response="{\"status\":1}";
        expect(kaggle.check(mock).contains("Running"));
        mock.response="{\"status\":\"COMPLETE\"}"; expect(kaggle.check(mock).contains("COMPLETE"));
        expect(mock.last.url().host().equals("api.kaggle.com"));
        expect(mock.last.url().encodedPath().endsWith("GetKernelSessionStatus"));
        mock.response="{\"name\":\"op\"}";
        kaggle.start(mock);
        expect(mock.last.url().encodedPath().endsWith("CreateKernelSession"));
        mock.response="{\"metadata\":{\"kernelSessionId\":123}}";
        kaggle.start(mock);
        expect(kaggle.sessionId.equals("123"));
        try{kaggle.cancelSession(mock,"op");throw new AssertionError();}catch(IOException expected){}
        mock.response="{}";
        kaggle.cancelSession(mock,"123");
        expect(mock.last.url().encodedPath().endsWith("CancelKernelSession"));
        expect(kaggle.sessionId.isEmpty());
        mock.response="{\"gpuQuota\":{\"timeUsed\":\"5400.0s\"}}";
        expect(kaggle.acceleratorUsage(mock).contains("1.50 h used"));
        expect(mock.last.url().encodedPath().endsWith("GetAcceleratorQuotaStatistics"));
        tunnel.model="aether-qwen3-8b";
        mock.response="{\"GPU\":45,\"VRAM\":60,\"CPU\":20,\"RAM\":40}";
        expect(tunnel.hardware(mock).contains("VRAM 60%"));
        expect(mock.last.url().encodedPath().equals("/v1/hardware"));
        expect(mock.last.header("Authorization").equals("Bearer api"));
        for(String name:new String[]{"Study","Qwen","Data","Speech"}){
            String source=java.nio.file.Files.readString(java.nio.file.Path.of("assets/notebooks/"+name+".ipynb"));
            boolean dataset=name.equals("Data")||name.equals("Speech");
            String value=dataset?"owner/files":"a \"quote\"\nprint('unexpected')";
            mock.response="{\"ref\":\"test/notebook\",\"versionNumber\":1}";
            expect(kaggle.deploy(mock,name,source,value).contains("Submitted"));
            expect(mock.last.url().encodedPath().endsWith("/SaveKernel"));
            okio.Buffer bytes=new okio.Buffer();
            mock.last.body().writeTo(bytes);
            JSONObject req=new JSONObject(bytes.readUtf8());
            expect(req.getBoolean("isPrivate")&&!req.has("kernelExecutionType"));
            expect(req.getBoolean("enableGpu")==(name.equals("Qwen")||name.equals("Speech")));
            expect(req.getBoolean("enableInternet")!=name.equals("Data"));
            if(dataset)expect(req.getJSONArray("datasetDataSources").getString(0).equals(value));
            else{
                String code=new JSONObject(req.getString("text")).getJSONArray("cells").getJSONObject(2).getString("source");
                expect(code.contains(JSONObject.quote(value)));
            }
        }
        // Free presets: fixed HTTPS bases, key required, no URL field needed.
        Cloud router=new Cloud(6,"","key","","");
        expect(router.address.equals("https://openrouter.ai/api/v1"));
        try{new Cloud(7,"","","","");throw new AssertionError();}catch(IOException expected){}
        // OpenRouter lists only $0 models, router first.
        mock.response="{\"data\":[{\"id\":\"openai/gpt-5\"},{\"id\":\"google/gemma-4-26b-a4b-it:free\"},{\"id\":\"openrouter/free\"}]}";
        router.check(mock);
        expect(router.models.size()==2&&router.models.get(0).equals("openrouter/free"));
        expect(mock.last.header("Authorization").equals("Bearer key"));
        // SambaNova narrows to its known free-table models when present.
        Cloud samba=new Cloud(7,"","key","","");
        mock.response="{\"data\":[{\"id\":\"DeepSeek-V3.1\"},{\"id\":\"gpt-oss-120b\"}]}";
        samba.check(mock);
        expect(samba.models.size()==1&&samba.models.get(0).equals("gpt-oss-120b"));
        // A preset without a usable /models list falls back to known models,
        // but an auth failure is never masked.
        Cloud zai=new Cloud(10,"","key","","");
        Cloud.Transport broken=r->{throw new IOException("HTTP 404");};
        zai.check(broken);
        expect(zai.model.equals("glm-4.7-flash"));
        Cloud.Transport denied=r->{throw new IOException("Access denied. Check the key");};
        try{zai.check(denied);throw new AssertionError();}catch(IOException expected){}
        // Reasoning tokens are counted as thinking.
        mock.response="{\"choices\":[{\"message\":{\"content\":\"Hi\"}}],\"usage\":{\"prompt_tokens\":5,\"completion_tokens\":9,\"completion_tokens_details\":{\"reasoning_tokens\":4}}}";
        int[] cloudStats=new int[3];
        expect(router.send(mock,"Hello",cloudStats).equals("Hi"));
        expect(cloudStats[0]==5&&cloudStats[1]==9&&cloudStats[2]==4);
        System.out.println("Cloud request, token isolation, response and usage tests passed");
    }
}
