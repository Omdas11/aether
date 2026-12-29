package dev.odstudios.aether;

import java.io.IOException;
import okhttp3.*;
import org.json.*;

public class QuotaCheck {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        Cloud g=new Cloud(3,"","test","","");
        JSONArray models=new JSONArray();
        for(String id:new String[]{"gemini-4-neon","unknown-flash","gemini-3.5-flash-lite"})
            models.put(new JSONObject().put("name","models/"+id).put("supportedGenerationMethods",new JSONArray().put("generateContent")));
        String listing=new JSONObject().put("models",models).toString();
        g.check(r->listing);
        check(g.model.equals("gemini-3.5-flash-lite")&&Quota.paid(3,g.models.get(2)));
        check(!Quota.free(3,"unknown-flash")&&!Quota.free(5,g.model));
        Cloud router=new Cloud(6,"","test","","");
        check(Quota.keyBudget(router,r->{
            check(r.url().encodedPath().equals("/api/v1/key")&&r.method().equals("GET"));
            return "{\"data\":{\"limit_remaining\":2.25}}";
        }).contains("$2.2500"));
        check(Quota.keyBudget(router,r->"{\"data\":{\"limit_remaining\":null}}").contains("No spending cap"));
        Web.route=1;
        Web web=new Web(1,0,chain->new Response.Builder().request(chain.request()).code(429)
            .protocol(Protocol.HTTP_1_1).message("limit").body(ResponseBody.create(MediaType.parse("application/json"),
            "{\"error\":{\"message\":\"private\",\"details\":[{\"retryDelay\":\"23s\"}]}}")).build());
        try{web.api(g.request("/models",null));throw new AssertionError();}catch(IOException e){
            check(e.getMessage().contains("23s")&&!e.getMessage().contains("private")&&web.status==429);
        }
        try{router.check(web);throw new AssertionError();}catch(IOException expected){check(router.models.isEmpty());}
        Web groq=new Web(1,0,chain->new Response.Builder().request(chain.request()).code(200)
            .protocol(Protocol.HTTP_1_1).message("OK").body(ResponseBody.create(null,"{}"))
            .header("x-ratelimit-remaining-requests","0").header("x-ratelimit-limit-requests","100")
            .header("x-ratelimit-reset-requests","2m4.3s").header("x-ratelimit-remaining-tokens","300")
            .header("x-ratelimit-reset-tokens","5s").build());
        groq.api(new Cloud(4,"","test","","").request("/models",null));
        check(groq.quota.contains("0 / 100")&&groq.quota.contains("2m4.3s")&&groq.quota.contains("300")&&groq.quota.contains("5s"));
        System.out.println("Provider pricing, budget, quota headers and rate limits passed");
    }
}
