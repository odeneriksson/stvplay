package se.stvplay.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.widget.Toast;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

final class CensorSettings {
    static final int IMPORT_REQUEST=7319;
    static void show(MainActivity host){
        Store s=host.store;
        String[] items={"Censurverket: "+(s.censorEnabled()?"På":"Av"),"Ljudläge: "+s.censorMode().label,
            "Förbjudna ord och namn ("+CensorRules.lines(s.censorWords()).size()+")","Ersättningsord", "Tidsmarginal: "+s.censorPadding()+" ms",
            "Importera TXT eller uBlock-filter","Lägg till ord från programmets Filter", "Statistik: "+s.censorToday()+" idag / "+s.censorTotal()+" totalt"};
        new AlertDialog.Builder(host).setTitle("Censurverket").setItems(items,(d,n)->{
            switch(n){
                case 0:toggle(host,s,()->{});break;
                case 1:mode(host,s,()->{});break;
                case 2:new SwedishKeyboard(host).show("Förbjudna uttryck – ett per rad",s.censorWords(),"Spara",s::setCensorWords,true);break;
                case 3:new SwedishKeyboard(host).show("Ersättningsord – ett per rad",s.censorReplacements(),"Spara",s::setCensorReplacements,true);break;
                case 4:padding(host,s,()->{});break;
                case 5:pick(host);break;
                case 6:merge(host,s,new ArrayList<>(s.words));break;
                case 7:new AlertDialog.Builder(host).setTitle("Censurverkets statistik").setMessage("Censurerade ljudintervall idag: "+s.censorToday()+"\nTotalt: "+s.censorTotal()+"\nRäknar tillfällen, inte enskilda ord.").setPositiveButton("Stäng",null).show();break;
            }
        }).setNegativeButton("Stäng",null).show();
    }
    static void quick(Activity host,Store s,Runnable changed){
        new AlertDialog.Builder(host).setTitle("Censurverket").setItems(new String[]{(s.censorEnabled()?"Stäng av":"Aktivera")+" Censurverket","Ljudläge: "+s.censorMode().label,"Tidsmarginal: "+s.censorPadding()+" ms"},(d,n)->{
            if(n==0){s.setCensorEnabled(!s.censorEnabled());changed.run();}else if(n==1)mode(host,s,changed);else padding(host,s,changed);
        }).setNegativeButton("Stäng",null).show();
    }
    static void toggle(Activity host,Store s,Runnable changed){new AlertDialog.Builder(host).setTitle("Censurverket")
        .setMessage("Undertextbaserad ljudcensur. Kan missa ord och tysta hela repliker.")
        .setPositiveButton(s.censorEnabled()?"Stäng av":"Aktivera",(d,n)->{s.setCensorEnabled(!s.censorEnabled());changed.run();})
        .setNegativeButton("Avbryt",null).show();}
    static void mode(Activity host,Store s,Runnable changed){new AlertDialog.Builder(host).setTitle("Ljudläge")
        .setSingleChoiceItems(CensorRules.Mode.labels(),s.censorMode().ordinal(),(d,n)->{s.setCensorMode(CensorRules.Mode.values()[n]);d.dismiss();changed.run();})
        .setNegativeButton("Avbryt",null).show();}
    static void padding(Activity host,Store s,Runnable changed){int[] values={0,100,250,500,1000};String[] labels={"0 ms","100 ms","250 ms","500 ms","1000 ms"};int selected=2;
        for(int i=0;i<values.length;i++)if(values[i]==s.censorPadding())selected=i;
        new AlertDialog.Builder(host).setTitle("Marginal före och efter tidskod").setSingleChoiceItems(labels,selected,(d,n)->{s.setCensorPadding(values[n]);d.dismiss();changed.run();}).setNegativeButton("Avbryt",null).show();}
    private static void pick(MainActivity host){try{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);host.startActivityForResult(i,IMPORT_REQUEST);}catch(Exception e){Toast.makeText(host,"Filväljare saknas på TV:n. Använd ordlistan eller programmets Filter.",Toast.LENGTH_LONG).show();}}
    static void importFile(MainActivity host,Intent data){if(data==null||data.getData()==null)return;
        host.worker.execute(()->{try(InputStream in=host.getContentResolver().openInputStream(data.getData());ByteArrayOutputStream out=new ByteArrayOutputStream()){
            if(in==null)throw new IOException();byte[] buffer=new byte[4096];int n;while((n=in.read(buffer))!=-1){out.write(buffer,0,n);if(out.size()>1000000)throw new IOException("Filen är för stor");}
            String text=new String(out.toByteArray(),StandardCharsets.UTF_8).replace("\uFEFF","");
            List<String> words=text.contains("##")||text.contains("[Adblock")?CensorRules.importUblock(text):CensorRules.lines(text);
            host.runOnUiThread(()->{if(!host.isFinishing())merge(host,host.store,words);});
        }catch(Exception e){host.runOnUiThread(()->Toast.makeText(host,"Kunde inte läsa filterfilen",Toast.LENGTH_LONG).show());}});
    }
    private static void merge(Activity host,Store s,List<String> words){if(words.isEmpty()){Toast.makeText(host,"Inga kompatibla uttryck hittades",Toast.LENGTH_LONG).show();return;}
        String merged=String.join("\n",CensorRules.lines(s.censorWords()+"\n"+String.join("\n",words)));
        int added=CensorRules.lines(merged).size()-CensorRules.lines(s.censorWords()).size();
        new AlertDialog.Builder(host).setTitle("Importera uttryck").setMessage(added+" nya uttryck. Befintliga regler bevaras.\n\n"+String.join(", ",words.subList(0,Math.min(10,words.size())))+(words.size()>10?" …":""))
            .setPositiveButton("Lägg till",(d,n)->s.setCensorWords(merged)).setNegativeButton("Avbryt",null).show();}
}
