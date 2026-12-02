package se.stvplay.app;

import android.content.Context;
import android.os.Handler;
import androidx.media3.common.text.Cue;
import androidx.media3.common.text.CueGroup;
import androidx.media3.exoplayer.ExoPlayer;
import java.util.*;
import java.util.regex.Pattern;

/** All player mutations are on its application (main) looper. Time is media time, not wall time. */
final class CensorEngine {
    private final Context context;private final Handler handler;private final ExoPlayer player;private final Store store;
    private CensorAudio audio;private Pattern rules;private List<String> replacements=Collections.emptyList();
    private List<CensorRules.Cue> cues=Collections.emptyList();private List<CensorRules.Interval> intervals=Collections.emptyList();
    private boolean timed,enabled,closed,muted,triggered,liveMatch,replacementPlaying;private long liveUntil=-1;
    private float oldVolume=1f;private CensorRules.Interval current;private String source="Väntar på undertexter";
    private final Runnable tick=new Runnable(){public void run(){if(closed||!enabled)return;update();handler.postDelayed(this,40);}};
    CensorEngine(Context c,Handler handler,ExoPlayer player,Store store){this.context=c;this.handler=handler;this.player=player;this.store=store;}
    void configure(){
        handler.removeCallbacks(tick);restore();enabled=store.censorEnabled();rules=CensorRules.pattern(store.censorWords());
        replacements=CensorRules.lines(store.censorReplacements());intervals=CensorRules.intervals(cues,rules,store.censorPadding());
        liveMatch=false;liveUntil=-1;current=null;triggered=false;
        if(enabled){if(audio==null&&store.censorMode()!=CensorRules.Mode.MUTE)try{audio=new CensorAudio(context);}catch(RuntimeException ignored){}
            if(audio!=null&&(store.censorMode()==CensorRules.Mode.SWEAR||store.censorMode()==CensorRules.Mode.RANDOM))audio.prepareVoice(context,replacements);
            onCues(player.getCurrentCues());tick.run();}
    }
    void setTimeline(List<CensorRules.Cue> parsed){
        if(closed)return;restore();cues=parsed;timed=!parsed.isEmpty();intervals=CensorRules.intervals(cues,rules,store.censorPadding());
        source=timed?"WebVTT – förhandsläst":"Undertexter i realtid";liveMatch=false;liveUntil=-1;current=null;triggered=false;
        if(enabled){onCues(player.getCurrentCues());update();}
    }
    void onCues(CueGroup group){
        if(!enabled||closed||timed)return;
        boolean hit=false;for(Cue cue:group.cues)if(cue.text!=null&&CensorRules.matches(rules,cue.text.toString())){hit=true;break;}
        long pos=player.getCurrentPosition();if(!group.cues.isEmpty())source="Undertexter i realtid";
        if(hit){liveMatch=true;liveUntil=pos+8000;}else if(liveMatch){liveMatch=false;liveUntil=pos+store.censorPadding();}
        update();
    }
    void seek(){restore();current=null;triggered=false;liveMatch=false;liveUntil=-1;if(enabled&&timed)update();}
    private void update(){
        if(!enabled||closed)return;
        long pos=player.getCurrentPosition();CensorRules.Interval interval=timed?CensorRules.at(intervals,pos):null;
        boolean hit=timed?interval!=null:liveUntil>=0&&pos<liveUntil;
        if(timed&&interval!=current){restore();current=interval;triggered=false;}
        if(!hit){restore();triggered=false;return;}
        if(!muted){oldVolume=player.getVolume();player.setVolume(0f);muted=true;}
        if(!player.isPlaying()){stopReplacement();return;}
        if(!triggered){triggered=true;store.countCensor();if(audio!=null&&store.censorMode()!=CensorRules.Mode.MUTE){audio.play(store.censorMode(),replacements,oldVolume);replacementPlaying=true;}}
    }
    void playbackChanged(){if(enabled&&!closed)update();}
    private void stopReplacement(){if(replacementPlaying){replacementPlaying=false;if(audio!=null)audio.stop();}}
    private void restore(){stopReplacement();if(muted){player.setVolume(oldVolume);muted=false;}}
    String status(){return !enabled?"Av":source+(timed?" · "+intervals.size()+" intervall":" · ingen förmarginal")+" · idag: "+store.censorToday();}
    void close(){if(closed)return;handler.removeCallbacks(tick);restore();closed=true;if(audio!=null){audio.close();audio=null;}}
}
