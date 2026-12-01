package se.stvplay.app;

import org.json.*;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

final class SvtApi {
    static final String BASE="https://www.svtplay.se";
    static final String GRAPH="https://api.svt.se/contento/graphql";
    static final String VIDEO="https://api.svt.se/videoplayer-api/video/";
    private static String enc(String s) throws Exception { return URLEncoder.encode(s,"UTF-8"); }
    static String fetch(String url) throws Exception {
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
        c.setConnectTimeout(12000); c.setReadTimeout(18000); c.setRequestProperty("User-Agent","stvplay/0.1 (unofficial Android client)");
        try {
            int code=c.getResponseCode(); if(code!=200) throw new IOException("HTTP "+code);
            try(InputStream in=c.getInputStream(); ByteArrayOutputStream out=new ByteArrayOutputStream()) {
                byte[] buf=new byte[8192]; int n; while((n=in.read(buf))!=-1) { out.write(buf,0,n); if(out.size()>16000000) throw new IOException("För stort svar"); }
                return new String(out.toByteArray(),StandardCharsets.UTF_8);
            }
        } finally { c.disconnect(); }
    }
    static JSONObject obj(JSONObject j,String key) { JSONObject a=j.optJSONObject(key); return a==null?new JSONObject():a; }
    static JSONArray arr(JSONObject j,String key) { JSONArray a=j.optJSONArray(key); return a==null?new JSONArray():a; }
    static String str(JSONObject j,String key) { return j.isNull(key)?"":j.optString(key,""); }
    static String first(String... s) { for(String x:s) if(x!=null&&!x.isEmpty()) return x; return ""; }
    static String text(String s) { return Jsoup.parse(s).text(); }
    static String path(String s) {
        try { URI u=URI.create(s.startsWith("/")?BASE+s:s); if(!"https".equals(u.getScheme())||!Arrays.asList("www.svtplay.se","svtplay.se").contains(u.getHost())) return ""; return u.getPath(); } catch(Exception e){return "";}
    }
    private static JSONObject graph(String query) throws Exception { return data(fetch(GRAPH+"?query="+enc(query))); }
    private static JSONObject persisted(String op,String hash,JSONObject variables) throws Exception {
        JSONObject ext=new JSONObject().put("persistedQuery",new JSONObject().put("version",1).put("sha256Hash",hash));
        return data(fetch(GRAPH+"?operationName="+enc(op)+"&variables="+enc(variables.toString())+"&extensions="+enc(ext.toString())));
    }
    private static JSONObject data(String raw) throws Exception {
        JSONObject j=new JSONObject(raw); JSONObject d=j.optJSONObject("data"); if(d==null) throw new IOException("SVT:s katalog-API: "+j.optString("errors","saknar data")); return d;
    }
    // Public web-client selections; persisted identifiers are isolated here because SVT may change them.
    List<Program> listing(String section) throws Exception {
        Exception failure=null;
        try {
            JSONObject d=persisted("GridPage","1e2d15ff7ffa578d33ebf1287d3f7af7fd47125552b564e96fd277a744345a69",new JSONObject().put("selectionId",section));
            List<Program> r=teasers(arr(obj(d,"selectionById"),"items")); if(!r.isEmpty()) return r;
        } catch(Exception e){failure=e;}
        try {
            JSONObject d=graph("{selectionById(id:"+JSONObject.quote(section)+"){items{... on Teaser{heading description item{__typename ... on Episode{videoSvtId name} ... on Single{videoSvtId name}}}}}}");
            List<Program> r=teasers(arr(obj(d,"selectionById"),"items")); if(!r.isEmpty()) return r;
        } catch(Exception e){failure=e;}
        // Never silently substitute homepage recommendations for a chronological or expiring list.
        throw new IOException("Kunde inte läsa SVT:s lista "+section, failure);
    }
    List<Program> search(String q) throws Exception {
        try {
            JSONObject d=persisted("SearchPage","f097c31299aa9b4ecdc4aaaf98a14444efda5dfbbc8cdaaeb7c3be37ae2b036a",new JSONObject().put("query",q));
            JSONObject page=d.optJSONObject("searchPage"); if(page==null) throw new IOException("Sökdata saknas");
            JSONArray hits=arr(obj(page,"flat"),"hits"); ArrayList<Program> r=new ArrayList<>();
            for(int i=0;i<hits.length();i++){JSONObject h=hits.optJSONObject(i); if(h!=null){Program p=teaser(obj(h,"teaser"));if(p!=null)r.add(p);}}
            return dedup(r);
        } catch(Exception e) {
            // Public search page fallback: use actual linked programme URLs, not guessed IDs.
            List<Program> fallback=webLinks(BASE+"/sok?q="+enc(q));
            fallback.removeIf(p->!p.matches(q)); if(fallback.isEmpty())throw new IOException("SVT:s sök-API kunde inte läsas",e);return fallback;
        }
    }
    List<Program> all() throws Exception {
        try {
            JSONObject d=persisted("ProgramsListing","17252e11da632f5c0d1b924b32be9191f6854723a0f50fb2adb35f72bb670efa",new JSONObject());
            JSONArray groups=arr(obj(d,"programAtillO"),"selections"); ArrayList<Program> out=new ArrayList<>();
            for(int i=0;i<groups.length();i++){JSONObject g=groups.optJSONObject(i);if(g!=null)out.addAll(teasers(arr(g,"items")));}
            if(!out.isEmpty())return dedup(out);
        } catch(Exception ignored){}
        List<Program> p=webLinks(BASE+"/program"); if(p.isEmpty())throw new IOException("A–Ö kunde inte läsas"); return p;
    }
    List<Program> genres() throws Exception {
        JSONObject d=persisted("MainGenres","65b3d9bccd1adf175d2ad6b1aaa482bb36f382f7bad6c555750f33322bc2b489",new JSONObject());
        JSONArray a=arr(obj(d,"genresInMain"),"genres"); List<Program> out=new ArrayList<>();
        for(int i=0;i<a.length();i++){JSONObject j=a.optJSONObject(i);if(j==null)continue;Program p=new Program();p.title=str(j,"name");p.category=p.title;p.id="genre:"+str(j,"id");p.collection=true;if(!p.title.isEmpty())out.add(p);}return out;
    }
    List<Program> genre(Program genre) throws Exception {
        String id=genre.id.substring(6);JSONObject d=persisted("CategoryPageQuery","00be06320342614f4b186e9c7710c29a7fc235a1936bde08a6ab0f427131bfaf",new JSONObject().put("id",id).put("tab","all"));
        JSONArray tabs=arr(obj(d,"categoryPage"),"lazyLoadedTabs");List<Program> out=new ArrayList<>();
        for(int i=0;i<tabs.length();i++){JSONObject t=tabs.optJSONObject(i);if(t==null||!str(t,"id").equals("program-ao-"+id))continue;JSONArray s=arr(t,"selections");for(int k=0;k<s.length();k++){JSONObject x=s.optJSONObject(k);if(x!=null)out.addAll(teasers(arr(x,"items")));}}
        for(Program p:out)p.category=genre.title;return dedup(out);
    }
    List<Program> episodes(Program parent) throws Exception {
        String slug=parent.path.replaceFirst("^/","");if(!slug.matches("[a-zA-Z0-9_-]+"))throw new IOException("Okänd serieadress");
        // The listablesBySlug query is independent of the web client's persisted query hashes.
        String prefix="{listablesBySlug(slugs:["+JSONObject.quote(slug)+"]){name associatedContent(include:[productionPeriod,season]){name items{item{... on Episode{videoSvtId";
        JSONObject d;try{d=graph(prefix+" name}}}}}}");}catch(Exception e){d=graph(prefix+"}}}}}}");}
        JSONArray list=arr(d,"listablesBySlug");if(list.length()==0)throw new IOException("Serien saknas hos SVT");
        JSONArray seasons=arr(list.getJSONObject(0),"associatedContent");List<Program> out=new ArrayList<>();
        for(int i=0;i<seasons.length();i++){JSONObject s=seasons.optJSONObject(i);if(s==null)continue;JSONArray items=arr(s,"items");for(int k=0;k<items.length();k++){
            JSONObject t=items.optJSONObject(k);if(t==null)continue;JSONObject v=obj(t,"item");String id=str(v,"videoSvtId");if(id.isEmpty())continue;Program p=new Program();p.videoId=id;p.id="video:"+id;p.series=parent.title;p.seriesKey=parent.family();p.category=parent.category;p.title=first(str(v,"name"),str(s,"name")+" · Avsnitt "+(k+1));out.add(p);
        }}return dedup(out);
    }
    List<Program> channels(){List<Program> r=new ArrayList<>();String[][] c={{"SVT1","ch-svt1","svt1"},{"SVT2","ch-svt2","svt2"},{"SVT Barn","ch-barnkanalen","svtbarn"},{"Kunskapskanalen","ch-kunskapskanalen","kunskapskanalen"},{"SVT24","ch-svt24","svt24"}};for(String[] a:c){Program p=new Program();p.title=a[0];p.videoId=a[1];p.id="video:"+a[1];p.path="/kanaler/"+a[2];p.live=true;p.category="Direkt";r.add(p);}return r;}
    static List<Program> dedup(List<Program> a){LinkedHashMap<String,Program> m=new LinkedHashMap<>();for(Program p:a)m.putIfAbsent(p.id,p);return new ArrayList<>(m.values());}
    static List<Program> teasers(JSONArray a){List<Program> out=new ArrayList<>();for(int i=0;i<a.length();i++){JSONObject t=a.optJSONObject(i);if(t!=null){Program p=teaser(t);if(p!=null)out.add(p);}}return dedup(out);}
    static Program teaser(JSONObject t){JSONObject v=obj(t,"item");String type=str(v,"__typename");Program p=new Program();p.path=path(str(obj(v,"urls"),"svtplay"));p.videoId=str(v,"videoSvtId");p.collection=type.equals("TvShow")||type.equals("TvSeries")||type.equals("KidsTvShow");if(p.path.isEmpty()&&p.videoId.isEmpty())return null;
        p.title=text(first(str(t,"heading"),str(v,"name")));if(p.title.isEmpty())return null;p.description=text(str(t,"description"));JSONObject parent=obj(v,"parent");p.series=text(str(parent,"name"));String pp=path(str(obj(parent,"urls"),"svtplay"));p.seriesKey=pp.isEmpty()?(p.series.isEmpty()?"":Program.normalize(p.series)):pp;
        if(p.collection)p.seriesKey=Program.normalize(p.title);else if(!p.series.isEmpty())p.seriesKey=Program.normalize(p.series);p.id=first(p.videoId.isEmpty()?"":"video:"+p.videoId,p.path);p.duration=v.optInt("duration");p.category=first(str(v,"genre"),str(t,"genre"));p.published=first(str(v,"validFrom"),str(v,"publishedAt"));p.expires=first(str(v,"validTo"),str(v,"validUntil"));return p;
    }
    private List<Program> webLinks(String url)throws Exception{
        org.jsoup.nodes.Document doc=Jsoup.parse(fetch(url),BASE);List<Program> out=new ArrayList<>();
        for(Element a:doc.select("a[href]")){String pth=path(a.absUrl("href"));if(pth.isEmpty())continue;boolean video=pth.startsWith("/video/");boolean series=pth.matches("/[a-z0-9-]+")&&!Arrays.asList("/program","/sok","/kanaler","/kategorier","/kontakt","/hjalp","/start","/om-svt-play").contains(pth);if(!video&&!series)continue;
            String title=first(a.attr("aria-label"),a.select("h2,h3").text(),a.text(),a.select("img[alt]").attr("alt"));if(title.length()<3||title.length()>200)continue;Program p=new Program();p.id=pth;p.path=pth;p.title=title;p.collection=series;p.seriesKey=series?Program.normalize(title):"";out.add(p);}
        return dedup(out);
    }
    JSONObject metadata(Program p)throws Exception{
        if(p.videoId.isEmpty())p.videoId=resolve(p.path);
        if(!p.videoId.matches("[a-zA-Z0-9_-]+"))throw new IOException("Ogiltigt video-ID");
        JSONObject j=new JSONObject(fetch(VIDEO+enc(p.videoId)));JSONObject rights=obj(j,"rights");p.published=first(str(rights,"validFrom"),p.published);p.expires=first(str(rights,"validTo"),str(rights,"validUntil"),p.expires);p.duration=j.optInt("materialLength",j.optInt("contentDuration",p.duration));p.series=first(str(j,"programTitle"),p.series);p.title=first(str(j,"episodeTitle"),str(j,"title"),p.title);return j;
    }
    private String resolve(String path)throws Exception{
        if(path.isEmpty())throw new IOException("Programmet saknar adress");
        String html=fetch(BASE+path);java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?:window\\.)?URQL_DATA\\s*=\\s*").matcher(html);
        if(m.find()){try{JSONObject j=new JSONObject(new JSONTokener(html.substring(m.end())).nextValue().toString());Iterator<String> it=j.keys();while(it.hasNext()){JSONObject c=j.optJSONObject(it.next());if(c==null)continue;Object raw=c.opt("data");JSONObject d=raw instanceof JSONObject?(JSONObject)raw:raw instanceof String?new JSONObject((String)raw):new JSONObject();String id=str(obj(obj(d,"detailsPageByPath"),"smartStart"),"videoSvtId");if(!id.isEmpty())return id;}}catch(Exception ignored){}}
        try{JSONObject d=persisted("DetailsPageQuery","5be42eb4028ed8f2680ce2302f6887df3fed2dcb6f61ac091ff5a37a3d0bf477",new JSONObject().put("path",path));String id=str(obj(obj(d,"detailsPageByPath"),"video"),"svtId");if(!id.isEmpty())return id;}catch(Exception ignored){}
        throw new IOException("SVT:s video-ID kunde inte läsas");
    }
}
