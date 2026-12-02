package se.stvplay.app;
import android.content.*;
import org.json.*;
import java.util.*;
final class Store {
    final SharedPreferences prefs;
    final Set<String> seen,hidden,families,words;
    final LinkedHashMap<String,Program> saved=new LinkedHashMap<>(), history=new LinkedHashMap<>(), suppressed=new LinkedHashMap<>();
    Store(Context c){prefs=c.getSharedPreferences("stvplay",Context.MODE_PRIVATE);seen=set("seen");hidden=set("hidden");families=set("families");words=set("words");load("saved",saved);load("history",history);load("suppressed",suppressed);}
    static final int[] PLAYER_HIDE_MS={100,200,300,400,500,2000,3000,5000,10000,15000,30000,60000,0};
    int playerHideMs(){
        // Preserve the saved seconds-based timeout from 0.1.5-alpha.
        int ms=prefs.getInt("playerHideMs",prefs.getInt("playerHideSeconds",5)*1000);
        for(int value:PLAYER_HIDE_MS)if(ms==value)return ms;
        return 5000;
    }
    void setPlayerHideMs(int ms){prefs.edit().putInt("playerHideMs",ms).apply();}
    VideoQuality.Mode videoQuality(){return VideoQuality.Mode.read(prefs.getString("videoQuality","AUTO"));}
    void setVideoQuality(VideoQuality.Mode mode){prefs.edit().putString("videoQuality",mode.name()).apply();}
    boolean playbackInfo(){return prefs.getBoolean("playbackInfo",false);}
    void setPlaybackInfo(boolean enabled){prefs.edit().putBoolean("playbackInfo",enabled).apply();}
    boolean censorEnabled(){return prefs.getBoolean("censorEnabled",false);}
    void setCensorEnabled(boolean value){prefs.edit().putBoolean("censorEnabled",value).apply();}
    CensorRules.Mode censorMode(){return CensorRules.Mode.read(prefs.getString("censorMode","MUTE"));}
    void setCensorMode(CensorRules.Mode mode){prefs.edit().putString("censorMode",mode.name()).apply();}
    String censorWords(){return prefs.getString("censorWords",CensorRules.DEFAULT_WORDS);}
    void setCensorWords(String value){prefs.edit().putString("censorWords",String.join("\n",CensorRules.lines(value))).apply();}
    String censorReplacements(){return prefs.getString("censorReplacements",CensorRules.DEFAULT_REPLACEMENTS);}
    void setCensorReplacements(String value){prefs.edit().putString("censorReplacements",String.join("\n",CensorRules.lines(value))).apply();}
    int censorPadding(){return prefs.getInt("censorPadding",250);}
    void setCensorPadding(int value){prefs.edit().putInt("censorPadding",value).apply();}
    private String day(){return new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.ROOT).format(new Date());}
    long censorToday(){return day().equals(prefs.getString("censorDay",""))?prefs.getLong("censorToday",0):0;}
    long censorTotal(){return prefs.getLong("censorTotal",0);}
    void countCensor(){prefs.edit().putString("censorDay",day()).putLong("censorToday",censorToday()+1).putLong("censorTotal",censorTotal()+1).apply();}
    int subtitleMode(){return Math.max(0,Math.min(2,prefs.getInt("subtitleMode",2)));}
    void setSubtitleMode(int mode){prefs.edit().putInt("subtitleMode",mode).apply();}
    int subtitleSize(){return Math.max(0,Math.min(3,prefs.getInt("subtitleSize",1)));}
    void setSubtitleSize(int size){prefs.edit().putInt("subtitleSize",size).apply();}
    int subtitleColor(){return Math.max(0,Math.min(1,prefs.getInt("subtitleColor",0)));}
    void setSubtitleColor(int color){prefs.edit().putInt("subtitleColor",color).apply();}
    int subtitleBackground(){return Math.max(0,Math.min(2,prefs.getInt("subtitleBackground",1)));}
    void setSubtitleBackground(int value){prefs.edit().putInt("subtitleBackground",value).apply();}
    int subtitlePosition(){return Math.max(0,Math.min(2,prefs.getInt("subtitlePosition",0)));}
    void setSubtitlePosition(int value){prefs.edit().putInt("subtitlePosition",value).apply();}
    Set<String> set(String key){return new HashSet<>(prefs.getStringSet(key,Collections.emptySet()));}
    boolean blocked(Program p){return p.blocked(hidden,families,words);}
    void toggle(Set<String>s,String x){if(!s.remove(x))s.add(x);}
    void toggleSaved(Program p){if(saved.remove(p.id)==null)saved.put(p.id,p);save();}
    SavedOrder.Mode savedSort(){return SavedOrder.Mode.read(prefs.getString("savedSort","TITLE_ASC"));}
    void setSavedSort(SavedOrder.Mode mode){prefs.edit().putString("savedSort",mode.name()).apply();}
    void saveManualOrder(List<Program> order){
        LinkedHashMap<String,Program> updated=SavedOrder.reordered(saved,order);
        saved.clear();saved.putAll(updated);
        prefs.edit().putString("saved",pack(saved)).putString("savedSort",SavedOrder.Mode.MANUAL.name()).apply();
    }
    void toggleSeen(Program p){toggle(seen,p.id);if(seen.contains(p.id))history.put(p.id,p);else history.remove(p.id);save();}
    void hide(Program p,boolean family){if(family)families.add(p.family());else hidden.add(p.id);suppressed.put(p.id,p);save();}
    void restore(Program p){hidden.remove(p.id);families.remove(p.family());suppressed.remove(p.id);save();}
    void save(){prefs.edit().putStringSet("seen",new HashSet<>(seen)).putStringSet("hidden",new HashSet<>(hidden)).putStringSet("families",new HashSet<>(families)).putStringSet("words",new HashSet<>(words)).putString("saved",pack(saved)).putString("history",pack(history)).putString("suppressed",pack(suppressed)).apply();}
    static String pack(Map<String,Program> m){JSONArray a=new JSONArray();for(Program p:m.values())try{a.put(new JSONObject().put("id",p.id).put("title",p.title).put("description",p.description).put("series",p.series).put("seriesKey",p.seriesKey).put("category",p.category).put("path",p.path).put("videoId",p.videoId).put("published",p.published).put("expires",p.expires).put("duration",p.duration).put("collection",p.collection).put("live",p.live));}catch(JSONException ignored){}return a.toString();}
    static Program unpack(JSONObject j){Program p=new Program();p.id=j.optString("id");p.title=j.optString("title");p.description=j.optString("description");p.series=j.optString("series");p.seriesKey=j.optString("seriesKey");p.category=j.optString("category");p.path=j.optString("path");p.videoId=j.optString("videoId");p.published=j.optString("published");p.expires=j.optString("expires");p.duration=j.optInt("duration");p.collection=j.optBoolean("collection");p.live=j.optBoolean("live");return p;}
    void load(String key,Map<String,Program> m){try{JSONArray a=new JSONArray(prefs.getString(key,"[]"));for(int i=0;i<a.length();i++){Program p=unpack(a.getJSONObject(i));m.put(p.id,p);}}catch(Exception ignored){}}
    void cache(String key,List<Program> list){LinkedHashMap<String,Program> m=new LinkedHashMap<>();for(Program p:list)m.put(p.id,p);prefs.edit().putString("cache_"+key,pack(m)).apply();}
    List<Program> cache(String key){LinkedHashMap<String,Program> m=new LinkedHashMap<>();load("cache_"+key,m);return new ArrayList<>(m.values());}
}
