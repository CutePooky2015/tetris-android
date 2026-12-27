package com.pookywu.tetris;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;

import java.util.HashMap;
import java.util.Map;

public final class SoundFx {
    private static final int RATE = 22050;
    private static final int FADE = Math.max(1, RATE * 6 / 1000);
    private static final int GAP = RATE * 8 / 1000;

    private final Map<String, short[]> samples = new HashMap<>();
    private final Handler handler;
    private final HandlerThread thread;
    private volatile boolean muted = false;
    private volatile boolean released = false;

    public SoundFx() {
        synth();
        thread = new HandlerThread("tetris-sfx");
        thread.start();
        handler = new Handler(thread.getLooper());
    }

    public boolean isMuted() {
        return muted;
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
    }

    public boolean toggleMute() {
        muted = !muted;
        return muted;
    }

    public void play(String name) {
        if (muted || released || name == null) return;
        final short[] data = samples.get(name);
        if (data == null) return;
        handler.post(new Runnable() {
            @Override
            public void run() {
                if (released || muted) return;
                try {
                    final AudioTrack track = new AudioTrack.Builder()
                            .setAudioAttributes(new AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_GAME)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                    .build())
                            .setAudioFormat(new AudioFormat.Builder()
                                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                    .setSampleRate(RATE)
                                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                    .build())
                            .setBufferSizeInBytes(data.length * 2)
                            .setTransferMode(AudioTrack.MODE_STATIC)
                            .build();
                    track.write(data, 0, data.length);
                    track.setVolume(1.0f);
                    track.play();
                    handler.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                track.stop();
                            } catch (Throwable ignored) {
                                // Ignore
                            }
                            track.release();
                        }
                    }, (data.length * 1000L / RATE) + 60);
                } catch (Throwable ignored) {
                    // Ignore
                }
            }
        });
    }

    public void release() {
        released = true;
        handler.removeCallbacksAndMessages(null);
        thread.quitSafely();
        samples.clear();
    }

    private void synth() {
        samples.put("move", synthSegment(320, 22, 10));
        samples.put("rotate", synthSegment(500, 28, 12));
        samples.put("hold", synthSegment(420, 40, 14));
        samples.put("lock", synthSegment(180, 45, 16));
        samples.put("drop", synthSegment(140, 60, 20));
        samples.put("clear", concat(
                synthSegment(523, 55, 18),
                synthSegment(659, 55, 18),
                synthSegment(784, 70, 20)
        ));
        samples.put("tetris", concat(
                synthSegment(523, 50, 18),
                synthSegment(659, 50, 18),
                synthSegment(784, 50, 18),
                synthSegment(1047, 90, 22)
        ));
        samples.put("comment", synthSegment(880, 35, 12));
        samples.put("over", concat(
                synthSegment(392, 90, 18),
                synthSegment(311, 90, 18),
                synthSegment(262, 110, 18),
                synthSegment(196, 160, 20)
        ));
    }

    private short[] synthSegment(int freq, int ms, int volPct) {
        int n = RATE * ms / 1000;
        short[] data = new short[n + GAP];
        for (int i = 0; i < n; i++) {
            double env = Math.min(1.0, Math.min(i / (double) FADE, (n - 1 - i) / (double) FADE));
            short v = (short) (32767 * (volPct / 100.0) * env * Math.sin(2 * Math.PI * freq * i / RATE));
            data[i] = v;
        }
        return data;
    }

    private short[] concat(short[]... arrays) {
        int totalLength = 0;
        for (short[] array : arrays) {
            totalLength += array.length;
        }
        short[] result = new short[totalLength];
        int offset = 0;
        for (short[] array : arrays) {
            System.arraycopy(array, 0, result, offset, array.length);
            offset += array.length;
        }
        return result;
    }
}
