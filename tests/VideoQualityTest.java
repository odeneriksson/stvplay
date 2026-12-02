package se.stvplay.app;

public final class VideoQualityTest {
    private static final VideoQuality.Mode MAX=VideoQuality.Mode.MAX, HD=VideoQuality.Mode.P720;
    private static boolean better(VideoQuality.Mode mode,int height,int rate,int bestHeight,int bestRate){
        return VideoQuality.better(mode,height*16/9,height,rate,bestHeight*16/9,bestHeight,bestRate);
    }
    public static void main(String[] args){
        assert VideoQuality.Mode.read("MAX")==MAX;
        assert VideoQuality.Mode.read("P720")==HD;
        assert VideoQuality.Mode.read("invalid")==VideoQuality.Mode.AUTO;
        assert VideoQuality.Mode.read(null)==VideoQuality.Mode.AUTO;
        assert !VideoQuality.eligible(VideoQuality.Mode.AUTO,1080);
        assert !VideoQuality.eligible(HD,-1);
        assert VideoQuality.eligible(MAX,-1);
        assert VideoQuality.eligible(HD,1080);
        assert better(MAX,1080,4000000,720,6000000);
        assert !better(MAX,720,6000000,1080,4000000);
        assert better(MAX,1080,6000000,1080,4000000);
        assert better(HD,720,2000000,1080,6000000);
        assert better(HD,576,2000000,1080,6000000);
        assert better(HD,720,2000000,576,4000000);
        assert better(HD,1080,4000000,2160,8000000);
        assert !better(HD,2160,8000000,1080,4000000);
        assert better(MAX,720,1000000,-1,9000000);
        assert !better(MAX,-1,9000000,720,1000000);
        assert better(MAX,-1,2000000,-1,1000000);
        assert VideoQuality.better(MAX,1920,1080,3000000,1440,1080,5000000);
        assert !better(HD,720,2000000,720,2000000);
        assert VideoQuality.Mode.labels().length==7;
        System.out.println("22 bildkvalitetstester OK");
    }
}
