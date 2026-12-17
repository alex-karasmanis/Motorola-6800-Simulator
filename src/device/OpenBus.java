package device;

public class OpenBus implements Device {
    private final int value = 0xFF;
    public OpenBus() {}

    public int read(int addr) { return value; }
    public void write(int addr, int val) {}
}
