(defun inversareAux (l acc)
  (cond
    ((null l) acc)
    ((atom (car l))
     (inversareAux (cdr l) (cons (car l) acc)))
    (t (append acc
               (list (inversareAux (car l) nil))
               (inversareAux (cdr l) nil)))))

(defun inversare (l)
  (inversareAux l nil))

(print (inversare '(a b c (d (e f) g h i))))