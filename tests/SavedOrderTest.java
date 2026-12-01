package se.stvplay.app;
import java.util.*;

public class SavedOrderTest {
    private static Program p(String id,String title,String date){Program p=new Program();p.id=id;p.title=title;p.published=date;return p;}
    private static String ids(Collection<Program> list){StringBuilder s=new StringBuilder();for(Program p:list)s.append(p.id);return s.toString();}
    public static void main(String[] args){
        Program a=p("a","Apa","2026-01-01T10:00:00+02:00"),z=p("z","Zebra","2026-01-01T09:00:00Z"),aa=p("b","Åsna",""),ae=p("c","Älg","2025-01-01"),oe=p("d","Örn","invalid");
        List<Program> initial=Arrays.asList(oe,aa,z,a,ae);
        assert ids(SavedOrder.sorted(initial,SavedOrder.Mode.MANUAL)).equals("dbzac");
        assert ids(SavedOrder.sorted(initial,SavedOrder.Mode.TITLE_ASC)).equals("azbcd");
        assert ids(SavedOrder.sorted(initial,SavedOrder.Mode.TITLE_DESC)).equals("dcbza");
        assert ids(SavedOrder.sorted(initial,SavedOrder.Mode.NEWEST)).equals("zacbd");
        assert ids(SavedOrder.sorted(initial,SavedOrder.Mode.OLDEST)).equals("cazbd");
        assert ids(initial).equals("dbzac");
        List<Program> moved=SavedOrder.sorted(initial,SavedOrder.Mode.TITLE_ASC);
        int index=SavedOrder.indexOf(moved,"b");assert index==2;
        index=SavedOrder.move(moved,index,-1);assert index==1&&ids(moved).equals("abzcd");
        index=SavedOrder.move(moved,index,1);assert index==2&&ids(moved).equals("azbcd");
        assert SavedOrder.move(moved,0,-1)==0&&ids(moved).equals("azbcd");
        assert SavedOrder.move(moved,4,1)==4&&ids(moved).equals("azbcd");
        assert SavedOrder.indexOf(moved,"missing")==-1;
        assert SavedOrder.Mode.read("unknown")==SavedOrder.Mode.TITLE_ASC;
        LinkedHashMap<String,Program> saved=new LinkedHashMap<>();for(Program p:initial)saved.put(p.id,p);
        Program removed=p("x","X",""),stale=p("b","Old title","");
        Map<String,Program> updated=SavedOrder.reordered(saved,Arrays.asList(stale,removed,a));
        assert ids(updated.values()).equals("badzc");
        assert updated.get("b")==aa&&!updated.containsKey("x");
        assert ids(saved.values()).equals("dbzac");
        System.out.println("16 sorterings- och flyttester OK");
    }
}
