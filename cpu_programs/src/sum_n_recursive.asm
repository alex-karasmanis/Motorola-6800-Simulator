; 6800 Monitor ROM - Address Definitions

START       EQU $F000
CONVRT      EQU $F04D
OUTCH       EQU $F05F
REDIS       EQU $F064
DIGADD      EQU $F06A
CLRDIS      EQU $F070
DISPLAY     EQU $F082
WAIT_INPUT  EQU $F0A7


        org $0200

        JSR REDIS
        LDAA #8
        JSR CONVRT
        LDAB #0
D1:     ;Display all 8's to wait for the amount of num to add (0-15)
        CMPB #6
        BEQ D2
        JSR OUTCH
        JSR DIGADD
        INCB
        BRA D1

D2:
        JSR WAIT_INPUT
        STAA $c500 ; Cout down while entering
        STAA $c501 ; N maount of num to add
        LDX #$c510 ; Array start
        STX $c502 ;LDX stores at c502 and c503
        JSR CLRDIS
D3:
        JSR REDIS
        LDAA $c500
        JSR DISPLAY
        LDAB $c500
        CMPB #0
        BEQ D4
        JSR WAIT_INPUT
        LDX $c502
        STAA 0, X
        INX
        STX $c502
        DEC $c500
        BRA D3
D4:
        LDAB $c501 ; B = N
        LDX #$c510 ;X points to first num
        JSR SUM
        STAA $c504 ;result
        JSR REDIS
        JSR DISPLAY
        JMP EXIT
SUM:
        CMPB #0 ;Base case
        BNE SUM1
        CLRA
        RTS
SUM1:
        LDAA 0, X ;current num
        PSHA ;push on stack
        INX ;
        DECB
        JSR SUM ;Recursive call
        PULB ;Pull from stack and add
        ABA
        RTS


EXIT:
        LDAA #1
        JSR CONVRT
        JSR DIGADD
        JSR DIGADD
        JSR OUTCH
        JSR WAIT_INPUT ; Press a key to continue
        jmp START


