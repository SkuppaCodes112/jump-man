package jumpman;

import java.awt.GraphicsEnvironment;

final class Gamepad {
    static final int UP = 0x0001;
    static final int DOWN = 0x0002;
    static final int LEFT = 0x0004;
    static final int RIGHT = 0x0008;
    static final int START = 0x0010;
    static final int A = 0x1000;
    static final int B = 0x2000;
    static final int X = 0x4000;
    static final int Y = 0x8000;
    private static final int SUPPORTED = UP | DOWN | LEFT | RIGHT | START | A | B | X | Y;
    private static final int STICK_ENGAGE = 11_000;
    private static final int STICK_RELEASE = 7_849;
    private static final int TRIGGER_ENGAGE = 40;
    private static final int TRIGGER_RELEASE = 25;

    record Sample(int slot, int buttons, int stickX, int stickY, int rightTrigger) {
        static final Sample DISCONNECTED = new Sample(-1, 0, 0, 0, 0);
    }

    @FunctionalInterface
    interface Source {
        Sample poll();
    }

    record Frame(int held, int pressed, boolean lost) {
        static final Frame IDLE = new Frame(0, 0, false);

        boolean pressed(int button) {
            return (pressed & button) != 0;
        }

        boolean held(int button) {
            return (held & button) != 0;
        }

        int horizontal() {
            return direction(held, LEFT, RIGHT);
        }

        int vertical() {
            return direction(held, UP, DOWN);
        }
    }

    private final Source source;
    private int slot = -1;
    private int lastButtons;
    private int stickX;
    private int stickY;
    private boolean triggerDown;
    private boolean needsNeutral = true;

    Gamepad(Source source) {
        this.source = source;
    }

    static Gamepad system() {
        if (!GraphicsEnvironment.isHeadless() && System.getProperty("os.name").startsWith("Windows")) {
            try {
                var provider = Class.forName("jumpman.WindowsGamepad").asSubclass(Source.class);
                return new Gamepad(provider.getDeclaredConstructor().newInstance());
            } catch (ReflectiveOperationException | LinkageError unavailable) {
                // Older runtimes and machines without XInput can play with the keyboard.
            }
        }
        return new Gamepad(() -> Sample.DISCONNECTED);
    }

    Frame poll() {
        Sample sample = source.poll();
        if (sample.slot() != slot) {
            boolean lost = slot >= 0;
            slot = sample.slot();
            neutralize();
            if (lost) return new Frame(0, 0, true);
        }
        if (slot < 0) return Frame.IDLE;

        int held = sample.buttons() & SUPPORTED;
        stickX = axis(sample.stickX(), stickX);
        stickY = axis(sample.stickY(), stickY);
        if ((held & (LEFT | RIGHT)) == 0) held |= stickX < 0 ? LEFT : stickX > 0 ? RIGHT : 0;
        if ((held & (UP | DOWN)) == 0) held |= stickY > 0 ? UP : stickY < 0 ? DOWN : 0;
        triggerDown = sample.rightTrigger() >= (triggerDown ? TRIGGER_RELEASE : TRIGGER_ENGAGE);
        if (triggerDown) held |= X;
        if (needsNeutral) {
            needsNeutral = held != 0;
            return Frame.IDLE;
        }
        Frame frame = new Frame(held, held & ~lastButtons, false);
        lastButtons = held;
        return frame;
    }

    void neutralize() {
        needsNeutral = true;
        lastButtons = 0;
        stickX = 0;
        stickY = 0;
        triggerDown = false;
    }

    boolean connected() {
        return slot >= 0;
    }

    private static int direction(int buttons, int negative, int positive) {
        return ((buttons & positive) != 0 ? 1 : 0) - ((buttons & negative) != 0 ? 1 : 0);
    }

    private static int axis(int value, int previous) {
        int direction = Integer.signum(value);
        int threshold = direction == previous ? STICK_RELEASE : STICK_ENGAGE;
        return Math.abs(value) >= threshold ? direction : 0;
    }
}
