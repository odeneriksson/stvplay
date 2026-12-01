package se.stvplay.app;
import android.app.*;import android.os.*;import android.content.*;import android.net.Uri;import android.view.*;import android.widget.*;
import androidx.media3.common.*;import androidx.media3.exoplayer.ExoPlayer;import androidx.media3.ui.PlayerView;import androidx.media3.ui.PlayerControlView;
import org.json.*;import java.util.*;import java.util.concurrent.*;
public class PlayerActivity extends Activity {
    ExoPlayer player;PlayerView view;Program p;Store store;boolean active;boolean ended;ExecutorService executor=Executors.newSingleThreadExecutor();Handler handler=new Handler(Looper.getMainLooper());
    private int consumedNavigationKey=KeyEvent.KEYCODE_UNKNOWN;
    final Runnable tick=new Runnable(){public void run(){savePosition();if(active)handler.postDelayed(this,5000);}};
    @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);getWindow().getDecorView().setSystemUiVisibility(5894);store=new Store(this);try{p=Store.unpack(new JSONArray(getIntent().getStringExtra("program")).getJSONObject(0));}catch(Exception e){finish();return;}view=new PlayerView(this);view.setUseController(true);view.setShowSubtitleButton(true);configureControls();setContentView(view);}
    private void configureControls(){
        // Do not let paused/idle playback override the user-selected timeout.
        view.setControllerAutoShow(false);
        view.setControllerShowTimeoutMs(store.playerHideMs());
        view.setControllerHideOnTouch(true);
        PlayerControlView controller=view.findViewById(androidx.media3.ui.R.id.exo_controller);
        if(controller!=null)controller.setAnimationEnabled(false);
        view.setFocusable(true);
        view.setFocusableInTouchMode(true);
        // The player is already fullscreen. Reuse Media3's accessible bottom-bar button
        // to hide the controls instead of changing the video surface.
        view.setFullscreenButtonClickListener(fullscreen->{
            if(fullscreen){
                view.setFullscreenButtonState(false);
                styleHideButtons();
                // Wait until PlayerView has finished processing the click/key event.
                view.post(()->{if(active)hideControls();});
            }
        });
        styleHideButtons();
        view.setControllerVisibilityListener((PlayerView.ControllerVisibilityListener) visibility->{
            if(visibility==View.GONE&&active)view.requestFocus();
        });
    }
    private void styleHideButtons(){
        for(int id:new int[]{androidx.media3.ui.R.id.exo_fullscreen,androidx.media3.ui.R.id.exo_minimal_fullscreen}){
            ImageView button=view.findViewById(id);
            if(button!=null){
                button.setImageResource(R.drawable.ic_hide_player);
                button.setContentDescription("Dölj spelarkontroller");
                button.setTooltipText("Dölj spelarkontroller");
            }
        }
    }
    private void hideControls(){view.hideController();view.requestFocus();}
    private boolean focusInCenterControls(){
        View center=view.findViewById(androidx.media3.ui.R.id.exo_center_controls);
        View focused=getCurrentFocus();
        if(focused==null||focused==view)return true;
        for(View node=focused;node!=null;){
            if(node==center)return true;
            ViewParent parent=node.getParent();node=parent instanceof View?(View)parent:null;
        }
        return false;
    }
    private boolean isNavigationKey(int key){
        return key==KeyEvent.KEYCODE_DPAD_UP||key==KeyEvent.KEYCODE_DPAD_DOWN||
            key==KeyEvent.KEYCODE_DPAD_LEFT||key==KeyEvent.KEYCODE_DPAD_RIGHT||
            key==KeyEvent.KEYCODE_DPAD_CENTER||key==KeyEvent.KEYCODE_ENTER||key==KeyEvent.KEYCODE_NUMPAD_ENTER;
    }
    @Override public boolean dispatchKeyEvent(KeyEvent event){
        int key=event.getKeyCode();
        if(key==consumedNavigationKey&&key!=KeyEvent.KEYCODE_UNKNOWN){
            if(event.getAction()==KeyEvent.ACTION_UP){consumedNavigationKey=KeyEvent.KEYCODE_UNKNOWN;return true;}
            if(event.getAction()==KeyEvent.ACTION_DOWN&&event.getRepeatCount()>0)return true;
            consumedNavigationKey=KeyEvent.KEYCODE_UNKNOWN;
        }
        if(active&&view!=null&&player!=null&&isNavigationKey(key)&&event.getAction()==KeyEvent.ACTION_DOWN&&event.getRepeatCount()==0){
            if(!view.isControllerFullyVisible()){
                consumedNavigationKey=key;view.showController();return true;
            }
            // Up from the central playback buttons hides the controls. Up from the
            // bottom bar still navigates normally, preserving subtitle/seek access.
            if(key==KeyEvent.KEYCODE_DPAD_UP&&focusInCenterControls()){
                consumedNavigationKey=key;hideControls();return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }
    @Override protected void onStart(){super.onStart();if(p==null)return;active=true;ended=false;consumedNavigationKey=KeyEvent.KEYCODE_UNKNOWN;view.setControllerShowTimeoutMs(store.playerHideMs());player=new ExoPlayer.Builder(this).build();view.setPlayer(player);view.requestFocus();ExoPlayer instance=player;player.addListener(new Player.Listener(){@Override public void onPlaybackStateChanged(int state){if(state==Player.STATE_ENDED&&!p.live){ended=true;if(!store.seen.contains(p.id))store.toggleSeen(p);store.prefs.edit().remove("pos_"+p.id).apply();}}@Override public void onPlayerError(PlaybackException e){fail("Uppspelningen misslyckades: "+e.getErrorCodeName());}});executor.execute(()->{try{JSONObject j=new SvtApi().metadata(p);JSONArray refs=SvtApi.arr(j,"videoReferences");String hls="",dash="",mp4="";for(int n=0;n<refs.length();n++){JSONObject r=refs.optJSONObject(n);if(r==null||r.has("drm")&&!r.isNull("drm"))continue;String u=SvtApi.str(r,"url");if(!u.startsWith("https://"))continue;String path=Uri.parse(u).getPath();if(path==null)continue;if(path.endsWith(".m3u8")&&hls.isEmpty())hls=u;else if(path.endsWith(".mpd")&&dash.isEmpty())dash=u;else if(path.endsWith(".mp4")&&mp4.isEmpty())mp4=u;}
        String url=SvtApi.first(hls,dash,mp4);if(url.isEmpty())throw new Exception("Ingen stödd videoström. Programmet kan vara rättighetsbegränsat.");MediaItem.Builder item=new MediaItem.Builder().setUri(url);if(!hls.isEmpty())item.setMimeType(MimeTypes.APPLICATION_M3U8);else if(!dash.isEmpty())item.setMimeType(MimeTypes.APPLICATION_MPD);
        List<MediaItem.SubtitleConfiguration> subs=new ArrayList<>();JSONArray a=SvtApi.arr(j,"subtitleReferences");if(a.length()==0)a=SvtApi.arr(j,"subtitles");for(int k=0;k<a.length();k++){JSONObject s=a.optJSONObject(k);if(s==null)continue;String u=SvtApi.str(s,"url");if(!u.startsWith("https://"))continue;String path=Uri.parse(u).getPath();if(path==null||!path.endsWith(".vtt"))continue;subs.add(new MediaItem.SubtitleConfiguration.Builder(Uri.parse(u)).setMimeType(MimeTypes.TEXT_VTT).setLanguage(SvtApi.first(SvtApi.str(s,"language"),"sv")).build());}item.setSubtitleConfigurations(subs);
        runOnUiThread(()->{if(!active||player!=instance||isFinishing())return;player.setMediaItem(item.build());player.prepare();if(!p.live){long pos=store.prefs.getLong("pos_"+p.id,0);if(pos>0)player.seekTo(pos);}player.play();view.showController();});}catch(Exception e){runOnUiThread(()->{if(active&&player==instance)fail(e.getMessage());});}});handler.postDelayed(tick,5000);}
    void fail(String msg){if(isFinishing()||!active)return;new AlertDialog.Builder(this).setTitle("Kan inte spela programmet").setMessage(msg).setPositiveButton("Tillbaka",(d,w)->finish()).setOnCancelListener(d->finish()).show();}
    void savePosition(){if(player!=null&&p!=null&&!p.live&&!ended&&player.getCurrentPosition()>0){store.prefs.edit().putLong("pos_"+p.id,player.getCurrentPosition()).apply();}}
    @Override protected void onStop(){active=false;consumedNavigationKey=KeyEvent.KEYCODE_UNKNOWN;handler.removeCallbacks(tick);savePosition();if(player!=null){view.setPlayer(null);player.release();player=null;}super.onStop();}
    @Override protected void onDestroy(){executor.shutdownNow();super.onDestroy();}
}
