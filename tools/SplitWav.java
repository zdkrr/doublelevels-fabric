import javax.sound.sampled.*;
import java.io.File;

public final class SplitWav {
    public static void main(String[] args) throws Exception {
        File input = new File(args[0]);
        File out = new File(args[1]);
        if (!out.exists() && !out.mkdirs()) throw new IllegalStateException("Cannot create " + out);
        AudioInputStream source = AudioSystem.getAudioInputStream(input);
        AudioFormat format = source.getFormat();
        String[] names = {"hover", "click", "purchase", "success", "error"};
        double[][] spans = {{0.0, 0.3}, {0.6, 0.9}, {1.2, 1.8}, {2.1, 3.0}, {3.4, 4.2}};
        for (int i = 0; i < names.length; i++) {
            long start = Math.round(spans[i][0] * format.getFrameRate());
            long frames = Math.round((spans[i][1] - spans[i][0]) * format.getFrameRate());
            try (AudioInputStream clip = new AudioInputStream(source, format, frames)) {
                AudioSystem.write(clip, AudioFileFormat.Type.WAVE, new File(out, names[i] + ".wav"));
            }
            // Reopen for the next non-overlapping slice.
            source.close();
            source = AudioSystem.getAudioInputStream(input);
            long skip = Math.round(spans[i][1] * format.getFrameRate());
            long skipped = 0;
            while (skipped < skip) {
                long n = source.skip(skip - skipped);
                if (n <= 0) break;
                skipped += n;
            }
        }
        source.close();
    }
}
