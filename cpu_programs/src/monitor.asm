        ORG $F000

START:  ; Start of the startup code
    LDS #$BFFF
	JSR REDIS
	JSR CLRDIS
WAITKEY:
        LDAA $C000
        CMPA #$FF
        BEQ WAITKEY ; Nothing pushed, wait
RELEASE:
        LDAB $C000
        CMPB #$FF
        BNE RELEASE ; Wait until key is released


; A contains the value of the key
        CMPA #0
        BEQ PROG_0
        CMPA #1
        BEQ PROG_1
        CMPA #2
        BEQ PROG_2
        CMPA #3
        BEQ PROG_3
        CMPA #4
        BEQ PROG_4
		CMPA #5
		BEQ PROG_5
        BRA WAITKEY

PROG_0:
        jmp $0000

PROG_1:
        jmp $0200

PROG_2:
        jmp $0400

PROG_3:
        jmp $0600

PROG_4:
        jmp $0800
PROG_5:
	jmp $0A00



SEG_TABLE: ; Lookup table for 7 segment display
        FCB $3F ; 0
        FCB $06 ; 1
        FCB $5B ; 2
        FCB $4F ; 3
        FCB $66 ; 4
        FCB $6D ; 5
        FCB $7D ; 6
        FCB $07 ; 7
        FCB $7F ; 8
        FCB $6F ; 9

CONVRT: ; Subroutine to convert the number from accumulator A to the 7 segment representation. Output in accumulator A
        LDX #SEG_TABLE
        STX $C400 ; Store X ($C400 = High byte, $C401 = Low byte)
        ADDA $C401 ; Add low byte (table address) to A (offset)
        STAA $C401 ; Save new low byte (table address + offset A)
        LDX $C400 ; Load address + offset. Overflow logic not handled as there will be no overflow with the current memory map
        LDAA 0, X ; Load contents of X (The segment pattern)
        RTS ; Return from subroutine

OUTCH: ; Subroutine to display a raw binary pattern from accumulator A to the 7 segment display
        LDX $F0 ; Load display address to X
        STAA 0, X ; Write accumulator A to display
        RTS

REDIS: ; A subroutine to reset $F0 to the base address of the 7 segment display
        LDX #$C100 ; 7 Segment Display
        STX $F0 ; Store base address of 7 segment display in $F0
        RTS

DIGADD: ; A subroutine to increment the address stored at $F0
        LDX $F0
        INX
        STX $F0
        RTS

CLRDIS: ; Set all hexadecimal digits to display 0
        LDAA #$3F
        LDX #$C100
        STAA 0, X ; Store value at accumulator A to
        STAA 1, X
        STAA 2, X
        STAA 3, X
        STAA 4, X
        STAA 5, X
        RTS

DISPLAY: ; Show A (0-255) as three digits
        LDAB #3
        STAB $C403    ; digits left to write
NEXT:
        LDAB #0        ; quotient
DIV10:
        CMPA #10
        BCS DIGIT
        SUBA #10
        INCB
        BRA DIV10
DIGIT:
        STAB $C402      ; save quotient
        JSR CONVRT
        JSR OUTCH
        JSR DIGADD
        LDAA $C402      ; quotient becomes the next number
        DEC $C403
        BNE NEXT
        RTS


WAIT_INPUT: ; Subrountie programs could use to wait for input from keypad
        LDAA $C000 ; Acc A contains val if key pressed otherwise nothing
        CMPA #$FF
        BEQ WAIT_INPUT
RELEASE2:
        LDAB $C000
        CMPB #$FF
        BNE RELEASE2
        RTS


IRQSTUB: ;IRQ lands here, jump to handler user program put in $C4F0
        LDX $C4F0
        JMP 0,X

    ORG $FFF8 ;
    FDB IRQSTUB


    ORG $FFFE ; Store the start address in the reset vector
    FDB START