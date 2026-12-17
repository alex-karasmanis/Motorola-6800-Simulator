; Run from the monitor with key 3 (jumps to $0600)
; Turn CW to the 1st number, reverse CCW to the 2nd, reverse CW to the 3rd
; light shows red for locked, yellow for number accepted, and green for open
; display shows current lock number as one hex digit
; Shows "OPEn" when unlocked
; press any key to lock it again
;
; Hardware used:
;   $C300 ENC_POS   read: gray-coded position 0-255 (reading it acknowledges the IRQ)
;   $C301 ENC_STAT  read: bit7 = changed, bit0 = IRQ enabled / write: bit0 = IRQ enable
;   $C200 LIGHT     bit0 = red, bit1 = yellow, bit2 = green
;   $C100-$C105     7-seg digits, $C100 is the rightmost

; Monitor routines
WAIT_INPUT EQU $F0A7    ; waits for a key press + release, key in A

; Hardware
ENC_POS  EQU $C300
ENC_STAT EQU $C301
LIGHT    EQU $C200
RED      EQU $01
YELLOW   EQU $02
GREEN    EQU $04
DIGITS   EQU $C100

THRESH   EQU 5          ; raw positions you must rotate back before it counts as a reversal

IRQVEC   EQU $C4F0      ; RAM pointer the monitor's IRQ routine jumps to

; Variables
NEWPOS   EQU $C510      ; written by ISR: decoded position 0-255
CHANGED  EQU $C511      ; ISR sets to 1, main loop clears
EXTREME  EQU $C512      ; turning point: furthest position reached in the current direction
LASTDIR  EQU $C513      ; 0 = not moving yet, $01 = CW, $FF = CCW
STEP     EQU $C514      ; how many numbers entered correctly so far (0-3)
GTEMP    EQU $C515      ; GRAY2BIN scratch
CTEMP    EQU $C516      ; CHECKNUM: the number the user turned around on
HPTR     EQU $C518      ; HEXSEG: 2-byte pointer for the table lookup ($C518-$C519)

        ORG $0600

MAIN:
        SEI

        LDX #ISR
        STX IRQVEC          ; store position of this program's ISR routine in the address the monitor will look at

        LDAA ENC_POS        ; clears any pending change AND gets the start position
        JSR GRAY2BIN
        STAA NEWPOS
        JSR RELOCK          ; reset the lock state and show the position

        LDAA #$01           ; enable interrupts at the encoder
        STAA ENC_STAT
        CLI                 ; clear interrupt

; Main loop: sleep until the ISR says the dial moved
LOOP:
        TST CHANGED
        BNE HANDLE          ; a change came in while we were busy, don't sleep on it
        WAI
        BRA LOOP

HANDLE:
        CLR CHANGED
        JSR SHOWPOS

        ; d = NEWPOS - EXTREME (signed, mod 256 so wraparound past 0 works)
        LDAA NEWPOS
        SUBA EXTREME
        BEQ CHKLAST         ; back exactly on the turning point, nothing to do
        TST LASTDIR
        BEQ STARTING        ; haven't picked a direction yet
        BMI WASCCW

        ; was turning CW
        TSTA
        BPL EXTEND          ; still CW: push the turning point further
        BRA BACKWARD
WASCCW:
        TSTA
        BMI EXTEND          ; still CCW: push the turning point further

        ; LASTDIR changed, check if it's significant or just wobble
BACKWARD:
        BPL BACKABS         ; make A = |d| 
        NEGA
BACKABS:
        CMPA #THRESH
        BCS CHKLAST         ; ignore jitter less than THRESH
        LDAA EXTREME        ; real reversal: commit the number we turned around on
        JSR LOCKNUM
        JSR CHECKNUM        ; may trash A, B, X
        NEG LASTDIR         ; $01 <-> $FF
        BRA EXTEND          ; new turning point starts here

        ; very first movement: wait until it's more than a wobble
STARTING:
        LDAB #$01           ; assume CW
        TSTA
        BPL STARTABS
        LDAB #$FF           ; CCW
        NEGA                ; |d|
STARTABS:
        CMPA #THRESH
        BCS CHKLAST
        STAB LASTDIR

EXTEND:
        LDAA NEWPOS
        STAA EXTREME

        ; the last number opens as soon as you land on it
