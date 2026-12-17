; 6800 Monitor ROM - Address Definitions

START       EQU $F000
CONVRT      EQU $F04D
OUTCH       EQU $F05F
REDIS       EQU $F064
DIGADD      EQU $F06A
CLRDIS      EQU $F070
DISPLAY     EQU $F082
WAIT_INPUT  EQU $F0A7



        ORG $0400
COUNTER  EQU $C500
DIRECTION EQU $C501
MAX_VAL EQU 100 ; Max val counter, can be changed later to accept user input
MAIN:
        JSR CLRDIS
        LDAA #0
        STAA COUNTER
        STAA DIRECTION ; 0 = UP, 1 = Down

DO:
        jsr REDIS
        LDAA COUNTER
        jsr DISPLAY
		JSR DELAY
        LDAA DIRECTION
        CMPA #1
        BEQ INCDOWN ; If direction is down, execute logic at inc down, other wise continue
INCUP:
        LDAA COUNTER
        INCA
        STAA COUNTER
        CMPA #MAX_VAL
        BEQ MAX
        BRA DO

INCDOWN:
        LDAA COUNTER
        DECA
        STAA COUNTER
        CMPA #0
        BEQ MIN
        BRA DO


MAX:
        LDAA DIRECTION
        inca
        STAA DIRECTION
        BRA DO
MIN:
        LDAA DIRECTION
        DECA
        STAA DIRECTION
        BRA DO
		
DELAY:
        LDAB #0
D1:     
        LDAA #0
D2:
        INCA
        CMPA #255
        BNE D2

        INCB
        CMPB #40
        BNE D1
        RTS


