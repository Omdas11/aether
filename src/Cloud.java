package dev.odstudios.aether;

import okhttp3.*;
import org.json.*;
import java.io.IOException;

/** Volatile session. No credentials or response bodies go to preferences. */
final class Cloud {
    interface Transport {String api(Request request)throws IOException;}
    static final String[] names={"Cloudflare Tunnel","GitHub Codespaces","Kaggle Notebook"};
    final int kind;
    final String address,key,id,secret;
    String model="",previous="",answer="";
    Cloud(int kind,String location,String key,String id,String secret)throws IOException{
        this.kind=kind;this.key=key;this.id=id;this.secret=secret;
        if(kind==2){
            if(!location.matches("[A-Za-z0-9_-]+/[A-Za-z0-9_-]+")||key.isEmpty())
                throw new IOException("Enter owner/notebook-slug and your Kaggle API token.");
            address=location;return;
        }
        HttpUrl url=Web.check(location);
        if(url.query()!=null||url.fragment()!=null||url.port()!=443)
            throw new IOException("Use an HTTPS base URL without query or fragment.");
        if(kind==1&&(!url.host().matches("[a-z0-9-]+-[0-9]{1,5}\\.app\\.github\\.dev")||key.isEmpty()))
            throw new IOException("Enter a private Codespace port URL and its token.");
        if(kind==0&&id.isEmpty()!=secret.isEmpty())throw new IOException("Both Cloudflare Access fields are required together.");
        String base=url.toString().replaceAll("/+$","");
        address=base.endsWith("/v1")?base:base+"/v1";
    }
    Request request(String path,JSONObject json){
        Request.Builder b=new Request.Builder().url(kind==2?
            "https://api.kaggle.com/v1/kernels.KernelsApiService/"+(path.equals("start")?"CreateKernelSession":"GetKernelSessionStatus"):address+path);
        if(!key.isEmpty()){
            if(kind==1)b.header("X-Github-Token",key);
            else b.header("Authorization","Bearer "+key);
        }
        if(kind==0&&!id.isEmpty())b.header("CF-Access-Client-Id",id).header("CF-Access-Client-Secret",secret);
        if(kind==1&&!secret.isEmpty())b.header("Authorization","Bearer "+secret);
        if(json!=null)b.post(RequestBody.create(MediaType.parse("application/json"),json.toString()));
        return b.build();
    }
    String start(Transport web)throws Exception{
        if(kind!=2)throw new IOException("Choose a notebook.");
        JSONObject req=new JSONObject().put("slug",address).put("machineShape","NvidiaTeslaT4")
            .put("kernelType","notebook").put("language","python");
        JSONObject result=new JSONObject(web.api(request("start",req)));
        if(result.has("error"))throw new IOException("Kaggle rejected the session.");
        return "Session requested. Check Kaggle for availability and quota.";
    }
    String check(Transport web)throws Exception{
        if(kind==2){
            String[] pair=address.split("/");
            JSONObject q=new JSONObject().put("userName",pair[0]).put("kernelSlug",pair[1]);
            JSONObject result=new JSONObject(web.api(request("",q)));
            String state=String.valueOf(result.get("status"));
            if(state.matches("[0-6]"))state=new String[]{"Queued","Running","Complete","Error","Cancellation requested","Cancelled","New"}[Integer.parseInt(state)];
            if(!state.matches("[a-zA-Z_ ]{1,60}"))throw new IOException("Unexpected notebook status");
            return address+" • "+state;
        }
        JSONArray data=new JSONObject(web.api(request("/models",null))).getJSONArray("data");
        if(data.length()==0)throw new IOException("Start a model on your server first.");
        model=data.getJSONObject(0).getString("id").trim();
        if(model.isEmpty()||model.length()>250)throw new IOException("Invalid server model ID");
        return names[kind]+" connected • "+model;
    }
    static JSONObject turn(String role,String text)throws JSONException{
        return new JSONObject().put("role",role).put("content",text);
    }
    String send(Transport web,String q,int[] stats)throws Exception{
        if(kind==2||model.isEmpty())throw new IOException("Select a running model server.");
        JSONArray chat=new JSONArray();
        if(!previous.isEmpty())chat.put(turn("user",previous)).put(turn("assistant",answer));
        chat.put(turn("user",q));
        JSONObject req=new JSONObject().put("model",model).put("messages",chat).put("stream",false);
        JSONObject result=new JSONObject(web.api(request("/chat/completions",req)));
        JSONObject message=result.getJSONArray("choices").getJSONObject(0).getJSONObject("message");
        String text=message.optString("content","").trim();
        if(text.isEmpty())throw new IOException("No answer received.");
        JSONObject usage=result.optJSONObject("usage");
        if(usage!=null){stats[0]=usage.optInt("prompt_tokens");stats[1]=usage.optInt("completion_tokens");}
        previous=q;answer=text;return text;
    }
}
