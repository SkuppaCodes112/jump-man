package jumpman;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.invoke.MethodHandle;
import java.nio.file.Path;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_BYTE;
import static java.lang.foreign.ValueLayout.JAVA_INT;
import static java.lang.foreign.ValueLayout.JAVA_SHORT;

final class WindowsGamepad implements Gamepad.Source {
    // XINPUT_STATE is a DWORD packet number followed by a 12-byte XINPUT_GAMEPAD.
    private final MemorySegment buffer = Arena.ofAuto().allocate(16, 4);
    private final MethodHandle getState;
    private int currentSlot = -1;
    private long nextScan;

    WindowsGamepad() {
        String root = System.getenv("SystemRoot");
        if (root == null) throw new IllegalStateException("Windows system directory unavailable");
        Path system = Path.of(root, "System32");
        var symbol = findXInput(system, "xinput1_4.dll");
        if (symbol == null) symbol = findXInput(system, "xinput9_1_0.dll");
        if (symbol == null) throw new IllegalStateException("XInput library unavailable");
        getState = Linker.nativeLinker().downcallHandle(symbol, FunctionDescriptor.of(JAVA_INT, JAVA_INT, ADDRESS));
    }

    private static MemorySegment findXInput(Path directory, String dll) {
        try {
            return SymbolLookup.libraryLookup(directory.resolve(dll), Arena.global()).find("XInputGetState").orElse(null);
        } catch (IllegalArgumentException unavailable) {
            return null;
        }
    }

    @Override
    public Gamepad.Sample poll() {
        if (currentSlot >= 0) {
            if (read(currentSlot)) return sample(currentSlot);
            currentSlot = -1;
            nextScan = 0;
            return Gamepad.Sample.DISCONNECTED;
        }
        long now = System.nanoTime();
        if (nextScan != 0 && now - nextScan < 0) return Gamepad.Sample.DISCONNECTED;
        nextScan = now + 500_000_000L;
        for (int slot = 0; slot < 4; slot++) {
            if (read(slot)) {
                currentSlot = slot;
                return sample(slot);
            }
        }
        return Gamepad.Sample.DISCONNECTED;
    }

    private boolean read(int slot) {
        try {
            return (int) getState.invokeExact(slot, buffer) == 0;
        } catch (Throwable failure) {
            throw new IllegalStateException("Could not read XInput state", failure);
        }
    }

    private Gamepad.Sample sample(int slot) {
        return new Gamepad.Sample(slot, Short.toUnsignedInt(buffer.get(JAVA_SHORT, 4)),
                buffer.get(JAVA_SHORT, 8), buffer.get(JAVA_SHORT, 10), Byte.toUnsignedInt(buffer.get(JAVA_BYTE, 7)));
    }
}
