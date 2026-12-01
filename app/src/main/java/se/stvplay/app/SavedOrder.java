package se.stvplay.app;

import java.text.Collator;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.*;

/** Ordering for Min lista. Manual order is the persisted insertion order. */
final class SavedOrder {
    enum Mode {
        MANUAL("Manuell"), TITLE_ASC("A–Ö"), TITLE_DESC("Ö–A"),
        NEWEST("Nyast publicerat"), OLDEST("Äldst publicerat");
        final String label;
        Mode(String label){this.label=label;}
        static Mode read(String value){
            try{return valueOf(value);}catch(IllegalArgumentException|NullPointerException e){return TITLE_ASC;}
        }
    }
    static List<Program> sorted(Collection<Program> programs,Mode mode){
        List<Program> result=new ArrayList<>(programs);
        if(mode==Mode.MANUAL)return result;
        Collator collator=Collator.getInstance(new Locale("sv","SE"));
        Comparator<Program> title=(a,b)->collator.compare(a.title,b.title);
        if(mode==Mode.TITLE_ASC)result.sort(title);
        else if(mode==Mode.TITLE_DESC)result.sort(title.reversed());
        else result.sort((a,b)->{
            Instant x=date(a.published),y=date(b.published);
            if(x==null&&y==null)return title.compare(a,b);
            if(x==null)return 1;
            if(y==null)return -1;
            int cmp=mode==Mode.NEWEST?y.compareTo(x):x.compareTo(y);
            return cmp==0?title.compare(a,b):cmp;
        });
        return result;
    }
    private static Instant date(String value){
        if(value==null||value.isEmpty())return null;
        try{return OffsetDateTime.parse(value).toInstant();}catch(DateTimeParseException ignored){}
        try{return Instant.parse(value);}catch(DateTimeParseException ignored){}
        try{return LocalDate.parse(value).atStartOfDay(ZoneOffset.UTC).toInstant();}catch(DateTimeParseException ignored){}
        return null;
    }
    static int indexOf(List<Program> programs,String id){
        for(int i=0;i<programs.size();i++)if(programs.get(i).id.equals(id))return i;
        return -1;
    }
    static int move(List<Program> programs,int index,int delta){
        if(index<0||index>=programs.size()||(delta!=1&&delta!=-1))return index;
        int next=index+delta;
        if(next<0||next>=programs.size())return index;
        Collections.swap(programs,index,next);
        return next;
    }
    static LinkedHashMap<String,Program> reordered(Map<String,Program> existing,List<Program> order){
        LinkedHashMap<String,Program> result=new LinkedHashMap<>();
        for(Program p:order)if(existing.containsKey(p.id))result.put(p.id,existing.get(p.id));
        // Never lose saved programs, including those absent from an older snapshot.
        for(Program p:existing.values())if(!result.containsKey(p.id))result.put(p.id,p);
        return result;
    }
}
