package dev.starcatchertestkit;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Server-thread state. Only selection consumes a one-shot plan, never a missed bite. */
final class CatchPlans<T> {
    record Plan<T>(T fish, boolean repeat) {}
    private final Map<UUID, Plan<T>> plans = new HashMap<>();

    void set(UUID player, T fish, boolean repeat) {
        plans.put(player, new Plan<>(fish, repeat));
    }

    Plan<T> peek(UUID player) {
        return plans.get(player);
    }

    T select(UUID player) {
        var plan = plans.get(player);
        if (plan == null) return null;
        if (!plan.repeat()) clear(player);
        return plan.fish();
    }

    void clear(UUID player) {
        plans.remove(player);
    }

    void reset() {
        plans.clear();
    }
}
