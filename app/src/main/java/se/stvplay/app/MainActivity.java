package se.stvplay.app;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;
import java.text.Collator;

public class MainActivity extends Activity {
    final int BG=0xff101820,PANEL=0xff1a2934,FG=0xfff0f5f6,MUTED=0xffa9bdc7,ACCENT=0xff80d9ba;
    final SvtApi api=new SvtApi(); final ExecutorService worker=Executors.newFixedThreadPool(2);
    VoiceSearch voiceSearch;
    Store store; LinearLayout root,nav,body; TextView status,heading; ListView list; Button unseenButton,sortSavedButton;
    String current="Nytt", query="", lastSearch=""; boolean returnToSearch=false, searchOnlyUnseen=false; boolean onlyUnseen=true, loading=false; int generation=0; List<Program> source=new ArrayList<>(), shown=new ArrayList<>();
    interface Job { List<Program> run() throws Exception; }
    @Override public void onCreate(Bundle state){super.onCreate(state);voiceSearch=new VoiceSearch(this);store=new Store(this);onlyUnseen=store.prefs.getBoolean("onlyUnseen",true);lastSearch=store.prefs.getString("lastSearch","");build();go("Nytt");}
    int dp(float d){return (int)(d*getResources().getDisplayMetrics().density+.5f);}
    TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
    GradientDrawable bg(int color,int border){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(8));if(border!=0)g.setStroke(dp(2),border);return g;}
    StateListDrawable focusBg(int normal){StateListDrawable s=new StateListDrawable();s.addState(new int[]{android.R.attr.state_focused},bg(0xff304b4d,ACCENT));s.addState(new int[]{android.R.attr.state_pressed},bg(0xff304b4d,ACCENT));s.addState(new int[]{},bg(normal,0));return s;}
    Button button(String label,Runnable r){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextSize(15);b.setTextColor(FG);b.setPadding(dp(13),dp(6),dp(13),dp(6));b.setBackground(focusBg(PANEL));b.setFocusable(true);b.setOnClickListener(v->r.run());return b;}
    void build(){root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(BG);root.setPadding(dp(18),dp(12),dp(18),dp(12));setContentView(root);
        boolean wide=getResources().getConfiguration().screenWidthDp>=600;
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);
        TextView logo=text("▶  stvplay",27,ACCENT);logo.setTypeface(null,Typeface.BOLD);top.addView(logo,new LinearLayout.LayoutParams(0,-2,1));
        if(getResources().getConfiguration().screenWidthDp>=800){TextView tag=text("Inofficiell SVT-klient",13,MUTED);top.addView(tag);}
        LinearLayout actions=wide?top:new LinearLayout(this);actions.setGravity(Gravity.CENTER_VERTICAL);
        Button settings=button("Inställningar",this::playerSettings);
        Button about=button("Om",()->new AboutDialog(this).show());
        Button exit=button("Avsluta",this::finishAndRemoveTask);
        for(Button b:new Button[]{settings,about,exit}){
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(wide?-2:0,dp(44),wide?0:1);
            lp.setMargins(dp(wide?12:4),0,0,0);actions.addView(b,lp);
        }
        root.addView(top);if(!wide)root.addView(actions);
        LinearLayout work=new LinearLayout(this);work.setOrientation(wide?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);root.addView(work,new LinearLayout.LayoutParams(-1,0,1));
        nav=new LinearLayout(this);nav.setOrientation(wide?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);if(wide){ScrollView sc=new ScrollView(this);sc.setFillViewport(true);sc.addView(nav);work.addView(sc,new LinearLayout.LayoutParams(dp(176),-1));}else{HorizontalScrollView sc=new HorizontalScrollView(this);sc.addView(nav);work.addView(sc,new LinearLayout.LayoutParams(-1,-2));}
        for(String s:new String[]{"Nytt","Snart borta","A–Ö","Kategorier","Direkt","Sök","Min lista","Sedda","Dolda","Filter"}){Button b=button(s,()->go(s));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(wide?-1:-2,dp(47));lp.setMargins(0,dp(5),dp(7),0);nav.addView(b,lp);}
        body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(12),dp(5),0,0);work.addView(body,new LinearLayout.LayoutParams(wide?0:-1,wide?-1:0,1));
        heading=text("Nytt",24,FG);heading.setTypeface(null,Typeface.BOLD);body.addView(heading);
        LinearLayout controls=new LinearLayout(this);controls.setGravity(Gravity.CENTER_VERTICAL);HorizontalScrollView controlScroll=new HorizontalScrollView(this);controlScroll.addView(controls);body.addView(controlScroll,new LinearLayout.LayoutParams(-1,-2));
        sortSavedButton=button("Sortera",this::savedSortDialog);sortSavedButton.setVisibility(View.GONE);controls.addView(sortSavedButton);
        Button find=button("Filtrera denna lista",()->prompt("Filtrera aktuell lista",query,"Filtrera",v->{query=v;render();}));controls.addView(find);
        unseenButton=button("",()->{if(current.equals("Sökresultat"))searchOnlyUnseen=!searchOnlyUnseen;else{onlyUnseen=!onlyUnseen;store.prefs.edit().putBoolean("onlyUnseen",onlyUnseen).apply();}render();});controls.addView(unseenButton);updateUnseenButton();
        controls.addView(button("Uppdatera",()->{if(current.equals("Sökresultat"))runSearch(lastSearch,false);else go(current);}));
        status=text("",14,MUTED);status.setPadding(0,dp(8),0,dp(8));body.addView(status);
        list=new ListView(this);list.setDividerHeight(dp(4));list.setCacheColorHint(Color.TRANSPARENT);list.setSelector(bg(Color.TRANSPARENT,ACCENT));list.setDrawSelectorOnTop(true);list.setFocusable(true);list.setOnItemClickListener((a,v,pos,id)->details(shown.get(pos)));list.setOnItemLongClickListener((a,v,pos,id)->{details(shown.get(pos));return true;});body.addView(list,new LinearLayout.LayoutParams(-1,0,1));
    }
    void savedSortDialog(){
        SavedOrder.Mode[] modes=SavedOrder.Mode.values();String[] labels=new String[modes.length];
        for(int i=0;i<modes.length;i++)labels[i]=modes[i].label;
        new AlertDialog.Builder(this).setTitle("Sortera Min lista")
            .setSingleChoiceItems(labels,store.savedSort().ordinal(),(d,n)->{
                String selectedId=selectedProgramId();store.setSavedSort(modes[n]);d.dismiss();render();selectProgram(selectedId);
            }).setNegativeButton("Avbryt",null).show();
    }
    String selectedProgramId(){int i=list.getSelectedItemPosition();return i>=0&&i<shown.size()?shown.get(i).id:null;}
    void selectProgram(String id){if(id!=null){int i=SavedOrder.indexOf(shown,id);if(i>=0)list.setSelection(i);}}
    void moveSaved(Program p){
        // Start from the complete displayed sort order, never from a filtered subset.
        List<Program> order=SavedOrder.sorted(store.saved.values(),store.savedSort());
        if(SavedOrder.indexOf(order,p.id)<0)return;
        new SavedMoveDialog(this,order,p.id,updated->{
            store.saveManualOrder(updated);source=new ArrayList<>(store.saved.values());render();selectProgram(p.id);list.requestFocus();
        }).show();
    }
    void playerSettings(){
        String[] items={"Dölj spelarkontroller efter","Bildkvalitet: "+store.videoQuality().label,
            "Teknisk uppspelningsinformation: "+(store.playbackInfo()?"På":"Av"),
            "Textning", "Censurverket: "+(store.censorEnabled()?"På":"Av")};
        new AlertDialog.Builder(this).setTitle("Inställningar").setItems(items,(d,n)->{
            if(n==0)playerHideSettings();
            else if(n==1)videoQualitySettings();
            else if(n==3)SubtitleSettings.show(this,store,()->{});
            else if(n==4)CensorSettings.show(this);
            else new AlertDialog.Builder(this).setTitle("Teknisk uppspelningsinformation")
                .setSingleChoiceItems(new String[]{"Av","På"},store.playbackInfo()?1:0,(choice,i)->{
                    store.setPlaybackInfo(i==1);choice.dismiss();
                }).setNegativeButton("Avbryt",null).show();
        }).setNegativeButton("Stäng",null).show();
    }
    void videoQualitySettings(){
        new AlertDialog.Builder(this).setTitle("Bildkvalitet")
            .setSingleChoiceItems(VideoQuality.Mode.labels(),store.videoQuality().ordinal(),(d,n)->{
                store.setVideoQuality(VideoQuality.Mode.values()[n]);d.dismiss();
            }).setNegativeButton("Avbryt",null).show();
    }
    void playerHideSettings(){
        int[] values=Store.PLAYER_HIDE_MS;
        String[] labels=new String[values.length];int selected=0;
        for(int i=0;i<values.length;i++){
            labels[i]=values[i]==0?"Aldrig automatiskt":values[i]<1000?values[i]+" ms":(values[i]/1000)+" sekunder";
            if(values[i]==store.playerHideMs())selected=i;
        }
        new AlertDialog.Builder(this).setTitle("Dölj spelarkontroller efter")
            .setSingleChoiceItems(labels,selected,(d,n)->{store.setPlayerHideMs(values[n]);d.dismiss();})
            .setNegativeButton("Avbryt",null).show();
    }
    void prompt(String title,String initial,String actionLabel,java.util.function.Consumer<String> action){
        new SwedishKeyboard(this).show(title,initial,actionLabel,action);
    }
    void updateUnseenButton(){unseenButton.setText((current.equals("Sökresultat")?searchOnlyUnseen:onlyUnseen)?"Osedda ✓":"Alla avsnitt");}
    void runSearch(String q,boolean fresh){
        if(q.trim().isEmpty())return;
        lastSearch=q.trim();store.prefs.edit().putString("lastSearch",lastSearch).apply();
        returnToSearch=false;if(fresh)searchOnlyUnseen=false;
        final String term=lastSearch;load("Sökresultat",null,()->api.search(term),false);
    }
    void go(String tab){if(tab.equals("Filter")){filterDialog();return;}if(tab.equals("Sök")){new SwedishKeyboard(this).show("Sök program",lastSearch,"Sök",q->runSearch(q,true),false,true);return;}
        returnToSearch=false;
        switch(tab){case "Nytt":load(tab,"latest",()->api.listing("latest_start"),true);break;case "Snart borta":load(tab,"expiring",()->api.listing("lastchance_start"),true);break;case "A–Ö":load(tab,"all",api::all,true);break;case "Kategorier":load(tab,"genres",api::genres,true);break;case "Direkt":local(tab,api.channels());break;case "Min lista":local(tab,new ArrayList<>(store.saved.values()));break;case "Sedda":local(tab,new ArrayList<>(store.history.values()));break;case "Dolda":local(tab,new ArrayList<>(store.suppressed.values()));break;default:go("Nytt");}
    }
    void local(String tab,List<Program> p){generation++;loading=false;current=tab;query="";source=p;heading.setText(tab);status.setTag("");render();}
    void load(String tab,String cache,Job job,boolean useCache){int token=++generation;current=tab;query="";heading.setText(tab.equals("Sökresultat")?"Sökresultat: "+lastSearch:tab);source=useCache?store.cache(cache):new ArrayList<>();loading=true;status.setTag(source.isEmpty()?"Hämtar från SVT…":"Visar sparad katalog medan SVT uppdateras…");render();worker.execute(()->{try{List<Program> p=job.run();runOnUiThread(()->{if(isDestroyed()||token!=generation)return;if(cache!=null)store.cache(cache,p);source=p;loading=false;status.setTag("");render();});}catch(Exception e){runOnUiThread(()->{if(isDestroyed()||token!=generation)return;loading=false;status.setTag("SVT kunde inte läsas. "+(source.isEmpty()?"Prova en annan vy eller uppdatera.":"Sparad katalog visas.")+" ("+e.getMessage()+")");render();});}});}
    void render(){updateUnseenButton();sortSavedButton.setVisibility(current.equals("Min lista")?View.VISIBLE:View.GONE);sortSavedButton.setText("Sortera: "+store.savedSort().label);shown=new ArrayList<>();for(Program p:source){boolean local=current.equals("Dolda")||current.equals("Sedda")||current.equals("Min lista");if(!local&&store.blocked(p))continue;if(!local&&(current.equals("Sökresultat")?searchOnlyUnseen:onlyUnseen)&&!p.collection&&!p.live&&store.seen.contains(p.id))continue;if(!p.matches(query))continue;shown.add(p);}
        if(current.equals("A–Ö")){Collator c=Collator.getInstance(new Locale("sv","SE"));shown.sort((a,b)->c.compare(a.title,b.title));}
        if(current.equals("Min lista"))shown=SavedOrder.sorted(shown,store.savedSort());
        int selected=list.getSelectedItemPosition();list.setAdapter(new BaseAdapter(){public int getCount(){return shown.size();}public Object getItem(int i){return shown.get(i);}public long getItemId(int i){return i;}public View getView(int i,View v,android.view.ViewGroup g){Program p=shown.get(i);LinearLayout row=new LinearLayout(MainActivity.this);row.setOrientation(LinearLayout.VERTICAL);row.setPadding(dp(15),dp(9),dp(15),dp(9));row.setBackground(bg(PANEL,0));TextView t=text((store.saved.containsKey(p.id)?"★  ":"")+(store.seen.contains(p.id)?"✓  ":"")+p.title,18,FG);t.setTypeface(null,Typeface.BOLD);t.setMaxLines(2);row.addView(t);String meta=String.join("  ·  ",Arrays.asList(p.series,p.category,p.duration>0?(p.duration/60)+" min":"",p.expires.isEmpty()?"":"Tillgänglig till "+p.expires.substring(0,Math.min(10,p.expires.length())))).replaceAll("^(  ·  )+|(  ·  )+$","").replaceAll("(  ·  ){2,}","  ·  ");if(!meta.isEmpty())row.addView(text(meta,13,ACCENT));if(!p.description.isEmpty()){TextView d=text(p.description,14,MUTED);d.setMaxLines(2);row.addView(d);}return row;}});if(selected>=0&&selected<shown.size())list.setSelection(selected);String info=String.valueOf(status.getTag());status.setText((info.isEmpty()?"":info+"\n")+shown.size()+" poster"+(query.isEmpty()?"":" · Filter: "+query)+(shown.isEmpty()&&!loading?" · Inga träffar":""));}
    void details(Program p){if(p.id.startsWith("genre:")){load(p.title,null,()->api.genre(p),false);return;}
        ArrayList<String> actions=new ArrayList<>();ArrayList<Runnable> handlers=new ArrayList<>();
        add(actions,handlers,p.collection?"Visa avsnitt":"Spela upp",()->{if(p.collection){returnToSearch=current.equals("Sökresultat");load(p.title,null,()->api.episodes(p),false);}else play(p);});
        add(actions,handlers,store.saved.containsKey(p.id)?"Ta bort från min lista":"Lägg till i min lista",()->{store.toggleSaved(p);refreshLocal();});
        if(current.equals("Min lista")&&store.saved.size()>1&&store.saved.containsKey(p.id))add(actions,handlers,"Flytta rad",()->moveSaved(p));
        if(!p.collection&&!p.live)add(actions,handlers,store.seen.contains(p.id)?"Markera som osedd":"Markera som sedd",()->{store.toggleSeen(p);refreshLocal();});
        if(store.hidden.contains(p.id)||store.families.contains(p.family()))add(actions,handlers,"Återställ dolt program",()->{store.restore(p);refreshLocal();});else{add(actions,handlers,"Dölj detta program",()->{store.hide(p,false);refreshLocal();});if(p.collection||!p.series.isEmpty())add(actions,handlers,"Dölj hela serien",()->{store.hide(p,true);refreshLocal();});}
        new AlertDialog.Builder(this).setTitle(p.title).setItems(actions.toArray(new String[0]),(d,n)->handlers.get(n).run()).setNegativeButton("Tillbaka",null).show();}
    void add(List<String>a,List<Runnable>b,String s,Runnable r){a.add(s);b.add(r);}
    void refreshLocal(){if(Arrays.asList("Min lista","Sedda","Dolda").contains(current))go(current);else render();}
    void filterDialog(){String initial=String.join(", ",store.words);prompt("Dölj ord eller kategorier (kommatecken)",initial,"Spara",s->{store.words.clear();for(String x:s.split(",")){x=Program.normalize(x);if(!x.isEmpty())store.words.add(x);}store.save();render();});}
    void play(Program p){Intent i=new Intent(this,PlayerActivity.class);try{i.putExtra("program",Store.pack(Collections.singletonMap(p.id,p)));startActivity(i);}catch(Exception e){Toast.makeText(this,"Kunde inte öppna spelaren",Toast.LENGTH_LONG).show();}}
    @Override protected void onResume(){super.onResume();if(store!=null&&list!=null){store=new Store(this);refreshLocal();}}
    @Override public void onBackPressed(){if(returnToSearch){runSearch(lastSearch,false);}else if(!current.equals("Nytt")){go("Nytt");}else super.onBackPressed();}
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==CensorSettings.IMPORT_REQUEST){if(resultCode==RESULT_OK)CensorSettings.importFile(this,data);return;}
        if(voiceSearch!=null)voiceSearch.onActivityResult(requestCode,resultCode,data);
    }
    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] grantResults){
        super.onRequestPermissionsResult(requestCode,permissions,grantResults);
        if(voiceSearch!=null)voiceSearch.onPermissionResult(requestCode,grantResults);
    }
    @Override protected void onStop(){if(voiceSearch!=null)voiceSearch.stopLocal();super.onStop();}
    @Override protected void onDestroy(){if(voiceSearch!=null)voiceSearch.cancel();generation++;worker.shutdownNow();super.onDestroy();}
}
