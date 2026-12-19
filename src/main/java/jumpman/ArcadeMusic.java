package jumpman;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

final class ArcadeMusic {
    private static final int RATE = 22_050;
    private static final int STEP_SAMPLES = RATE * 60 / 144 / 2;
    private static final AudioFormat FORMAT = new AudioFormat(RATE, 16, 1, true, false);
    // MIDI pitches for a short original loop. A zero is a rest.
    private static final int[] MELODY = {
        72, 0, 75, 79, 77, 75, 72, 0, 70, 0, 74, 77, 75, 74, 70, 0,
        68, 0, 72, 75, 77, 75, 72, 68, 67, 74, 77, 79, 77, 74, 71, 0,
        72, 0, 75, 79, 84, 82, 79, 0, 77, 0, 81, 84, 82, 81, 77, 0,
        79, 75, 72, 75, 77, 79, 82, 0, 83, 79, 74, 71, 72, 0, 67, 0
    };
    private static final int[] BASS = {48, 46, 44, 43, 48, 41, 44, 43};

    private volatile int volume;
    private volatile boolean focused = true;

    void start() {
        Thread.ofPlatform().daemon().name("Skupps music").start(this::play);
    }

    void setVolume(int volume) {
        this.volume = volume;
    }

    void setFocused(boolean focused) {
        this.focused = focused;
    }

    private void play() {
        try (SourceDataLine output = AudioSystem.getSourceDataLine(FORMAT)) {
            output.open(FORMAT, 4096);
            output.start();
            short[] melody = renderLoop();
            byte[] buffer = new byte[1024];
            int position = 0;
            while (true) {
                int gain = focused ? volume : 0;
                for (int i = 0; i < buffer.length; i += 2) {
                    int sample = melody[position] * gain / 100;
                    buffer[i] = (byte) sample;
                    buffer[i + 1] = (byte) (sample >> 8);
                    position = (position + 1) % melody.length;
                }
                if (output.write(buffer, 0, buffer.length) <= 0) {
                    return;
                }
            }
        } catch (LineUnavailableException | IllegalArgumentException ignored) {
            // The game can run on a device with no Java audio output.
        }
    }

    static short[] renderLoop() {
        short[] loop = new short[MELODY.length * STEP_SAMPLES];
        for (int step = 0; step < MELODY.length; step++) {
            int root = BASS[step / 8];
            int bass = step % 4 == 2 ? root + 7 : root;
            double leadFrequency = frequency(MELODY[step]);
            double bassFrequency = frequency(bass);
            for (int i = 0; i < STEP_SAMPLES; i++) {
                double time = i / (double) RATE;
                double attack = Math.min(1, i / 80.0);
                double release = Math.max(0, 1 - i / (STEP_SAMPLES * 0.88));
                double lead = pulse(time * leadFrequency, 0.25) * 5200 * release * release;
                double low = pulse(time * bassFrequency, 0.5) * 2500 * release;
                loop[step * STEP_SAMPLES + i] = (short) (attack * (lead + low));
            }
        }
        return loop;
    }

    private static double frequency(int note) {
        return note == 0 ? 0 : 440 * Math.pow(2, (note - 69) / 12.0);
    }

    private static double pulse(double phase, double duty) {
        if (phase == 0) {
            return 0;
        }
        return phase % 1 < duty ? 1 - duty : -duty;
    }
}
