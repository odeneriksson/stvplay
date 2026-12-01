package se.stvplay.app;
import java.util.*;
public class ProgramTest {
 public static void main(String[] args){Program p=new Program();p.id="video:abc";p.title="Havets hemligheter";p.description="Forskning om Östersjön";p.series="Vetenskapens värld";p.category="Dokumentär";
 assert p.matches("HAVETS östersjön");assert !p.matches("sport");assert p.matches("");assert p.blocked(Set.of(),Set.of(),Set.of("dokumentär"));assert p.blocked(Set.of(),Set.of("vetenskapens värld"),Set.of());assert p.blocked(Set.of("video:abc"),Set.of(),Set.of());assert !p.blocked(Set.of(),Set.of(),Set.of("sport"));System.out.println("7 filtertester OK");}
}
