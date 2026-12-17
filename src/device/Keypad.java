package device;

public class Keypad implements Device {
    private final java.util.concurrent.atomic.AtomicInteger currentKey = new java.util.concurrent.atomic.AtomicInteger(0xFF);

    // called by the GUI, key is 0x0 to 0xF
    public void setKey(int key, boolean pressed) {
        currentKey.updateAndGet(m -> pressed ? key : 0xFF);
    }

    public int read(int offset) {
        return currentKey.get();
    }

    public void write(int offset, int value) { /* keypad is read-only */ }
}
