package se.stvplay.app;

import android.app.AlertDialog;
import android.content.pm.PackageManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.InputStreamReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Local, editable About text. The packaged default is assets/about.txt. */
final class AboutDialog {
    private static final String KEY="aboutText";
    private final MainActivity host;
    AboutDialog(MainActivity host){this.host=host;}

    private String defaultText(){
        try(InputStreamReader reader=new InputStreamReader(host.getAssets().open("about.txt"),StandardCharsets.UTF_8)){
            StringBuilder result=new StringBuilder();
            char[] buffer=new char[2048];
            int count;
            while((count=reader.read(buffer))!=-1)result.append(buffer,0,count);
            return result.toString();
        }catch(IOException e){return "stvplay";}
    }
    private String version(){
        try{return host.getPackageManager().getPackageInfo(host.getPackageName(),0).versionName;}
        catch(PackageManager.NameNotFoundException e){return "";}
    }
    void show(){
        String value=host.store.prefs.getString(KEY,defaultText());
        LinearLayout content=new LinearLayout(host);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(host.dp(24),host.dp(8),host.dp(24),host.dp(12));
        TextView version=host.text("Version "+version(),14,host.ACCENT);
        content.addView(version);
        TextView description=host.text(value,18,host.FG);
        description.setPadding(0,host.dp(12),0,host.dp(8));
        ScrollView scroll=new ScrollView(host);
        scroll.setFocusable(true);
        scroll.setFillViewport(false);
        scroll.addView(description);
        content.addView(scroll,new LinearLayout.LayoutParams(-1,Math.min(host.dp(240),host.getResources().getDisplayMetrics().heightPixels/3)));
        AlertDialog dialog=new AlertDialog.Builder(host).setTitle("Om stvplay").setView(content)
            .setPositiveButton("Redigera",(d,w)->new SwedishKeyboard(host).show("Redigera information om stvplay",value,"Spara",s->{
                host.store.prefs.edit().putString(KEY,s).apply();show();
            },true))
            .setNeutralButton("Återställ",(d,w)->confirmReset())
            .setNegativeButton("Stäng",null).create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).requestFocus();
    }
    private void confirmReset(){
        new AlertDialog.Builder(host).setTitle("Återställ information om stvplay?")
            .setMessage("Din egen text ersätts med appens standardtext.")
            .setPositiveButton("Återställ",(d,w)->{host.store.prefs.edit().remove(KEY).apply();show();})
            .setNegativeButton("Avbryt",(d,w)->show()).show();
    }
}
