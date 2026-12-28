package info.xcharlottex.playerteams;

import java.util.HashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/** Things waiting for a yes, like invites. They run out after a while. */
final class Asks<K> {

    private final Map<K, Long> until = new HashMap<>();
    private final LongSupplier clock;

    Asks(LongSupplier clock) {
        this.clock = clock;
    }

    void add(K key, int seconds) {
        long now = clock.getAsLong();
        until.values().removeIf(end -> end < now);
        until.put(key, now + seconds * 1000L);
    }

    boolean waiting(K key) {
        Long end = until.get(key);
        return end != null && end >= clock.getAsLong();
    }

    /** True if it was still waiting. Either way it's gone now. */
    boolean take(K key) {
        boolean there = waiting(key);
        until.remove(key);
        return there;
    }
}
