package se.stvplay.app;

import java.util.*;
import java.util.regex.*;
import java.text.Normalizer;

/** Pure Java rules and WebVTT timing. No executable expressions from imported files. */
final class CensorRules {
    enum Mode {
        MUTE("Public service – tystnad"), BEEP("Censurpip"), SWEAR("Svordomsroulette"),
        FARM("Ladugården"), RANDOM("Fullständig urspårning");
        final String label; Mode(String label){this.label=label;}
        static Mode read(String s){try{return valueOf(s);}catch(Exception e){return MUTE;}}
        static String[] labels(){return Arrays.stream(values()).map(m->m.label).toArray(String[]::new);}
    }
    static final String DEFAULT_WORDS="Pernilla Wahlgren\nBianca Ingrosso\nWahlgrens värld\nJoakim Lundell\nJonna Lundell\nJan Emanuel\nGunilla Persson\nErika Persson";
    static final String DEFAULT_REPLACEMENTS="Satan\nHelvete\nFitta\nKuken\nFan också\nJävlar";
    static List<String> lines(String s){
        LinkedHashMap<String,String> unique=new LinkedHashMap<>();
        for(String line:s.split("[\\r\\n]+")){
            String v=normalize(line);if(v.isEmpty()||v.length()>200)continue;
            unique.putIfAbsent(v.toLowerCase(Locale.ROOT),v);if(unique.size()>=500)break;
        }return new ArrayList<>(unique.values());
    }
    static String normalize(String s){return Normalizer.normalize(s,Normalizer.Form.NFC).replaceAll("[\\s\\p{Z}]+"," ").trim();}
    static Pattern pattern(String rules){
        List<String> words=lines(rules);if(words.isEmpty())return null;
        words.sort((a,b)->Integer.compare(b.length(),a.length()));
        List<String> escaped=new ArrayList<>();for(String word:words)escaped.add(Pattern.quote(word));
        return Pattern.compile("(?<![\\p{L}\\p{N}\\p{M}])(?:"+String.join("|",escaped)+")(?![\\p{L}\\p{N}\\p{M}])",Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE);
    }
    static boolean matches(Pattern p,String s){return p!=null&&p.matcher(normalize(s)).find();}
    static String cleanCue(String s){return s.replaceAll("<[^>]*>","").replace("&nbsp;"," ").replace("&lrm;","").replace("&rlm;","").replace("&lt;","<").replace("&gt;",">").replace("&amp;","&");}
    private static final String STAMP="(?:[0-9]{2,}:)?[0-9]{2}:[0-9]{2}\\.[0-9]{3}";
    private static final Pattern TIMING=Pattern.compile("^\\s*("+STAMP+")\\s+-->\\s+("+STAMP+")(?:\\s.*)?$");
    static long timestamp(String s){
        String[] parts=s.split(":");int n=parts.length;
        long hours=n==3?Long.parseLong(parts[0]):0,minutes=Long.parseLong(parts[n-2]);
        String[] sec=parts[n-1].split("\\.");long seconds=Long.parseLong(sec[0]);
        if(minutes>59||seconds>59||hours>10000)throw new IllegalArgumentException("Tidskod");
        return ((hours*60+minutes)*60+seconds)*1000+Long.parseLong(sec[1]);
    }
    static final class Cue {
        final long start,end;final String text;
        Cue(long start,long end,String text){this.start=start;this.end=end;this.text=text;}
    }
    static List<Cue> parseVtt(String vtt){
        String s=vtt.replace("\uFEFF","").replace("\r\n","\n").replace('\r','\n');
        if(!s.startsWith("WEBVTT")||s.contains("X-TIMESTAMP-MAP"))return Collections.emptyList();
        List<Cue> cues=new ArrayList<>();
        for(String block:s.split("\\n[ \\t]*\\n")){
            String[] rows=block.split("\\n");if(rows.length<2||rows[0].startsWith("NOTE")||rows[0].equals("STYLE")||rows[0].equals("REGION")||rows[0].startsWith("WEBVTT"))continue;
            int i=rows[0].contains("-->")?0:1;Matcher m=TIMING.matcher(rows[i]);if(!m.matches())continue;
            try{long start=timestamp(m.group(1)),end=timestamp(m.group(2));if(end<=start)continue;
                StringBuilder body=new StringBuilder();for(int j=i+1;j<rows.length;j++)body.append(rows[j]).append(' ');
                cues.add(new Cue(start,end,cleanCue(body.toString())));
            }catch(RuntimeException ignored){}
        }return cues;
    }
    static final class Interval {
        final long start,end;Interval(long start,long end){this.start=start;this.end=end;}
    }
    static List<Interval> intervals(List<Cue> cues,Pattern rule,int padding){
        List<Interval> hits=new ArrayList<>();for(Cue c:cues)if(matches(rule,c.text))hits.add(new Interval(Math.max(0,c.start-padding),c.end+padding));
        hits.sort(Comparator.comparingLong(i->i.start));List<Interval> merged=new ArrayList<>();
        for(Interval i:hits){int n=merged.size();if(n>0&&i.start<=merged.get(n-1).end){Interval last=merged.get(n-1);merged.set(n-1,new Interval(last.start,Math.max(last.end,i.end)));}else merged.add(i);}return merged;
    }
    static Interval at(List<Interval> list,long ms){int low=0,high=list.size()-1;while(low<=high){int mid=(low+high)>>>1;Interval i=list.get(mid);if(ms<i.start)high=mid-1;else if(ms>=i.end)low=mid+1;else return i;}return null;}
    /** uBO cosmetic text filters, literal alternatives only; never execute CSS/regex/JS. */
    static List<String> importUblock(String input){
        List<String> out=new ArrayList<>();
        Pattern syntax=Pattern.compile(":(?:has-text|contains)\\(\\s*(/(?:\\\\.|[^/\\n])+/[iu]*|\"[^\"\\n]*\"|'[^'\\n]*'|[^)\\n]*)\\s*\\)");
        for(String line:input.split("\\r?\\n")){
            if(line.trim().startsWith("!")||line.contains("#@#")||!line.contains("##"))continue;
            Matcher m=syntax.matcher(line);while(m.find()){
                String value=m.group(1).trim();
                if(value.startsWith("/")){
                    int last=value.lastIndexOf('/');if(last<=0||!value.substring(last+1).matches("[iu]*"))continue;
                    String body=value.substring(1,last).replace("\\s+"," ").replace("\\s"," ");
                    if(body.startsWith("(?:")&&body.endsWith(")"))body=body.substring(3,body.length()-1);
                    else if(body.startsWith("(")&&body.endsWith(")"))body=body.substring(1,body.length()-1);
                    for(String part:body.split("\\|"))if(part.matches("[\\p{L}\\p{M}\\p{N} .,'’&-]+")&&!part.contains("."))out.add(part);
                }else{if(value.length()>=2&&((value.startsWith("\"")&&value.endsWith("\""))||(value.startsWith("'")&&value.endsWith("'"))))value=value.substring(1,value.length()-1);
                    if(!value.isEmpty()&&!value.contains("\\"))out.add(value);}
            }
        }return lines(String.join("\n",out));
    }
    private CensorRules(){}
}
