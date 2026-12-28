package dev.starcatchertestkit;

import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class CatchPlansTest {
    private final CatchPlans<String> plans = new CatchPlans<>();
    private final UUID a = UUID.randomUUID();
    private final UUID b = UUID.randomUUID();

    @Test void missedBiteDoesNotConsumeNext() {
        plans.set(a, "cod", false);
        assertEquals("cod", plans.peek(a).fish());
        assertEquals("cod", plans.select(a));
        assertNull(plans.select(a));
    }

    @Test void lockIsPerPlayerAndCanBeReplaced() {
        plans.set(a, "cod", true);
        plans.set(b, "salmon", false);
        assertEquals("cod", plans.select(a));
        assertEquals("salmon", plans.select(b));
        assertEquals("cod", plans.select(a));
        plans.set(a, "salmon", false);
        assertEquals("salmon", plans.select(a));
        assertNull(plans.select(a));
    }

    @Test void clearAndServerShutdownDiscardOutstandingPlans() {
        plans.set(a, "cod", true);
        plans.set(b, "salmon", true);
        plans.clear(a);
        assertNull(plans.select(a));
        assertNotNull(plans.peek(b));
        plans.reset();
        assertNull(plans.select(b));
    }
}
