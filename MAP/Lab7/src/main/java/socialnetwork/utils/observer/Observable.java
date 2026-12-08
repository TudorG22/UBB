package socialnetwork.utils.observer;

/** Registers observers interested in service changes. */
public interface Observable<E> {
    void addObserver(Observer<E> observer);
    void removeObserver(Observer<E> observer);
    void notifyObservers(E event);
}
