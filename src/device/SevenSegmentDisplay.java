package device;

import java.util.Arrays;

public class SevenSegmentDisplay implements Device {
    private int[] digits;
    private DisplayListener listener;


    public SevenSegmentDisplay() {
        digits = new int[6];
        Arrays.fill(digits, 0b00111111);
    }
    // The real display latches are write-only, so reads see open bus
    public int read(int addr) {
        return 0xFF;
    }
    // Offsets 0-5 select a digit; anything else in the mapped range is ignored
    public void write(int index, int value) {
        if (index < 0 || index >= digits.length) return;
        digits[index] = value & 0xFF;
        if (listener != null){
            listener.displayUpdated();
        }
    }
    public int[] getDigits() {
        return digits.clone();
    }
    public void reset() {
        Arrays.fill(digits, 0x3F);
        if (listener != null){
            listener.displayUpdated();
        }
    }

    public void setListener(DisplayListener listener) {
        this.listener = listener;
    }
}