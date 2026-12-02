package se.stvplay.app;
import android.app.*;import android.os.*;import android.content.*;import android.net.Uri;import android.view.*;import android.widget.*;
import androidx.media3.common.*;import androidx.media3.exoplayer.ExoPlayer;import androidx.media3.exoplayer.DecoderCounters;import androidx.media3.ui.PlayerView;import androidx.media3.ui.PlayerControlView;
import org.json.*;import java.util.*;import java.util.concurrent.*;
public class PlayerActivity extends Activity {
    ExoPlayer player;PlayerView view;Program p;Store store;boolean active;boolean ended;ExecutorService executor=Executors.newSingleThreadExecutor();Handler handler=new Handler(Looper.getMainLooper());
    private int consumedNavigationKey=KeyEvent.KEYCODE_UNKNOWN;
    private boolean qualityLongPress;
    private TextView playbackInfoView;
    private AlertDialog playbackMenu;
    private String protocol="–";
    private CensorEngine censor;
    private TrackSelectionParameters subtitleDefaults;
    private String censorSubtitleUrl="";
    private boolean censorTimelineRequested;
    private void updateSubtitleAndCensor(){
        if(!active||player==null)return;
        SubtitleSettings.apply(player,view,store,subtitleDefaults);
        if(censor!=null)censor.configure();
        loadCensorTimeline();refreshPlaybackInfo();
    }
    private void loadCensorTimeline(){
        if(!active||!store.censorEnabled()||p.live||censorTimelineRequested||censorSubtitleUrl.isEmpty())return;
        censorTimelineRequested=true;final ExoPlayer instance=player;final String url=censorSubtitleUrl;
        executor.execute(()->{List<CensorRules.Cue> parsed=readCensorTimeline(url);
            runOnUiThread(()->{if(active&&player==instance&&censor!=null)censor.setTimeline(parsed);});});
    }
    private static List<CensorRules.Cue> readCensorTimeline(String url){
        if(url.isEmpty())return Collections.emptyList();
        try{return CensorRules.parseVtt(SvtApi.fetch(url));}catch(Exception e){return Collections.emptyList();}
    }
    private final Runnable infoTick=new Runnable(){public void run(){
        if(!active||player==null||!store.playbackInfo())return;
        updatePlaybackInfo();handler.postDelayed(this,1000);
    }};
    final Runnable tick=new Runnable(){public void run(){savePosition();if(active)handler.postDelayed(this,5000);}};
    @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);getWindow().getDecorView().setSystemUiVisibility(5894);store=new Store(this);try{p=Store.unpack(new JSONArray(getIntent().getStringExtra("program")).getJSONObject(0));}catch(Exception e){finish();return;}view=new PlayerView(this);view.setUseController(true);view.setShowSubtitleButton(false);configureControls();configureQualityControls();setContentView(view);}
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
    private int dp(float d){return (int)(d*getResources().getDisplayMetrics().density+.5f);}
    private void configureQualityControls(){
        LinearLayout buttons=view.findViewById(androidx.media3.ui.R.id.exo_basic_controls);
        View settings=view.findViewById(androidx.media3.ui.R.id.exo_settings);
        if(buttons!=null){
            Button quality=new Button(this);quality.setText("Meny");quality.setAllCaps(false);
            quality.setTextSize(14);quality.setTextColor(0xffffffff);quality.setMinWidth(0);quality.setMinimumWidth(0);
            quality.setPadding(dp(10),0,dp(10),0);quality.setFocusable(true);
            quality.setContentDescription("Bild, textning, censur och uppspelningsinformation");
            quality.setOnClickListener(v->showPlaybackMenu());
            int index=buttons.indexOfChild(settings);
            buttons.addView(quality,index<0?0:index,new LinearLayout.LayoutParams(-2,dp(48)));
        }
        playbackInfoView=new TextView(this);playbackInfoView.setTextSize(13);
        playbackInfoView.setTextColor(0xffffffff);playbackInfoView.setBackgroundColor(0xd0101820);
        playbackInfoView.setPadding(dp(12),dp(8),dp(12),dp(8));
        playbackInfoView.setFocusable(false);playbackInfoView.setClickable(false);
        playbackInfoView.setVisibility(View.GONE);
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.START);
        lp.setMargins(dp(18),dp(18),dp(18),0);view.addView(playbackInfoView,lp);
    }
    private void showPlaybackMenu(){
        if(!active||player==null||isFinishing()||playbackMenu!=null)return;
        hideControls();
        String[] options={"Bildkvalitet: "+store.videoQuality().label,
            (store.playbackInfo()?"Dölj":"Visa")+" teknisk uppspelningsinformation",
            "Textning: "+SubtitleSettings.MODES[store.subtitleMode()],"Censurverket: "+(store.censorEnabled()?"På":"Av")};
        playbackMenu=new AlertDialog.Builder(this).setTitle("Bild, textning och uppspelning")
            .setItems(options,(d,n)->{
                d.dismiss();
                if(n==0)showQualityDialog();
                else if(n==1){store.setPlaybackInfo(!store.playbackInfo());refreshPlaybackInfo();}
                else if(n==2)SubtitleSettings.show(this,store,this::updateSubtitleAndCensor);
                else CensorSettings.quick(this,store,this::updateSubtitleAndCensor);
            }).setNegativeButton("Stäng",null).create();
        trackPlaybackDialog(playbackMenu);
    }
    private void trackPlaybackDialog(AlertDialog dialog){
        playbackMenu=dialog;
        dialog.setOnDismissListener(d->{if(playbackMenu==dialog)playbackMenu=null;if(active)view.requestFocus();});
        dialog.show();
    }
    private void showQualityDialog(){
        if(!active||player==null||isFinishing())return;
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Bildkvalitet")
            .setSingleChoiceItems(VideoQuality.Mode.labels(),store.videoQuality().ordinal(),(d,n)->{
                VideoQuality.Mode mode=VideoQuality.Mode.values()[n];store.setVideoQuality(mode);
                PlaybackQuality.apply(player,mode);d.dismiss();refreshPlaybackInfo();
                Toast.makeText(this,mode.label,Toast.LENGTH_SHORT).show();
            }).setNegativeButton("Avbryt",null).create();
        trackPlaybackDialog(dialog);
    }
    private void refreshPlaybackInfo(){
        handler.removeCallbacks(infoTick);
        if(active&&player!=null&&store.playbackInfo()){
            playbackInfoView.setVisibility(View.VISIBLE);infoTick.run();
        }else playbackInfoView.setVisibility(View.GONE);
    }
    private static String decimal(double number){return String.format(new Locale("sv","SE"),"%.1f",number);}
    private void updatePlaybackInfo(){
        Format f=player.getVideoFormat();VideoSize size=player.getVideoSize();
        String resolution=size.width>0&&size.height>0?size.width+" × "+size.height:
            f!=null&&f.width>0&&f.height>0?f.width+" × "+f.height:"–";
        String fps=f!=null&&f.frameRate>0?decimal(f.frameRate)+" fps":"–";
        String bitrate=f!=null&&f.bitrate>0?decimal(f.bitrate/1000000.0)+" Mbit/s":"–";
        String codec=f!=null&&f.sampleMimeType!=null?f.sampleMimeType:"–";
        DecoderCounters counters=player.getVideoDecoderCounters();String dropped="–";
        if(counters!=null){counters.ensureUpdated();dropped=Integer.toString(counters.droppedBufferCount);}
        String state=player.getPlaybackState()==Player.STATE_BUFFERING?"Buffrar":player.isPlaying()?"Spelar":
            player.getPlaybackState()==Player.STATE_READY?"Pausad":player.getPlaybackState()==Player.STATE_ENDED?"Slut":"Väntar";
        playbackInfoView.setText("Bild: "+resolution+"  |  "+fps+"\n"+
            "Videospårets bitrate: "+bitrate+"\n"+
            "Format: "+codec+"  |  "+protocol+"\n"+
            "Buffert: "+decimal(player.getTotalBufferedDuration()/1000.0)+" s\n"+
            "Tappade bildrutor (avkodare): "+dropped+"\n"+
            "Läge: "+store.videoQuality().label+"  |  "+state+(store.censorEnabled()&&censor!=null?"\nCensurverket: "+censor.status():""));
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
            if(event.getAction()==KeyEvent.ACTION_UP){
                consumedNavigationKey=KeyEvent.KEYCODE_UNKNOWN;
                if(qualityLongPress&&!event.isCanceled()){qualityLongPress=false;showPlaybackMenu();}
                qualityLongPress=false;return true;
            }
            if(event.getAction()==KeyEvent.ACTION_DOWN&&event.getRepeatCount()>0){
                if(key==KeyEvent.KEYCODE_DPAD_CENTER||key==KeyEvent.KEYCODE_ENTER||key==KeyEvent.KEYCODE_NUMPAD_ENTER)qualityLongPress=true;
                return true;
            }
            consumedNavigationKey=KeyEvent.KEYCODE_UNKNOWN;
        }
        if(active&&player!=null&&(key==KeyEvent.KEYCODE_MENU||key==KeyEvent.KEYCODE_INFO)){
            if(event.getAction()==KeyEvent.ACTION_UP&&!event.isCanceled())showPlaybackMenu();
            return true;
        }
        if(active&&view!=null&&player!=null&&isNavigationKey(key)&&event.getAction()==KeyEvent.ACTION_DOWN&&event.getRepeatCount()==0){
            if(!view.isControllerFullyVisible()){
                qualityLongPress=false;consumedNavigationKey=key;view.showController();return true;
            }
            // Up from the central playback buttons hides the controls. Up from the
            // bottom bar still navigates normally, preserving subtitle/seek access.
            if(key==KeyEvent.KEYCODE_DPAD_UP&&focusInCenterControls()){
                qualityLongPress=false;consumedNavigationKey=key;hideControls();return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }
    @Override protected void onStart(){super.onStart();if(p==null)return;active=true;ended=false;protocol="–";qualityLongPress=false;consumedNavigationKey=KeyEvent.KEYCODE_UNKNOWN;view.setControllerShowTimeoutMs(store.playerHideMs());player=new ExoPlayer.Builder(this).build();view.setPlayer(player);view.requestFocus();ExoPlayer instance=player;
        subtitleDefaults=player.getTrackSelectionParameters();censorSubtitleUrl="";censorTimelineRequested=false;
        censor=new CensorEngine(this,handler,player,store);SubtitleSettings.apply(player,view,store,subtitleDefaults);censor.configure();
        final boolean prefetch=store.censorEnabled()&&!p.live;
        player.addListener(new Player.Listener(){
        @Override public void onCues(androidx.media3.common.text.CueGroup cues){if(active&&player==instance&&censor!=null)censor.onCues(cues);}
        @Override public void onIsPlayingChanged(boolean playing){if(active&&player==instance&&censor!=null)censor.playbackChanged();}
        @Override public void onPositionDiscontinuity(Player.PositionInfo oldPosition,Player.PositionInfo newPosition,int reason){if(active&&player==instance&&censor!=null)censor.seek();}
        @Override public void onTracksChanged(Tracks tracks){if(active&&player==instance)PlaybackQuality.apply(instance,store.videoQuality());}@Override public void onPlaybackStateChanged(int state){if(state==Player.STATE_ENDED&&!p.live){ended=true;if(!store.seen.contains(p.id))store.toggleSeen(p);store.prefs.edit().remove("pos_"+p.id).apply();}}@Override public void onPlayerError(PlaybackException e){fail("Uppspelningen misslyckades: "+e.getErrorCodeName());}});refreshPlaybackInfo();executor.execute(()->{try{JSONObject j=new SvtApi().metadata(p);JSONArray refs=SvtApi.arr(j,"videoReferences");String hls="",dash="",mp4="";for(int n=0;n<refs.length();n++){JSONObject r=refs.optJSONObject(n);if(r==null||r.has("drm")&&!r.isNull("drm"))continue;String u=SvtApi.str(r,"url");if(!u.startsWith("https://"))continue;String path=Uri.parse(u).getPath();if(path==null)continue;if(path.endsWith(".m3u8")&&hls.isEmpty())hls=u;else if(path.endsWith(".mpd")&&dash.isEmpty())dash=u;else if(path.endsWith(".mp4")&&mp4.isEmpty())mp4=u;}
        final String streamProtocol=!hls.isEmpty()?"HLS":!dash.isEmpty()?"DASH":"MP4";
        String url=SvtApi.first(hls,dash,mp4);if(url.isEmpty())throw new Exception("Ingen stödd videoström. Programmet kan vara rättighetsbegränsat.");MediaItem.Builder item=new MediaItem.Builder().setUri(url);if(!hls.isEmpty())item.setMimeType(MimeTypes.APPLICATION_M3U8);else if(!dash.isEmpty())item.setMimeType(MimeTypes.APPLICATION_MPD);
        List<MediaItem.SubtitleConfiguration> subs=new ArrayList<>();String preferredSubtitle="",fallbackSubtitle="";JSONArray a=SvtApi.arr(j,"subtitleReferences");if(a.length()==0)a=SvtApi.arr(j,"subtitles");for(int k=0;k<a.length();k++){JSONObject s=a.optJSONObject(k);if(s==null)continue;String u=SvtApi.str(s,"url");if(!u.startsWith("https://"))continue;String path=Uri.parse(u).getPath();if(path==null||!path.endsWith(".vtt"))continue;String lang=SvtApi.first(SvtApi.str(s,"language"),"sv");
            String normalizedLang=lang.toLowerCase(Locale.ROOT);
            if(preferredSubtitle.isEmpty()&&(normalizedLang.equals("sv")||normalizedLang.equals("swe")||normalizedLang.startsWith("sv-")))preferredSubtitle=u;
            if(fallbackSubtitle.isEmpty())fallbackSubtitle=u;
            subs.add(new MediaItem.SubtitleConfiguration.Builder(Uri.parse(u)).setMimeType(MimeTypes.TEXT_VTT).setLanguage(lang).build());}item.setSubtitleConfigurations(subs);
        final String subtitleUrl=SvtApi.first(preferredSubtitle,fallbackSubtitle);
        final List<CensorRules.Cue> parsed=prefetch?readCensorTimeline(subtitleUrl):Collections.emptyList();
        runOnUiThread(()->{if(!active||player!=instance||isFinishing())return;protocol=streamProtocol;censorSubtitleUrl=subtitleUrl;censorTimelineRequested=prefetch;
            player.setMediaItem(item.build());if(prefetch&&censor!=null)censor.setTimeline(parsed);else loadCensorTimeline();player.prepare();if(!p.live){long pos=store.prefs.getLong("pos_"+p.id,0);if(pos>0)player.seekTo(pos);}player.play();view.showController();});}catch(Exception e){runOnUiThread(()->{if(active&&player==instance)fail(e.getMessage());});}});handler.postDelayed(tick,5000);}
    void fail(String msg){if(isFinishing()||!active)return;if(censor!=null){censor.close();censor=null;}new AlertDialog.Builder(this).setTitle("Kan inte spela programmet").setMessage(msg).setPositiveButton("Tillbaka",(d,w)->finish()).setOnCancelListener(d->finish()).show();}
    void savePosition(){if(player!=null&&p!=null&&!p.live&&!ended&&player.getCurrentPosition()>0){store.prefs.edit().putLong("pos_"+p.id,player.getCurrentPosition()).apply();}}
    @Override protected void onStop(){active=false;qualityLongPress=false;consumedNavigationKey=KeyEvent.KEYCODE_UNKNOWN;
        handler.removeCallbacks(tick);handler.removeCallbacks(infoTick);if(playbackMenu!=null)playbackMenu.dismiss();
        if(censor!=null){censor.close();censor=null;}
        if(playbackInfoView!=null)playbackInfoView.setVisibility(View.GONE);savePosition();if(player!=null){view.setPlayer(null);player.release();player=null;}super.onStop();}
    @Override protected void onDestroy(){executor.shutdownNow();super.onDestroy();}
}
