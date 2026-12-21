package jumpman;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import jumpman.GameFeedback.Kind;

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

    private final ArrayBlockingQueue<Kind> pending = new ArrayBlockingQueue<>(16);
    private volatile int volume;
    private volatile int soundVolume;
    private record Signal(int track, int layers) {}
    private static final Signal NO_SIGNAL = new Signal(-1, -1);
    private static final Signal[] TOWER = {new Signal(0, 0), new Signal(0, 1), new Signal(0, 2), new Signal(0, 3)};
    private static final Signal[] ECHO = {new Signal(1, 0), new Signal(1, 1), new Signal(1, 2), new Signal(1, 3)};
    private volatile Signal signal = NO_SIGNAL;
    private volatile boolean focused = true;

    void start() {
        Thread.ofPlatform().daemon().name("Skupps music").start(this::play);
    }

    void setVolume(int volume) {
        this.volume = volume;
    }

    void setFocused(boolean focused) {
        this.focused = focused;
        if (!focused) {
            pending.clear();
        }
    }

    void setSoundVolume(int volume) {
        soundVolume = volume;
    }

    void setSignal(Level level, int chips) {
        if (level == Level.SIGNAL_TOWER) signal = TOWER[chips];
        else if (level == Level.ECHO_CORE) signal = ECHO[(chips * 3 + 2) / 5];
        else signal = NO_SIGNAL;
    }

    void playEffect(Kind cue) {
        if (focused && soundVolume > 0) {
            pending.offer(cue);
        }
    }

    private void play() {
        try (SourceDataLine output = AudioSystem.getSourceDataLine(FORMAT)) {
            output.open(FORMAT, 2048);
            output.start();
            short[] melody = renderLoop();
            short[][][] tracks = {renderSignalTower(), renderEchoCore()};
            short[][] effects = new short[Kind.values().length][];
            for (Kind kind : Kind.values()) {
                effects[kind.ordinal()] = renderEffect(kind);
            }
            List<Voice> voices = new ArrayList<>();
            double[][] layerGain = new double[tracks.length][4];
            byte[] buffer = new byte[512];
            double signalGain = 0;
            double musicGain = 0;
            int position = 0;
            while (true) {
                boolean audible = focused;
                double targetVolume = audible ? volume / 100.0 : 0;
                double effectGain = audible ? soundVolume / 100.0 : 0;
                Signal selected = signal;
                if (!audible) voices.clear();
                for (Kind cue; (cue = pending.poll()) != null;) {
                    if (audible && voices.size() < 8) voices.add(new Voice(effects[cue.ordinal()]));
                }
                for (int i = 0; i < buffer.length; i += 2) {
                    signalGain += ((selected.track() >= 0 ? 1 : 0) - signalGain) * 0.001;
                    musicGain += (targetVolume - musicGain) * 0.003;
                    double soundtrack = melody[position] * (1 - signalGain);
                    for (int track = 0; track < tracks.length; track++) {
                        for (int layer = 0; layer < tracks[track].length; layer++) {
                            double gain = layerGain[track][layer];
                            boolean enabled = selected.track() == track && layer <= selected.layers();
                            gain += ((enabled ? 1 : 0) - gain) * 0.002;
                            layerGain[track][layer] = gain;
                            soundtrack += tracks[track][layer][position] * gain * signalGain;
                        }
                    }
                    double mixed = soundtrack * musicGain;
                    for (int voice = voices.size() - 1; voice >= 0; voice--) {
                        Voice active = voices.get(voice);
                        mixed += active.samples[active.position++] * effectGain;
                        if (active.position == active.samples.length) voices.remove(voice);
                    }
                    int sample = Math.clamp((int) mixed, Short.MIN_VALUE, Short.MAX_VALUE);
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

    private static final class Voice {
        final short[] samples;
        int position;

        Voice(short[] samples) {
            this.samples = samples;
        }
    }

    static short[][] renderSignalTower() {
        return renderSignal(new int[]{45, 45, 48, 43, 45, 50, 48, 43},
                new int[]{69, 0, 72, 0, 74, 0, 0, 76, 72, 0, 69, 0, 67, 0, 0, 0}, false);
    }

    static short[][] renderEchoCore() {
        return renderSignal(new int[]{43, 43, 46, 41, 43, 48, 46, 41},
                new int[]{67, 0, 0, 70, 0, 0, 74, 0, 65, 0, 0, 69, 0, 0, 72, 0}, true);
    }

    private static short[][] renderSignal(int[] roots, int[] calls, boolean echo) {
        short[][] layers = new short[4][MELODY.length * STEP_SAMPLES];
        for (int step = 0; step < MELODY.length; step++) {
            double root = frequency(roots[step / 8]);
            double lead = frequency(calls[step % calls.length]);
            for (int i = 0; i < STEP_SAMPLES; i++) {
                double time = i / (double) RATE;
                double part = i / (double) STEP_SAMPLES;
                double edge = Math.min(1, Math.min(i, STEP_SAMPLES - 1 - i) / 96.0);
                int offset = step * STEP_SAMPLES + i;
                layers[0][offset] = (short) (1200 * edge * (wave(time * root) + 0.35 * wave(time * root * (echo ? 2 : 1.5))));
                if (step % (echo ? 4 : 2) == 0) {
                    double envelope = Math.exp(-part * 8) * edge;
                    layers[1][offset] = (short) (1600 * envelope * wave((42 + 55 * Math.exp(-time * 80)) * time));
                    layers[2][offset] = (short) (1550 * edge * (1 - part) * pulse(time * root / 2, 0.42));
                }
                if (lead > 0) {
                    layers[3][offset] = (short) (2100 * edge * (1 - part) * (1 - part)
                            * (wave(time * lead) + 0.2 * wave(time * lead * (echo ? 3 : 2))));
                }
            }
        }
        return layers;
    }

    static short[] renderEffect(Kind kind) {
        double start = switch (kind) {
            case JUMP -> 210;
            case LAND -> 105;
            case CHIP -> 580;
            case SIGNAL -> 524;
            case CLEAR -> 392;
            case LASER -> 760;
            case SENTRY -> 330;
            case KNOCKOUT -> 275;
            case TUNE -> 780;
        };
        double end = switch (kind) {
            case JUMP -> 430;
            case LAND -> 46;
            case CHIP -> 880;
            case SIGNAL -> 1048;
            case CLEAR -> 1175;
            case LASER -> 240;
            case SENTRY -> 65;
            case KNOCKOUT -> 86;
            case TUNE -> 620;
        };
        int milliseconds = switch (kind) {
            case JUMP, LASER -> 95;
            case LAND -> 70;
            case CHIP, SENTRY -> 145;
            case SIGNAL, KNOCKOUT -> 240;
            case CLEAR -> 320;
            case TUNE -> 45;
        };
        short[] effect = new short[RATE * milliseconds / 1000];
        int level = kind == Kind.TUNE ? 1250 : 3900;
        for (int i = 0; i < effect.length; i++) {
            double time = i / (double) RATE;
            double part = i / (double) (effect.length - 1);
            double phase = time * (start + (end - start) * part / 2);
            double envelope = Math.min(i / 48.0, 1) * (1 - part) * (1 - part);
            effect[i] = (short) (level * envelope * (wave(phase) + 0.24 * wave(2 * phase)));
        }
        return effect;
    }

    private static double wave(double phase) {
        return Math.sin(2 * Math.PI * phase);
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