CHKLAST:
        LDAA STEP
        CMPA #3
        BEQ GOOPEN   ; (only if they turned around exactly on the 3rd number)
        CMPA #2
        BNE LOOP
        LDAA NEWPOS
        JSR LOCKNUM
        CMPA COMBO+2
        BNE LOOP
GOOPEN:
        JMP OPEN

; OPEN: green light and "OPEn" on the display until a key is pressed,
; then lock again. The ISR keeps running meanwhile, it just sets CHANGED
OPEN:
        LDAA #GREEN
        STAA LIGHT
        LDAA #$54           ; n
        STAA DIGITS
        LDAA #$79           ; E
        STAA DIGITS+1
        LDAA #$73           ; P
        STAA DIGITS+2
        LDAA #$3F           ; O
        STAA DIGITS+3
        JSR WAIT_INPUT
        JSR RELOCK
        JMP LOOP

; RELOCK: back to the start state, from wherever the dial is now
RELOCK:
        CLR CHANGED
        CLR LASTDIR
        CLR STEP
        LDAA NEWPOS
        STAA EXTREME        ; so the first turn doesn't give a huge fake delta
        LDAA #RED
        STAA LIGHT
        LDX #DIGITS         ; blank all 6 digits
        CLR 0,X
        CLR 1,X
        CLR 2,X
        CLR 3,X
        CLR 4,X
        CLR 5,X
        JSR SHOWPOS
        RTS

; LOCKNUM: A = position 0-255 in, A = lock number 0-F out (top 4 bits)
LOCKNUM:
        LSRA
        LSRA
        LSRA
        LSRA
        RTS

; SHOWPOS: show the current lock number as one hex digit. Trashes A, X
SHOWPOS:
        LDAA NEWPOS
        JSR LOCKNUM
        JSR HEXSEG
        STAA DIGITS
        RTS

; HEXSEG: A = 0-F in, A = segment pattern out. Trashes X
HEXSEG:
        LDX #HEXTAB
        STX HPTR
        ADDA HPTR+1
        STAA HPTR+1
        LDAA HPTR
        ADCA #0
        STAA HPTR
        LDX HPTR
        LDAA 0,X
        RTS

; CHECKNUM: A = number the user turned around on. Compare with COMBO[STEP]
;   match    -> INC STEP, light yellow
;   no match -> CLR STEP, light red (start over)
; Trashes A, B, X
CHECKNUM:
        STAA CTEMP
        JSR GETCOMBO
        CMPA CTEMP
        BNE CNFAIL
        INC STEP
        LDAA #YELLOW
        STAA LIGHT
        RTS
CNFAIL:
        CLR STEP
        LDAA #RED
        STAA LIGHT
        RTS

; GETCOMBO: returns A = COMBO[STEP]
; Trashes B, X
GETCOMBO:
        LDX #COMBO
        LDAB STEP
GCLOOP:
        BEQ GCDONE          ; Z from LDAB / DECB
        INX
        DECB
        BRA GCLOOP
GCDONE:
        LDAA 0,X
        RTS

; GRAY2BIN: A = gray code in, A = binary out
GRAY2BIN:
        TAB
        LSRA
        STAA GTEMP
        EORB GTEMP
        LSRA
        STAA GTEMP
        EORB GTEMP
        LSRA
        STAA GTEMP
        EORB GTEMP
        LSRA
        STAA GTEMP
        EORB GTEMP
        LSRA
        STAA GTEMP
        EORB GTEMP
        LSRA
        STAA GTEMP
        EORB GTEMP
        LSRA
        STAA GTEMP
        EORB GTEMP
        TBA                 ; result back in A
        RTS

; ISR - runs on every dial change, the main loop does the logic
; The CPU already pushed all registers, RTI restores them
ISR:
        LDAA ENC_POS
        JSR GRAY2BIN
        STAA NEWPOS
        LDAB #1
        STAB CHANGED
        RTI

; Data
COMBO:
        FCB $C, $3, $7      ; the combination, as shown on the display (0-F)

HEXTAB:
        FCB $3F, $06, $5B, $4F, $66, $6D, $7D, $07
        FCB $7F, $6F, $77, $7C, $39, $5E, $79, $71
