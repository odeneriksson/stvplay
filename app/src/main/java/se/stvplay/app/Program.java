package se.stvplay.app;

import java.util.Locale;
import java.util.Set;

final class Program {
    String id="", title="", description="", series="", seriesKey="", category="", path="", videoId="", published="", expires="";
    int duration;
    boolean collection, live;
    String family() { return seriesKey.isEmpty() ? (series.isEmpty() ? id : normalize(series)) : seriesKey; }
    String searchable() { return normalize(title+" "+description+" "+series+" "+category); }
    static String normalize(String s) { return s.toLowerCase(Locale.ROOT).trim(); }
    boolean matches(String query) {
        for (String token : normalize(query).split("\\s+")) if (!searchable().contains(token)) return false;
        return true;
    }
    boolean blocked(Set<String> ids, Set<String> families, Set<String> words) {
        if (ids.contains(id) || families.contains(family())) return true;
        for(String word: words) if(!word.isEmpty() && searchable().contains(normalize(word))) return true;
        return false;
    }
}
