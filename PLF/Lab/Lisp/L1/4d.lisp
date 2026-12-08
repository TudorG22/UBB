(defun maxim (l)
  (cond
    ((null l) nil)
    ((numberp (car l))
     (let ((m (maxim (cdr l))))
       (if (null m)
           (car l)
           (max (car l) m))))
    (t (maxim (cdr l)))))

(print(maxim '(2 A (100 200) 7 3 B)))