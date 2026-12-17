package device;

public interface Device {
    public int read(int addr);
    public void write(int addr, int value);
    default void load(int offset, int value) { write(offset, value); }
}
