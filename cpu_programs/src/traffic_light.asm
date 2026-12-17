; 6800 Monitor ROM - Address Definitions

START       EQU $F000
CONVRT      EQU $F04D
OUTCH       EQU $F05F
REDIS       EQU $F064
DIGADD      EQU $F06A
CLRDIS      EQU $F070
DISPLAY     EQU $F082
WAIT_INPUT  EQU $F0A7

        org $0A00

        LDAA #22
        JSR DISPLAY
Menu:
        LDAA #0
        STAA $c200
        JSR WAIT_INPUT
        CMPA #0
        BEQ D0
        CMPA #1
        BEQ D1
        CMPA #2
        BEQ D2
        CMPA #3
        BEQ EXIT
        BRA MENU

EXIT:
        JSR CLRDIS
        jmp START

D0:
        LDAA #7
        STAA $c200
        JSR DELAY
        JSR DELAY
        JSR DELAY
        JMP Menu


D1:
        LDAA #4
        STAA $C200 ; Traffic light
        JSR DELAY
        JSR DELAY
        JSR DELAY
        LDAA #2
        STAA $c200
        JSR DELAY
        LDAA #1
        STAA $c200
        JSR DELAY
        JSR DELAY
        JSR DELAY
        JMP Menu
D2:
        LDAA #1
        STAA $c200
        JSR DELAY
        DEC $c200
        JSR DELAY
        INC $c200
        JSR DELAY
        DEC $c200
        JSR DELAY
        INC $c200
        JSR DELAY
        DEC $c200
        JMP Menu




DELAY:
        LDAB #0
B1:     
        LDAA #0
B2:
        INCA
        CMPA #255
        BNE B2

        INCB
        CMPB #255
        BNE B1
        RTS
