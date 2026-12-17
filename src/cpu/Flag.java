package cpu;

public enum Flag {
    C(0), // Carry
    V(1), // Overflow
    Z(2), // Zero
    N(3), // Negative
    I(4), // Interrupt mask
    H(5); // Half carry

    public final int mask;

    Flag(int bit) {
        this.mask = 1 << bit;
    }
}
