(defun suma (a b)
  (cond
    ((null a) nil)
    (t (cons (+ (car a) (car b))
             (suma (cdr a) (cdr b))))))

(print(suma '(1 2 3) '(4 5 6)))
