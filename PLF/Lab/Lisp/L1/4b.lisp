(defun atomi (l)
  (cond
    ((null l) nil)
    ((atom l) (list l))
    (t (append (atomi (car l))
               (atomi (cdr l))))))

(print(atomi '(((A B) C) (D E))))