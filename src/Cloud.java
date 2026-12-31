package dev.odstudios.aether;

import okhttp3.*;
import org.json.*;
import java.io.IOException;

/** Volatile session. No credentials or response bodies go to preferences. */
final class Cloud {
    interface Transport {String api(Request request)throws IOException;}
    static final String[] names={"Cloudflare Tunnel","GitHub Codespaces","Kaggle Notebook","Gemini","Groq","Custom API",
        "OpenRouter","SambaNova","Mistral","NVIDIA NIM","Z.ai GLM",
        "Kilo Gateway","Requesty","Cloudflare Workers AI","OVH AI Endpoints"};
    // Presets (checked 31 Dec 2026). Kinds 6-14 are appended so existing
    // kind indices, guides and saved state never shift. Kind 13 builds its
    // base from the account ID, so its presetBase entry stays null.
    static final String[] presetBase={null,null,null,null,null,null,
        "https://openrouter.ai/api/v1","https://api.sambanova.ai/v1","https://api.mistral.ai/v1",
        "https://integrate.api.nvidia.com/v1","https://api.z.ai/api/paas/v4",
        "https://ai-gateway.kilo.ai/api/v1","https://router.requesty.ai/v1",null,
        "https://oai.endpoints.kepler.ai.cloud.ovh.net/v1"};
    static final String[] quotaText={
        "Your server sets the limit","Your Codespace sets the limit","Kaggle GPU quota applies",
        "Project and model limits vary. Check AI Studio for your tier.",
        "Limits vary by model. Groq reports daily requests and tokens per minute.",
        "Your endpoint sets the limit",
        "Free routes have separate daily and per-minute caps.",
        "Your account plan controls free access and billing.",
        "API use is paid. The free Experiment plan includes no API usage.",
        "Preview access and limits vary by account.",
        "Flash model availability and rate limits can vary.",
        "Free models only in Aether. Anonymous limit is 200 requests/hour per IP.",
        "Free models: 200 requests/day and 20/minute for new organizations, shared across models.",
        "10,000 free Neurons/day per account, resetting at 00:00 UTC. Paid plans bill beyond that.",
        "Anonymous free lane: 2 requests/minute per IP and model. A token switches to paid per-token billing."};
    static final String[] keyPage={null,null,null,"https://aistudio.google.com/apikey",
        "https://console.groq.com/keys",null,"https://openrouter.ai/settings/keys",
        "https://cloud.sambanova.ai","https://console.mistral.ai/api-keys",
        "https://build.nvidia.com","https://z.ai/manage-apikey/apikey-list",null,
        "https://app.requesty.ai/api-keys","https://dash.cloudflare.com",null};
    // Used only when a preset's /models call fails for a non-auth reason,
    // so a missing model-list endpoint cannot block a known free model.
    static final String[][] fallback={null,null,null,null,null,null,
        {"openrouter/free","nvidia/nemotron-3-ultra-550b-a55b:free","google/gemma-4-26b-a4b-it:free","google/gemma-4-31b-it:free"},
        {"gpt-oss-120b","gemma-4-31B-it"},
        {"mistral-small-latest","codestral-latest"},
        {"nvidia/llama-3.3-nemotron-super-49b-v1","meta/llama-3.3-70b-instruct"},
        {"glm-4.7-flash","glm-4.5-flash"},
        {"kilo-auto/free","upstage/solar-mini-4-5-free","nvidia/nemotron-3.5-lightning:free"},
        {"google/gemma-4-31b-it","nvidia/nemotron-3-nano-omni-30b-a3b-reasoning",
         "nvidia/nemotron-3.5-lightning-30b-a3b","nvidia/nemotron-3-ultra-550b-a55b"},
        {"@cf/openai/gpt-oss-120b","@cf/openai/gpt-oss-20b","@cf/meta/llama-3.3-70b-instruct-fp8-fast",
         "@cf/qwen/qwen3.8-27b","@cf/google/gemma-4-26b-a4b-it"},
        {"gpt-oss-120b","gpt-oss-20b","Meta-Llama-3_3-70B-Instruct","Qwen3.8-27B"}};
    static boolean preset(int kind){return kind>=6&&kind<names.length;}
    // Kilo and OVH serve a free anonymous lane; a key is optional there.
    static boolean keyless(int kind){return kind==11||kind==14;}
    final int kind;
    final String address,key,id,secret;
    final java.util.ArrayList<String> models=new java.util.ArrayList<>();
    boolean ground;
    String suggestions="";
    String model="",previous="",answer="";
    Cloud(int kind,String location,String key,String id,String secret)throws IOException{
        this.kind=kind;this.key=key;this.id=id;this.secret=secret;
        if(kind==3||kind==4||preset(kind)){
            if(key.isEmpty()&&!keyless(kind))throw new IOException("Enter an API key.");
            if(kind==13){
                if(!id.matches("[A-Za-z0-9_-]{8,64}"))
                    throw new IOException("Enter your Cloudflare account ID.");
                address="https://api.cloudflare.com/client/v4/accounts/"+id+"/ai/v1";
            }else address=kind==3?"https://generativelanguage.googleapis.com/v1beta"
                :kind==4?"https://api.groq.com/openai/v1":presetBase[kind];
            return;
        }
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
        address=kind==5||base.endsWith("/v1")?base:base+"/v1";
    }
    Request request(String path,JSONObject json){
        Request.Builder b=new Request.Builder().url(kind==2?
            "https://api.kaggle.com/v1/kernels.KernelsApiService/"+(path.equals("start")?"CreateKernelSession":path.equals("stop")?"CancelKernelSession":
                path.equals("deploy")?"SaveKernel":path.equals("quota")?"GetAcceleratorQuotaStatistics":"GetKernelSessionStatus"):address+path);
        if(!key.isEmpty()){
            if(kind==3)b.header("x-goog-api-key",key);
            else if(kind==1)b.header("X-Github-Token",key);
            else b.header("Authorization","Bearer "+key);
        }
        if(kind==0&&!id.isEmpty())b.header("CF-Access-Client-Id",id).header("CF-Access-Client-Secret",secret);
        if(kind==1&&!secret.isEmpty())b.header("Authorization","Bearer "+secret);
        if(json!=null)b.post(RequestBody.create(MediaType.parse("application/json"),json.toString()));
        return b.build();
    }
    volatile String sessionId="";
    static boolean validSession(String value){
        return value.matches("[1-9][0-9]{0,17}");
    }
    String cancelSession(Transport web,String value)throws Exception{
        if(kind!=2||!validSession(value))throw new IOException("Enter a numeric Kaggle session ID.");
        JSONObject body=new JSONObject().put("kernelSessionId",Long.parseLong(value));
        JSONObject result=new JSONObject(web.api(request("stop",body)));
        if(result.has("error")||!result.optString("errorMessage").isEmpty())
            throw new IOException("Cancellation failed. Check Kaggle.");
        if(value.equals(sessionId))sessionId="";
        return "Cancellation requested. Verify shutdown in Kaggle.";
    }
    static String hours(JSONObject data,String field){
        String raw=data.optString(field);
        if(!raw.matches("[0-9]{1,12}([.][0-9]{1,9})?s"))return "—";
        return String.format(java.util.Locale.US,"%.2f h",Double.parseDouble(raw.substring(0,raw.length()-1))/3600);
    }
    String acceleratorUsage(Transport web)throws Exception{
        if(kind!=2)throw new IOException("Choose a notebook.");
        JSONObject data=new JSONObject(web.api(request("quota",new JSONObject())));
        StringBuilder out=new StringBuilder("Weekly account usage");
        for(String type:new String[]{"gpu","tpu"}){
            JSONObject q=data.optJSONObject(type+"Quota");
            if(q!=null)out.append("\n").append(type.toUpperCase(java.util.Locale.US)).append("  ")
                .append(hours(q,"timeUsed")).append(" used • ").append(hours(q,"timeReserved"))
                .append(" reserved • ").append(hours(q,"totalTimeAllowed")).append(" total");
        }
        return out.indexOf("\n")<0?"Quota unavailable":out.toString();
    }
    String hardware(Transport web)throws Exception{
        if((kind!=0&&kind!=5)||!model.equals("aether-qwen3-8b"))throw new IOException("Connect the Aether notebook model.");
        JSONObject data=new JSONObject(web.api(request("/hardware",null)));
        StringBuilder out=new StringBuilder();
        for(String field:new String[]{"GPU","VRAM","CPU","RAM"}){
            int n=data.getInt(field);
            if(n<0||n>100)throw new IOException("Invalid hardware reading.");
            if(out.length()>0)out.append("  •  ");
            out.append(field).append(" ").append(n).append("%");
        }
        return out.toString();
    }
    String deploy(Transport web,String template,String source,String input)throws Exception{
        if(kind!=2||!template.matches("Qwen|Study|Data|Speech"))throw new IOException("Choose a Kaggle template.");
        boolean dataset=template.equals("Speech")||template.equals("Data");
        if(dataset&&!input.matches("[A-Za-z0-9_-]+/[A-Za-z0-9_-]+"))throw new IOException("Enter dataset owner/slug.");
        if(!dataset&&(input.trim().isEmpty()||input.length()>12000))throw new IOException("Enter 1–12000 characters.");
        JSONObject notebook=new JSONObject(source);
        JSONArray cells=notebook.getJSONArray("cells");
        for(int i=0;i<cells.length();i++){
            JSONObject cell=cells.getJSONObject(i);
            JSONArray lines=cell.optJSONArray("source");
            if(lines==null)continue;
            StringBuilder code=new StringBuilder();
            for(int j=0;j<lines.length();j++){
                String line=lines.getString(j);
                if((template.equals("Study")&&line.startsWith("notes = "))||
                   (template.equals("Qwen")&&line.startsWith("prompt = "))){
                    line=line.substring(0,line.indexOf('='))+"= "+JSONObject.quote(input)+"\n";
                }
                code.append(line);
            }
            cell.put("source",code.toString());
        }
        boolean gpu=template.equals("Qwen")||template.equals("Speech");
        JSONObject body=new JSONObject().put("slug",address).put("newTitle",address.split("/")[1].replace('-',' '))
            .put("kernelType","notebook").put("language","python").put("text",notebook.toString())
            .put("isPrivate",true).put("enableInternet",!template.equals("Data")).put("enableGpu",gpu);
        if(dataset)body.put("datasetDataSources",new JSONArray().put(input));
        JSONObject result=new JSONObject(web.api(request("deploy",body)));
        if(!result.optString("error","").isEmpty()||!address.equalsIgnoreCase(result.optString("ref")))
            throw new IOException("Check Kaggle for submission status and dataset access.");
        return "Submitted • "+address;
    }
    String start(Transport web)throws Exception{
        if(kind!=2)throw new IOException("Choose a notebook.");
        JSONObject req=new JSONObject().put("slug",address).put("machineShape","NvidiaTeslaT4")
            .put("enableInternet",true).put("kernelType","notebook").put("language","python");
        JSONObject result=new JSONObject(web.api(request("start",req)));
        if(result.has("error"))throw new IOException("Kaggle rejected the session.");
        sessionId="";
        for(String part:new String[]{"metadata","response"}){
            JSONObject info=result.optJSONObject(part);
            if(info!=null&&validSession(info.optString("kernelSessionId")))sessionId=info.optString("kernelSessionId");
        }
        return "Session requested. Check Kaggle for availability and quota.";
    }
    boolean estimated,rememberAfterReply;
    final java.util.Map<String,String> outcomes=new java.util.HashMap<>();
    String label(String id){
        String price=kind==14&&!key.isEmpty()?"Paid token billing":Quota.price(kind,id);
        return price+(estimated?" · Fallback list":"")+outcomes.getOrDefault(id,"");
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
        estimated=false;models.clear();
        try{fetch(web);}catch(Exception e){
            // Never mask a bad key, a rate limit or a payment wall with
            // fallback models. Workers AI has no /models route, so its
            // known-model list also covers an unreadable catalog reply.
            String msg=String.valueOf(e.getMessage());
            boolean missing=msg.startsWith("HTTP 404")||msg.startsWith("HTTP 405");
            boolean catalog=kind==13&&!msg.startsWith("Access denied")
                &&!msg.contains("Rate or quota")&&!msg.contains("Payment")
                &&!msg.contains("Network disabled")&&!msg.equals("Stopped");
            if(fallback[kind]==null||!(missing||catalog))throw e;
            estimated=true;
            models.clear();
            for(String m:fallback[kind])models.add(m);
        }
        filterFree();
        if(models.isEmpty())throw new IOException("No supported models returned. Check access and start your model server.");
        models.sort(java.util.Comparator.comparingInt(m->Quota.free(kind,m)?0:Quota.paid(kind,m)?2:1));
        if(model.isEmpty())model=models.get(0);
        return names[kind]+" connected • "+model;
    }
    /** Keep the free promise: OpenRouter and Kilo show only $0 models;
     *  Requesty shows only its known free models; SambaNova and Z.ai show
     *  their known free models first when the list contains them; OVH drops
     *  its non-chat models so the anonymous lane stays a chat picker. */
    void filterFree(){
        if(kind==6){
            models.removeIf(m->!m.equals("openrouter/free")&&!m.endsWith(":free"));
            if(models.contains("openrouter/free")){models.remove("openrouter/free");models.add(0,"openrouter/free");}
        }else if(kind==11){
            models.removeIf(m->!m.endsWith(":free")&&!m.endsWith("-free")&&!m.endsWith("/free"));
            if(models.contains("kilo-auto/free")){models.remove("kilo-auto/free");models.add(0,"kilo-auto/free");}
        }else if(kind==12){
            java.util.ArrayList<String> free=new java.util.ArrayList<>();
            for(String want:fallback[kind])
                for(String m:models)if(m.equalsIgnoreCase(want)&&!free.contains(m))free.add(m);
            models.clear();models.addAll(free);
        }else if(kind==14){
            models.removeIf(m->{String low=m.toLowerCase(java.util.Locale.ROOT);
                return low.contains("whisper")||low.contains("bge")||low.contains("embedding")
                    ||low.contains("stable-diffusion")||low.contains("guard")||low.contains("tts");});
            java.util.ArrayList<String> first=new java.util.ArrayList<>();
            for(String want:fallback[kind])
                for(String m:models)if(m.equalsIgnoreCase(want)&&!first.contains(m))first.add(m);
            models.removeAll(first);models.addAll(0,first);
        }else if(kind==7||kind==10){
            java.util.ArrayList<String> free=new java.util.ArrayList<>();
            for(String want:fallback[kind])
                for(String m:models)if(m.equalsIgnoreCase(want)&&!free.contains(m))free.add(m);
            if(!free.isEmpty()){models.clear();models.addAll(free);}
        }
    }
    void fetch(Transport web)throws Exception{
        String page="";
        java.util.Set<String> seen=new java.util.HashSet<>();
        do{
            String path="/models"+(kind!=3?"":"?pageSize=100"+(page.isEmpty()?"":"&pageToken="+java.net.URLEncoder.encode(page,"UTF-8")));
            JSONObject response=new JSONObject(web.api(request(path,null)));
            JSONArray data=response.getJSONArray(kind==3?"models":"data");
            for(int i=0;i<data.length();i++){
                JSONObject item=data.getJSONObject(i);
                if(kind==3&&!item.optString("supportedGenerationMethods","").contains("generateContent"))continue;
                String name=item.optString(kind==3?"name":"id","").trim();
                if(kind==3){
                    if(!name.matches("models/[A-Za-z0-9._-]+"))continue;
                    name=name.substring(7);
                }
                if(!name.isEmpty()&&name.length()<251&&!models.contains(name))models.add(name);
            }
            page=kind==3?response.optString("nextPageToken",""):"";
        }while(!page.isEmpty()&&seen.add(page)&&seen.size()<50);
    }
    static JSONObject turn(String role,String text)throws JSONException{
        return new JSONObject().put("role",role).put("content",text);
    }
    String send(Transport web,String q,int[] stats)throws Exception{
        if(kind==2||model.isEmpty())throw new IOException("Select a running model server.");
        if(kind==3)return gemini(web,q,stats);
        JSONArray chat=new JSONArray();
        if(!previous.isEmpty())chat.put(turn("user",previous)).put(turn("assistant",answer));
        chat.put(turn("user",q));
        JSONObject req=new JSONObject().put("model",model).put("messages",chat).put("stream",false);
        JSONObject result=new JSONObject(web.api(request("/chat/completions",req)));
        JSONObject message=result.getJSONArray("choices").getJSONObject(0).getJSONObject("message");
        String text=message.optString("content","").trim();
        if(text.isEmpty())text=message.optString("reasoning_content","").trim();
        if(text.isEmpty())throw new IOException("No answer received.");
        JSONObject usage=result.optJSONObject("usage");
        if(usage!=null){
            stats[0]=usage.optInt("prompt_tokens");stats[1]=usage.optInt("completion_tokens");
            JSONObject detail=usage.optJSONObject("completion_tokens_details");
            if(detail!=null)stats[2]=detail.optInt("reasoning_tokens");
        }
        previous=q;answer=text;return text;
    }
    static JSONObject part(String role,String text)throws JSONException{
        return new JSONObject().put("role",role).put("parts",new JSONArray().put(new JSONObject().put("text",text)));
    }
    String gemini(Transport web,String q,int[] stats)throws Exception{
        JSONArray turns=new JSONArray();
        if(!previous.isEmpty())turns.put(part("user",previous)).put(part("model",answer));
        turns.put(part("user",q));
        JSONObject payload=new JSONObject().put("contents",turns);
        if(ground)payload.put("tools",new JSONArray().put(new JSONObject().put("google_search",new JSONObject())));
        JSONObject result=new JSONObject(web.api(request("/models/"+model+":generateContent",payload)));
        JSONObject candidate=result.getJSONArray("candidates").getJSONObject(0);
        JSONArray parts=candidate.getJSONObject("content").getJSONArray("parts");
        StringBuilder text=new StringBuilder();
        for(int i=0;i<parts.length();i++){
            JSONObject piece=parts.getJSONObject(i);
            if(!piece.optBoolean("thought"))text.append(piece.optString("text",""));
        }
        if(text.length()==0)throw new IOException("Gemini returned no text.");
        JSONObject u=result.optJSONObject("usageMetadata");
        if(u!=null){stats[0]=u.optInt("promptTokenCount");stats[1]=u.optInt("candidatesTokenCount");stats[2]=u.optInt("thoughtsTokenCount");}
        previous=q;answer=text.toString();suggestions="";
        JSONObject info=candidate.optJSONObject("groundingMetadata");
        if(info!=null){
            JSONObject entry=info.optJSONObject("searchEntryPoint");
            if(entry!=null)suggestions=entry.optString("renderedContent","");
            JSONArray sources=info.optJSONArray("groundingChunks");
            if(sources!=null)for(int i=0;i<sources.length();i++){
                JSONObject src=sources.getJSONObject(i).optJSONObject("web");
                if(src!=null&&src.optString("uri").startsWith("https://"))
                    text.append("\n\n").append(src.optString("title","Source")).append("\n").append(src.getString("uri"));
            }
        }else if(ground)text.append("\n\nNo Google Search sources returned.");
        return text.toString();
    }
}
