package se.stvplay.app;

/** Resolution preference and deterministic ranking of supported video formats. */
final class VideoQuality {
    enum Mode {
        AUTO("Automatisk",0), MAX("Högsta tillgängliga kvalitet",Integer.MAX_VALUE),
        P1080("1080p – Full HD",1080), P720("720p – HD",720), P576("576p – SD",576),
        P480("480p",480), P360("360p",360);
        final String label;
        final int height;
        Mode(String label,int height){this.label=label;this.height=height;}
        static Mode read(String value){
            if(value!=null)for(Mode mode:values())if(mode.name().equals(value))return mode;
            return AUTO;
        }
        static String[] labels(){
            Mode[] modes=values();String[] labels=new String[modes.length];
            for(int i=0;i<modes.length;i++)labels[i]=modes[i].label;
            return labels;
        }
    }
    static boolean eligible(Mode mode,int height){return mode==Mode.MAX||mode!=Mode.AUTO&&height>0;}
    // Prefer the highest resolution at or below the requested height. If none exists,
    // use the lowest known resolution above it. For MAX, rank all known sizes first.
    // Within a resolution, prefer more horizontal pixels, then higher declared bitrate.
    static boolean better(Mode mode,int width,int height,int bitrate,int bestWidth,int bestHeight,int bestBitrate){
        if(height>0&&bestHeight<=0)return true;
        if(height<=0&&bestHeight>0)return false;
        if(height>0&&bestHeight>0){
            boolean fits=height<=mode.height,bestFits=bestHeight<=mode.height;
            if(fits!=bestFits)return fits;
            if(height!=bestHeight)return fits?height>bestHeight:height<bestHeight;
        }
        if(width!=bestWidth)return width>bestWidth;
        return bitrate>bestBitrate;
    }
    private VideoQuality(){}
}
