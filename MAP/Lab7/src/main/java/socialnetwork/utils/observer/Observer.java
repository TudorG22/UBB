package socialnetwork.utils.observer;

/** Receives a service change notification. */
@FunctionalInterface
public interface Observer<E> {
    void update(E event);
}
