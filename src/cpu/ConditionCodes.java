package cpu;

public class ConditionCodes {
    private int value = 0xC0;

    public boolean get(Flag flag) {
        return (value & flag.mask) != 0;
    }

    public void set(Flag flag, boolean enabled) {
        if (enabled) {
            value |= flag.mask;
        } else {
            value &= ~flag.mask;
        }
    }

    public int getValue() {
        return value;
    }

    public void setValue(int value) {
        this.value = (value & 0x3F) | 0xC0;
    }
}
