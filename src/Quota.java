package dev.odstudios.aether;

import okhttp3.Response;
import org.json.*;
import java.util.*;

final class Quota {
    static final String[] console={
        null,"https://github.com/settings/billing","https://www.kaggle.com/code",
        "https://aistudio.google.com/rate-limit","https://console.groq.com/settings/limits",null,
        "https://openrouter.ai/activity","https://cloud.sambanova.ai","https://console.mistral.ai/usage",
        "https://build.nvidia.com","https://z.ai/manage-apikey/apikey-list",null,
        "https://app.requesty.ai","https://dash.cloudflare.com",null
    };
    // Exact IDs only. A listing, a successful request and a zero price are distinct signals.
    static boolean free(int kind,String id){
        switch(kind){
            case 3:return id.matches("gemini-(helium|4-hydrogen|3[.](8-flash|6-flash|5-flash-lite|1-flash-lite))");
            case 4:return id.matches("openai/gpt-oss-(120b|20b)|qwen/qwen3[.]8-27b");
            case 6:return id.equals("openrouter/free")||id.endsWith(":free");
            case 11:return id.endsWith(":free")||id.endsWith("-free")||id.endsWith("/free");
            case 7:case 10:case 12:case 13:return Arrays.asList(Cloud.fallback[kind]).contains(id);
            case 14:return true;
            default:return false;
        }
    }
    static boolean paid(int kind,String id){
        return kind==3&&(id.equals("gemini-4-neon")||id.equals("gemini-4-carbon")||id.equals("gemini-3.1-pro-preview"));
    }
    static String price(int kind,String id){
        if(paid(kind,id))return "Paid only";
        if(free(kind,id))return kind==6||kind==10||kind==11||kind==12?"$0 model":"Free tier listed";
        return "Check plan · May cost money";
    }
    static String number(Response r,String key){
        String value=r.header(key,"");
        return value.matches("[0-9]{1,18}")?value:"";
    }
    static String duration(String value){
        return value.matches("([0-9]{1,12}([.][0-9]{1,6})?(ms|s|m|h|d)){1,5}")?value:"";
    }
    static String window(Response r,String suffix,String unit){
        String left=number(r,"x-ratelimit-remaining"+suffix);
        if(left.isEmpty())return "";
        String cap=number(r,"x-ratelimit-limit"+suffix);
        String reset=duration(r.header("x-ratelimit-reset"+suffix,""));
        return "\n"+unit+" left   "+left+(cap.isEmpty()?"":" / "+cap)+(reset.isEmpty()?"":"   ·   resets in "+reset);
    }
    static String read(Response r)throws java.io.IOException{
        boolean groq=r.request().url().host().equals("api.groq.com");
        String requests=window(r,"-requests",groq?"Requests today":"Requests");
        if(requests.isEmpty())requests=window(r,"","Rate units");
        String limits=requests+window(r,"-tokens",groq?"Tokens this minute":"Tokens");
        if(r.code()==402)return "Payment or credits required"+limits;
        if(r.code()!=429)return limits.trim();
        String retry=number(r,"retry-after");
        if(!retry.isEmpty())retry+="s";
        boolean zero=false;
        if(r.request().url().host().equals("generativelanguage.googleapis.com")){
            try{
                JSONArray details=new JSONObject(r.peekBody(65536).string()).getJSONObject("error").getJSONArray("details");
                for(int i=0;i<details.length();i++){
                    JSONObject item=details.getJSONObject(i);
                    if(retry.isEmpty())retry=duration(item.optString("retryDelay"));
                    JSONArray violations=item.optJSONArray("violations");
                    if(violations!=null)for(int j=0;j<violations.length();j++){
                        JSONObject v=violations.getJSONObject(j);
                        if("0".equals(v.optString("quotaValue")))zero=true;
                    }
                }
            }catch(JSONException ignored){}
        }
        return (zero?"Quota limit is zero for this project": "Rate or quota limit reached"
            +(retry.isEmpty()?"":" · Retry after "+retry))+limits;
    }
    static String keyBudget(Cloud c,Cloud.Transport transport)throws Exception{
        if(c.kind!=6)throw new IllegalArgumentException();
        JSONObject data=new JSONObject(transport.api(c.request("/key",null))).getJSONObject("data");
        if(!data.has("limit_remaining"))return "Key budget unavailable";
        if(data.isNull("limit_remaining"))return "No spending cap set on this key";
        double left=data.getDouble("limit_remaining");
        if(!Double.isFinite(left)||left<0)return "Key budget unavailable";
        return String.format(Locale.US,"$%.4f left on key spending cap",left);
    }
}
