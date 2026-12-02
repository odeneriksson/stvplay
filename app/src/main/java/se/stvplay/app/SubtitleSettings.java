package se.stvplay.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.view.View;
import androidx.media3.common.C;
import androidx.media3.common.TrackSelectionParameters;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.CaptionStyleCompat;
import androidx.media3.ui.PlayerView;
import androidx.media3.ui.SubtitleView;

final class SubtitleSettings {
    static final String[] MODES={"Alltid av","Svenska när tillgängligt","Automatisk"};
    static final String[] SIZES={"Liten","Normal","Stor","Extra stor"};
    static final String[] COLORS={"Vit","Gul"};
    static final String[] BACKGROUNDS={"Genomskinlig","Halvtransparent svart","Svart"};
    static final String[] POSITIONS={"Nedtill","En bit upp","Högre upp"};
    static void apply(ExoPlayer player,PlayerView view,Store store,TrackSelectionParameters defaults){
        int mode=store.subtitleMode();boolean censor=store.censorEnabled();
        TrackSelectionParameters old=player.getTrackSelectionParameters();
        TrackSelectionParameters.Builder b=old.buildUpon().clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT,mode==0&&!censor);
        if(mode==1||censor)b.setPreferredTextLanguage("sv").setSelectUndeterminedTextLanguage(true);
        else b.setPreferredTextLanguages(defaults.preferredTextLanguages.toArray(new String[0]))
            .setSelectUndeterminedTextLanguage(defaults.selectUndeterminedTextLanguage);
        TrackSelectionParameters updated=b.build();if(!updated.equals(old))player.setTrackSelectionParameters(updated);
        SubtitleView subtitles=view.getSubtitleView();if(subtitles==null)return;
        subtitles.setVisibility(mode==0?View.GONE:View.VISIBLE);
        subtitles.setApplyEmbeddedStyles(false);subtitles.setApplyEmbeddedFontSizes(false);
        subtitles.setFractionalTextSize(new float[]{.040f,.0533f,.067f,.085f}[store.subtitleSize()]);
        subtitles.setBottomPaddingFraction(new float[]{.08f,.16f,.25f}[store.subtitlePosition()]);
        subtitles.setStyle(new CaptionStyleCompat(store.subtitleColor()==0?Color.WHITE:Color.YELLOW,
            new int[]{Color.TRANSPARENT,0xb0000000,Color.BLACK}[store.subtitleBackground()],Color.TRANSPARENT,
            CaptionStyleCompat.EDGE_TYPE_OUTLINE,Color.BLACK,null));
    }
    static void show(Activity host,Store store,Runnable changed){
        String[] items={"Textning: "+MODES[store.subtitleMode()],"Textstorlek: "+SIZES[store.subtitleSize()],
            "Textfärg: "+COLORS[store.subtitleColor()],"Bakgrund: "+BACKGROUNDS[store.subtitleBackground()],
            "Placering: "+POSITIONS[store.subtitlePosition()]};
        new AlertDialog.Builder(host).setTitle("Textning").setItems(items,(d,n)->{
            String[][] options={MODES,SIZES,COLORS,BACKGROUNDS,POSITIONS};
            int[] selected={store.subtitleMode(),store.subtitleSize(),store.subtitleColor(),store.subtitleBackground(),store.subtitlePosition()};
            new AlertDialog.Builder(host).setTitle(items[n]).setSingleChoiceItems(options[n],selected[n],(choice,i)->{
                switch(n){case 0:store.setSubtitleMode(i);break;case 1:store.setSubtitleSize(i);break;case 2:store.setSubtitleColor(i);break;case 3:store.setSubtitleBackground(i);break;case 4:store.setSubtitlePosition(i);break;}
                choice.dismiss();changed.run();
            }).setNegativeButton("Avbryt",null).show();
        }).setNegativeButton("Stäng",null).show();
    }
}
