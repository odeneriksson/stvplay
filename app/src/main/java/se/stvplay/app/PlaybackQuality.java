package se.stvplay.app;

import androidx.media3.common.C;
import androidx.media3.common.Format;
import androidx.media3.common.TrackSelectionOverride;
import androidx.media3.common.TrackSelectionParameters;
import androidx.media3.common.Tracks;
import androidx.media3.exoplayer.ExoPlayer;

/** Override only video; leave the player's audio and subtitle selections alone. */
final class PlaybackQuality {
    static void apply(ExoPlayer player,VideoQuality.Mode mode){
        TrackSelectionParameters old=player.getTrackSelectionParameters();
        TrackSelectionParameters.Builder builder=old.buildUpon().clearOverridesOfType(C.TRACK_TYPE_VIDEO);
        if(mode!=VideoQuality.Mode.AUTO){
            Tracks.Group bestGroup=null;Format best=null;int bestIndex=-1;
            for(Tracks.Group group:player.getCurrentTracks().getGroups()){
                if(group.getType()!=C.TRACK_TYPE_VIDEO)continue;
                for(int i=0;i<group.length;i++){
                    if(!group.isTrackSupported(i))continue;
                    Format f=group.getTrackFormat(i);
                    if((f.roleFlags&C.ROLE_FLAG_TRICK_PLAY)!=0||!VideoQuality.eligible(mode,f.height))continue;
                    if(best==null||VideoQuality.better(mode,f.width,f.height,f.bitrate,best.width,best.height,best.bitrate)){
                        best=f;bestGroup=group;bestIndex=i;
                    }
                }
            }
            if(bestGroup!=null)builder.setOverrideForType(new TrackSelectionOverride(bestGroup.getMediaTrackGroup(),bestIndex));
        }
        TrackSelectionParameters updated=builder.build();
        // onTracksChanged may be invoked again when an override takes effect.
        if(!updated.equals(old))player.setTrackSelectionParameters(updated);
    }
    private PlaybackQuality(){}
}
