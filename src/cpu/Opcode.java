public enum Opcode {
    // not used for now but we can use this later for more readability or something
    NOP(0x01);

    final int code;
    Opcode(int code) { this.code = code; }


}
