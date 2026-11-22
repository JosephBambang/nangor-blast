package nangorblast.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Synchronous publish-subscribe channel (Observer pattern). Lets score, logging, and
 * power-up drops react to game events without the publisher knowing them.
 * Used only on the {@code game-loop} thread.
 */
public final class EventBus {

    /** Receives events of one type. */
    @FunctionalInterface
    public interface Listener<E extends GameEvent> {
        void on(E event);
    }

    private record Subscription<E extends GameEvent>(Class<E> type, Listener<? super E> listener) {
        void deliver(GameEvent event) {
            if (type.isInstance(event)) {
                listener.on(type.cast(event));
            }
        }
    }

    private final List<Subscription<?>> subscriptions = new ArrayList<>();

    /** Subscribes to events of {@code type} and its subtypes. */
    public <E extends GameEvent> void subscribe(Class<E> type, Listener<? super E> listener) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(listener, "listener");
        subscriptions.add(new Subscription<>(type, listener));
    }

    /** Delivers {@code event} to every matching listener, in subscription order. */
    public void publish(GameEvent event) {
        Objects.requireNonNull(event, "event");
        // Iterate over a copy: a listener may subscribe or publish while we deliver.
        for (Subscription<?> sub : List.copyOf(subscriptions)) {
            sub.deliver(event);
        }
    }

    /** Removes every listener. */
    public void clear() {
        subscriptions.clear();
    }
}
