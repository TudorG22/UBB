isPrime(numar, div, bool):-
    numar % div == 0
    bool is 0.

isPrime(numar, div, bool):
    numar % div != 0
    div is div + 1
    isPrime(numar, div, bool)

isPrime(numar, div, bool):-
    numar == div 
    bool is 1.




isSecventa([], boolSec):-
    boolSec is 1.

isSecventa([h|t], boolSec):-
    isPrime(h, 2, bool) == 0
    boolSec is 0.

isSecventa([h|t], boolSec):-
    isSecventa([h|t1], boolSec)



elimina([], []):-
    


