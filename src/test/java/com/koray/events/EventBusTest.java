package com.koray.events;

import com.koray.relics.RelicItem;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

/** Tests for the observer registry in {@link EventBus}. IDs: TC-EB-01 ... TC-EB-04. */
public class EventBusTest {

    private static GameEvent event() {
        return new RelicEvent(new RelicItem("test", "test", 1) { });
    }

    /** TC-EB-01: every subscribed observer receives a published event, in subscription order. */
    @Test
    public void publishNotifiesAllObserversInOrder() {
        EventBus bus = new EventBus();
        List<String> calls = new ArrayList<>();
        bus.subscribe(e -> calls.add("first"));
        bus.subscribe(e -> calls.add("second"));
        bus.publish(event());
        assertEquals(List.of("first", "second"), calls);
    }

    /** TC-EB-02: after unsubscribe an observer is no longer notified. */
    @Test
    public void unsubscribedObserversAreNotNotified() {
        EventBus bus = new EventBus();
        List<String> calls = new ArrayList<>();
        Observer first = e -> calls.add("first");
        bus.subscribe(first);
        bus.subscribe(e -> calls.add("second"));
        bus.unsubscribe(first);
        bus.publish(event());
        assertEquals(List.of("second"), calls);
    }

    /** TC-EB-03: clearObservers removes everyone; publishing with no observers is harmless. */
    @Test
    public void clearObserversRemovesEveryone() {
        EventBus bus = new EventBus();
        List<String> calls = new ArrayList<>();
        bus.subscribe(e -> calls.add("x"));
        bus.clearObservers();
        bus.publish(event());
        assertEquals(0, calls.size());
    }

    /** TC-EB-04: an observer that unsubscribes itself during publish does not break delivery. */
    @Test
    public void observerMayUnsubscribeItselfWhilePublishing() {
        EventBus bus = new EventBus();
        List<String> calls = new ArrayList<>();
        Observer[] self = new Observer[1];
        self[0] = e -> {
            calls.add("once");
            bus.unsubscribe(self[0]);
        };
        bus.subscribe(self[0]);
        bus.subscribe(e -> calls.add("other"));
        bus.publish(event());
        bus.publish(event());
        assertEquals(List.of("once", "other", "other"), calls);
    }
}
