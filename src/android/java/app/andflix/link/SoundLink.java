package app.andflix.link;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.net.LocalSocket;
import android.os.Process;
import java.io.IOException;
import java.io.InputStream;

/** Plays the sound that debian/audio-pump sends. Chrome cannot see the delay added here, so buffers are short. */
public class SoundLink extends Link {
    private static final int RATE = 48_000;
    private static final int FRAME_BYTES = 4;
    private static final int CHUNK_BYTES = 1920;
    private static final int BUFFER_FRAMES = RATE * 60 / 1000;
    private static final int SILENCE_MS = 1500;

    public SoundLink(Context context) { super(context, "audio"); }

    @Override void serve(LocalSocket socket) throws IOException {
        Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO);
        AudioTrack track = createTrack();
        try {
            play(socket, track);
        } finally {
            track.release();
        }
    }

    private static void play(LocalSocket socket, AudioTrack track) throws IOException {
        InputStream in = socket.getInputStream();
        byte[] data = new byte[CHUNK_BYTES];
        int filled = 0;
        while (true) {
            int n = readOrRest(socket, in, track, data, filled);
            if (n < 0) return;
            filled += n;
            int whole = filled - filled % FRAME_BYTES;
            if (whole == 0) continue;
            if (track.getPlayState() != AudioTrack.PLAYSTATE_PLAYING) track.play();
            writeAll(track, data, whole);
            System.arraycopy(data, whole, data, 0, filled - whole);
            filled -= whole;
        }
    }

    // After a short silence the speaker may sleep until there is sound again.
    private static int readOrRest(LocalSocket socket, InputStream in, AudioTrack track, byte[] data, int filled) throws IOException {
        try {
            socket.setSoTimeout(SILENCE_MS);
            return in.read(data, filled, data.length - filled);
        } catch (IOException silence) {
            track.pause();
            track.flush();
            socket.setSoTimeout(0);
            return in.read(data, filled, data.length - filled);
        }
    }

    private static void writeAll(AudioTrack track, byte[] data, int size) throws IOException {
        for (int done = 0; done < size; ) {
            int n = track.write(data, done, size - done);
            if (n < 0) throw new IOException("AudioTrack error " + n);
            done += n;
        }
    }

    private static AudioTrack createTrack() {
        int channels = AudioFormat.CHANNEL_OUT_STEREO;
        int encoding = AudioFormat.ENCODING_PCM_16BIT;
        int minimum = AudioTrack.getMinBufferSize(RATE, channels, encoding);
        AudioTrack track = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE).build())
                .setAudioFormat(new AudioFormat.Builder().setSampleRate(RATE).setChannelMask(channels).setEncoding(encoding).build())
                .setBufferSizeInBytes(Math.max(minimum, BUFFER_FRAMES * FRAME_BYTES))
                .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                .build();
        track.setBufferSizeInFrames(BUFFER_FRAMES);
        return track;
    }
}
