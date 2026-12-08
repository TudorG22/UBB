package socialnetwork.utils.observer;

import java.util.ArrayList;
import java.util.List;

/** Shares observer registration between services. */
public abstract class ObservableSupport<E> implements Observable<E> {
    private final List<Observer<E>> observers = new ArrayList<>();

    @Override
    public void addObserver(Observer<E> observer) {
        if (!observers.contains(observer)) observers.add(observer);
    }

    @Override
    public void removeObserver(Observer<E> observer) {
        observers.remove(observer);
    }

    @Override
    public void notifyObservers(E event) {
        List.copyOf(observers).forEach(observer -> observer.update(event));
    }
}
