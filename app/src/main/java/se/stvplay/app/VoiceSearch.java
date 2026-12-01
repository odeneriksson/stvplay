package se.stvplay.app;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.function.Consumer;

/** Android's speech provider, explicitly requested in Swedish. No own audio uploads. */
final class VoiceSearch {
    private static final int REQUEST_VOICE=4101, REQUEST_MIC=4102;
    private final MainActivity host;
    private Consumer<String> result;
    private SpeechRecognizer recognizer;
    private boolean externalPending, permissionPending;

    VoiceSearch(MainActivity host){this.host=host;}

    private Intent intent(){
        return new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE,"sv-SE")
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE,"sv-SE")
                .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,3)
                .putExtra(RecognizerIntent.EXTRA_PROMPT,"Säg vad du vill söka efter");
    }

    void start(Consumer<String> callback){
        if(externalPending||permissionPending||recognizer!=null)return;
        result=callback;
        try{
            externalPending=true;
            host.startActivityForResult(intent(),REQUEST_VOICE);
        }catch(ActivityNotFoundException|SecurityException e){
            externalPending=false;
            startFallback();
        }
    }

    private void startFallback(){
        if(result==null)return;
        if(!SpeechRecognizer.isRecognitionAvailable(host)){
            fail("TV:n saknar en tjänst för röstsökning. Använd tangentbordet.");return;
        }
        if(host.checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
            permissionPending=true;
            host.requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},REQUEST_MIC);
            return;
        }
        listen();
    }

    void onActivityResult(int requestCode,int resultCode,Intent data){
        if(requestCode!=REQUEST_VOICE)return;
        externalPending=false;
        if(result==null)return;
        if(resultCode==Activity.RESULT_OK&&data!=null){
            deliver(data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS));
        }else if(resultCode==Activity.RESULT_CANCELED){cancel();}
        else{fail("Röstsökningen misslyckades. Försök igen eller använd tangentbordet.");}
    }

    void onPermissionResult(int requestCode,int[] grants){
        if(requestCode!=REQUEST_MIC)return;
        permissionPending=false;
        if(result==null)return;
        if(grants.length>0&&grants[0]==PackageManager.PERMISSION_GRANTED)listen();
        else fail("Mikrofonen är inte tillåten. Använd tangentbordet eller ändra appens behörigheter.");
    }

    private void listen(){
        if(result==null)return;
        try{
            final SpeechRecognizer active=SpeechRecognizer.createSpeechRecognizer(host);
            recognizer=active;
            active.setRecognitionListener(new RecognitionListener(){
                public void onReadyForSpeech(Bundle params){if(recognizer==active)message("Lyssnar… Säg vad du vill söka efter.");}
                public void onBeginningOfSpeech(){}
                public void onRmsChanged(float rmsdB){}
                public void onBufferReceived(byte[] buffer){}
                public void onEndOfSpeech(){}
                public void onError(int error){if(recognizer==active)fail(error==SpeechRecognizer.ERROR_NO_MATCH||error==SpeechRecognizer.ERROR_SPEECH_TIMEOUT?"Inget tal uppfattades. Försök igen.":"Röstsökningen misslyckades ("+error+"). Försök igen eller använd tangentbordet.");}
                public void onResults(Bundle results){if(recognizer==active)deliver(results==null?null:results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION));}
                public void onPartialResults(Bundle partialResults){}
                public void onEvent(int eventType,Bundle params){}
            });
            active.startListening(intent());
        }catch(RuntimeException e){fail("Kunde inte starta TV:ns taligenkänning. Använd tangentbordet.");}
    }

    private void deliver(ArrayList<String> values){
        String query=null;
        if(values!=null)for(String value:values){if(value!=null&&!value.trim().isEmpty()){query=value.trim();break;}}
        if(query==null){fail("Inget tal uppfattades. Försök igen.");return;}
        Consumer<String> callback=result;
        cancel();
        if(callback!=null)callback.accept(query);
    }

    private void message(String text){Toast.makeText(host,text,Toast.LENGTH_LONG).show();}
    private void fail(String text){cancel();message(text);}
    void stopLocal(){if(recognizer!=null)cancel();}
    void cancel(){
        result=null;
        externalPending=false;
        permissionPending=false;
        SpeechRecognizer active=recognizer;
        recognizer=null;
        if(active!=null){active.cancel();active.destroy();}
    }
}
