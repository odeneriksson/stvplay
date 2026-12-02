package se.stvplay.app;
import java.util.*;
import java.util.regex.Pattern;

public class CensorRulesTest {
    static int checks;
    static void check(boolean b,String name){if(!b)throw new AssertionError(name);checks++;}
    public static void main(String[] args){
        Pattern p=CensorRules.pattern("Pernilla Wahlgren\nBianca Ingrosso\nÅke\nA.B\nC++");
        check(CensorRules.matches(p,"PERNILLA WAHLGREN!"),"case insensitive");
        check(CensorRules.matches(p,"Pernilla\nWahlgren"),"newline");
        check(CensorRules.matches(p,"Pernilla\u00a0Wahlgren"),"nbsp");
        check(!CensorRules.matches(p,"Pernilla Wahlgrens"),"no suffix");
        check(!CensorRules.matches(p,"PernillaX Wahlgren"),"literal phrase");
        check(!CensorRules.matches(p,"KrÅke"),"Unicode boundary");
        check(CensorRules.matches(p,"(åke)"),"Swedish case");
        check(CensorRules.matches(p,"A\u030ake"),"Unicode normalization");
        check(CensorRules.matches(p,"A.B"),"literal dot");
        check(!CensorRules.matches(p,"AxB"),"not a regex");
        check(CensorRules.matches(p,"C++"),"literal plus");
        check(CensorRules.pattern(" \n ")==null,"empty");
        check(CensorRules.lines("Åke\n åke \nBengt").equals(Arrays.asList("Åke","Bengt")),"deduplication");
        check(CensorRules.timestamp("01:02:03.456")==3723456,"hour timestamp");
        check(CensorRules.timestamp("02:03.456")==123456,"minute timestamp");
        String vtt="\uFEFFWEBVTT\r\n\r\nNOTE not a cue\r\nPernilla Wahlgren\r\n\r\n1\r\n00:01.000 --> 00:02.500 align:start\r\n<c.foo>Pernilla</c>\r\nWahlgren\r\n\r\n00:02.900 --> 00:04.000\r\nBianca&nbsp;Ingrosso\r\n\r\n00:08.000 --> 00:09.000\r\nA.B\r\n\r\n00:10.000 --> 00:11.000\r\nAnnat program\r\n\r\n00:20.000 --> 00:19.000\r\nÅke\r\n";
        List<CensorRules.Cue> cues=CensorRules.parseVtt(vtt);
        check(cues.size()==4,"parse real cues only");
        check(CensorRules.matches(p,cues.get(0).text),"markup and linebreak");
        check(CensorRules.matches(p,cues.get(1).text),"entity decoding");
        check(CensorRules.parseVtt("#EXTM3U").isEmpty(),"reject manifest");
        check(CensorRules.parseVtt("WEBVTT\nX-TIMESTAMP-MAP=LOCAL:00:00:00.000,MPEGTS:900000\n\n00:00.000 --> 00:01.000\nÅke").isEmpty(),"reject shifted timeline");
        List<CensorRules.Interval> intervals=CensorRules.intervals(cues,p,250);
        check(intervals.size()==2,"merge overlapping margins");
        check(intervals.get(0).start==750&&intervals.get(0).end==4250,"merged start/end");
        check(CensorRules.at(intervals,749)==null,"before interval");
        check(CensorRules.at(intervals,750)==intervals.get(0),"at start");
        check(CensorRules.at(intervals,4249)==intervals.get(0),"before end");
        check(CensorRules.at(intervals,4250)==null,"at end restores");
        check(CensorRules.at(intervals,8000)==intervals.get(1),"seek forward");
        check(CensorRules.at(intervals,1000)==intervals.get(0),"seek backward");
        check(CensorRules.intervals(Collections.singletonList(new CensorRules.Cue(50,100,"Åke")),p,250).get(0).start==0,"clamp start");
        List<String> imported=CensorRules.importUblock("! comments\nexpressen.se##article:has-text(/Pernilla\\s+Wahlgren|Bianca Ingrosso/i)\nexpressen.se##article:has-text(\"Åke\")\nexpressen.se#@#article:has-text(Undantag)\n||example.com^\nexpressen.se##.ad\nexpressen.se##article:has-text(/.*/i)\n");
        check(imported.equals(Arrays.asList("Pernilla Wahlgren","Bianca Ingrosso","Åke")),"safe uBO subset");
        check(CensorRules.importUblock("example.se##a:has-text(/(?:Åke|Bengt)/i)").equals(Arrays.asList("Åke","Bengt")),"grouped uBO alternatives");
        check(CensorRules.Mode.read("UNKNOWN")==CensorRules.Mode.MUTE,"mode fallback");
        check(CensorRules.Mode.labels().length==5,"all sound modes");
        check(CensorRules.intervals(cues,null,250).isEmpty(),"empty filter no mute");
        System.out.println(checks+" censurtester OK");
    }
}
