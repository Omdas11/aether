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
        System.out.println("Cloud request, token isolation, response and usage tests passed");
    }
}
