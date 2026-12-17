; 6800 Monitor ROM - Address Definitions

START       EQU $F000
CONVRT      EQU $F04D
OUTCH       EQU $F05F
REDIS       EQU $F064
DIGADD      EQU $F06A
CLRDIS      EQU $F070
DISPLAY     EQU $F082
WAIT_INPUT  EQU $F0A7

        org $0000
        
        JSR REDIS
        LDAA #9
        JSR CONVRT
        LDAB #0
D1:     ;Display all 9's to wait for the amount of num to add (0-15)
        CMPB #6
        BEQ D2
        JSR OUTCH
        JSR DIGADD
        INCB
        BRA D1

D2:       
        JSR WAIT_INPUT
        STAA $C500 ; contains the amout of num we want to add
        LDAB #0
        STAB $c501 ; Contains the results of the added num 
        JSR CLRDIS

D3:
        JSR REDIS
        LDAA $C500
        JSR DISPLAY
        LDAA $C500
        CMPA #0
        BEQ D4
        DECA
        STAA $c500
        JSR WAIT_INPUT
        LDAB $c501
        ABA
        STAA $c501
        BRA D3

        
D4:
        JSR REDIS
        LDAA $c501
        JSR DISPLAY

EXIT:
    LDAA #1
    JSR CONVRT
    JSR DIGADD
    JSR DIGADD
    JSR OUTCH
    JSR WAIT_INPUT ; Press a key to continue
    jmp START
