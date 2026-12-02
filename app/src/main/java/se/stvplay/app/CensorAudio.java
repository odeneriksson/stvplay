package se.stvplay.app;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import java.util.*;

/** Bundled sounds work without a network or speech engine. Custom words use only a local Swedish voice. */
final class CensorAudio {
    private static final String[] NAMES={"beep","cow","pig","goat","satan","helvete","fitta","kuken","fan_ocksa","javlar"};
    private static final String[] WORDS={"Satan","Helvete","Fitta","Kuken","Fan också","Jävlar"};
    private final Map<String,Integer> ids=new HashMap<>();private final Set<Integer> ready=new HashSet<>();
    private final Random random=new Random();private final SoundPool pool;
    private TextToSpeech tts;private ToneGenerator fallback;private volatile boolean voiceReady,closed;private int stream;
    CensorAudio(Context context){
        pool=new SoundPool.Builder().setMaxStreams(1).setAudioAttributes(new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
        pool.setOnLoadCompleteListener((p,id,status)->{if(!closed&&status==0)ready.add(id);});
        for(String name:NAMES)try(AssetFileDescriptor afd=context.getAssets().openFd("censor/"+name+".wav")){ids.put(name,pool.load(afd,1));}catch(Exception ignored){}
    }
    void prepareVoice(Context context,List<String> replacements){
        if(tts!=null||closed)return;boolean custom=false;
        for(String word:replacements)if(bundled(word)==null){custom=true;break;}if(!custom)return;
        try{tts=new TextToSpeech(context.getApplicationContext(),status->{
            if(closed||status!=TextToSpeech.SUCCESS||tts==null)return;
            try{Set<Voice> voices=tts.getVoices();if(voices==null)return;
                for(Voice v:voices)if(!v.isNetworkConnectionRequired()&&"sv".equals(v.getLocale().getLanguage())&&
                    (v.getFeatures()==null||!v.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED))){
                    voiceReady=tts.setVoice(v)==TextToSpeech.SUCCESS;if(voiceReady)break;
                }
            }catch(RuntimeException ignored){}
        });}catch(RuntimeException ignored){}
    }
    private String bundled(String word){for(int i=0;i<WORDS.length;i++)if(WORDS[i].equalsIgnoreCase(word))return NAMES[i+4];return null;}
    void play(CensorRules.Mode mode,List<String> replacements,float volume){
        stop();if(closed||volume<=0)return;
        if(mode==CensorRules.Mode.RANDOM)mode=CensorRules.Mode.values()[random.nextInt(4)];
        if(mode==CensorRules.Mode.MUTE)return;
        if(mode==CensorRules.Mode.BEEP){beep(volume);return;}
        if(mode==CensorRules.Mode.FARM){if(!sound(NAMES[1+random.nextInt(3)],volume))beep(volume);return;}
        List<String> words=replacements.isEmpty()?Arrays.asList(WORDS):replacements;
        String word=words.get(random.nextInt(words.size())),file=bundled(word);
        if(file!=null&&sound(file,volume))return;
        if(file==null&&voiceReady&&tts!=null){try{android.os.Bundle params=new android.os.Bundle();params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME,volume);
            if(tts.speak(word,TextToSpeech.QUEUE_FLUSH,params,"censor")==TextToSpeech.SUCCESS)return;
        }catch(RuntimeException ignored){}}
        beep(volume);
    }
    private boolean sound(String name,float volume){Integer id=ids.get(name);if(id==null||!ready.contains(id))return false;
        stream=pool.play(id,volume,volume,1,0,1f);return stream!=0;}
    private void beep(float volume){if(sound("beep",volume))return;
        try{if(fallback!=null)fallback.release();fallback=new ToneGenerator(AudioManager.STREAM_MUSIC,(int)(volume*65));fallback.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD,350);}catch(RuntimeException ignored){}}
    void stop(){if(stream!=0){pool.stop(stream);stream=0;}if(fallback!=null){fallback.stopTone();fallback.release();fallback=null;}if(tts!=null)try{tts.stop();}catch(RuntimeException ignored){}}
    void close(){if(closed)return;closed=true;stop();if(tts!=null){tts.shutdown();tts=null;}pool.release();}
}
