package dev.odstudios.aether;

import org.json.*;
import java.util.*;

final class Archive {
    static JSONObject parse(String data)throws JSONException{
        JSONObject root=new JSONObject(data);
        if(root.optInt("aether")!=1)throw new JSONException("Unknown backup");
        JSONObject clean=new JSONObject();
        JSONObject values=root.getJSONObject("values");
        Iterator<String> keys=values.keys();
        while(keys.hasNext()){
            String k=keys.next();String value=values.getString(k);
            if(k.equals("name")&&value.trim().length()>0&&value.length()<=60)clean.put(k,value);
            if(k.equals("memory")&&value.length()<=4096)clean.put(k,value);
            if(k.startsWith("usage.")&&value.matches("[0-9]{1,16}(,[0-9]{1,16}){3}"))clean.put(k,value);
            if(k.matches("chat[.][a-f0-9-]{36}")){
                JSONObject chat=new JSONObject(value);
                JSONArray items=chat.getJSONArray("messages");
                if(items.length()==0||items.length()>5000)throw new JSONException("Invalid messages");
                for(int j=0;j<items.length();j++){
                    JSONArray row=items.getJSONArray(j);
                    row.getString(0);row.getString(1);
                }
                clean.put(k,chat.toString());
            }
        }
        return clean;
    }
    static boolean include(String k){
        return k.startsWith("chat.")||k.startsWith("usage.")||k.equals("name")||k.equals("memory");
    }
    static String export(Map<String,?> prefs)throws JSONException{
        JSONObject data=new JSONObject();
        for(String k:prefs.keySet())if(include(k))data.put(k,prefs.get(k));
        return new JSONObject().put("aether",1).put("values",data).toString();
    }
    static String markdown(JSONObject c){
        StringBuilder b=new StringBuilder("# ").append(c.optString("title","Aether")).append("\n\n");
        JSONArray items=c.optJSONArray("messages");
        for(int j=0;j<items.length();j++){
            JSONArray item=items.optJSONArray(j);
            b.append("## ").append(item.optString(0)).append("\n\n").append(item.optString(1)).append("\n\n");
        }
        return b.toString();
    }
}
