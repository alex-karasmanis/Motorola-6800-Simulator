; 6800 Monitor ROM - Address Definitions

START       EQU $F000
CONVRT      EQU $F04D
OUTCH       EQU $F05F
REDIS       EQU $F064
DIGADD      EQU $F06A
CLRDIS      EQU $F070
DISPLAY     EQU $F082
WAIT_INPUT  EQU $F0A7


        org $0800

RESET:
        JSR CLRDIS
        LDAA #0
        STAA $c500 ;s1
        STAA $c501 ;s2
        STAA $c502 ;m1
        STAA $c503 ;m2
        STAA $c504 ;h1
        STAA $c505 ;h2
        JMP PRINT
SEC1:
        INC $c500
        LDAA $c500
        CMPA #10
        BNE PRINT
        LDAA #0 ; if equal reset to zero
        STAA $c500
SEC2:
        INC $c501
        LDAA $c501
        CMPA #6
        BNE PRINT
        LDAA #0
        STAA $c501
MIN1:
        INC $c502
        LDAA $c502
        CMPA #10
        BNE PRINT
        LDAA #0
        STAA $c502
MIN2:
        INC $c503
        LDAA $c503
        CMPA #6
        BNE PRINT
        LDAA #0
        STAA $c503
H1:
        INC $c504
        LDAA $c505
        CMPA #2
        BEQ H2
        LDAA $c504
        CMPA #10
        BNE PRINT
        LDAA #0
        STAA $c504
        INC $c505
        BRA PRINT

H2:
        LDAA $c504
        CMPA #4
        BNE PRINT
        LDAA #0
        STAA $c504
        STAA $c505



PRINT:
        JSR REDIS
        LDAA $c500
        JSR CONVRT
        JSR OUTCH
        JSR DIGADD
        LDAA $c501
        JSR CONVRT
        JSR OUTCH
        JSR DIGADD
        LDAA $c502
        JSR CONVRT
        ORAA #$80
        JSR OUTCH
        JSR DIGADD
        LDAA $c503
        JSR CONVRT
        JSR OUTCH
        JSR DIGADD
        LDAA $c504
        JSR CONVRT
        ORAA #$80
        JSR OUTCH
        JSR DIGADD
        LDAA $c505
        JSR CONVRT
        JSR OUTCH
        JSR DELAY
        JMP SEC1

DELAY:
        LDAB #0
D1:     
        LDAA #0
D2:
        INCA
        CMPA #255
        BNE D2

        INCB
        CMPB #215
        BNE D1
        RTS

