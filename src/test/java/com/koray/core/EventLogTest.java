package com.koray.core;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/** Equivalence-class tests for {@link EventLog} (null, empty and normal messages). IDs: TC-EL-01 ... TC-EL-06. */
public class EventLogTest {

    /** TC-EL-01: set() replaces earlier messages. */
    @Test
    public void setReplacesPreviousMessages() {
        EventLog log = new EventLog();
        log.set("first");
        log.set("second");
        assertEquals("second", log.toDisplayString());
        assertEquals(1, log.messages().size());
    }

    /** TC-EL-02: set(null) and set("") clear the log and add nothing. */
    @Test
    public void setWithNullOrEmptyMessageJustClears() {
        EventLog log = new EventLog();
        log.set("something");
        log.set(null);
        assertTrue(log.isEmpty());
        log.set("something");
        log.set("");
        assertTrue(log.isEmpty());
    }

    /** TC-EL-03: append() ignores null and empty messages. */
    @Test
    public void appendIgnoresNullAndEmptyMessages() {
        EventLog log = new EventLog();
        log.append(null);
        log.append("");
        assertTrue(log.isEmpty());
        log.append("one");
        assertFalse(log.isEmpty());
    }

    /** TC-EL-04: messages are joined by two spaces for display. */
    @Test
    public void displayStringJoinsMessagesWithTwoSpaces() {
        EventLog log = new EventLog();
        log.append("a");
        log.append("b");
        log.append("c");
        assertEquals("a  b  c", log.toDisplayString());
    }

    /** TC-EL-05: clear() empties the log. */
    @Test
    public void clearEmptiesTheLog() {
        EventLog log = new EventLog();
        log.append("a");
        log.clear();
        assertTrue(log.isEmpty());
        assertEquals("", log.toDisplayString());
    }

    /** TC-EL-06: messages() is an immutable snapshot. */
    @Test
    public void messagesReturnsAnImmutableSnapshot() {
        EventLog log = new EventLog();
        log.append("a");
        java.util.List<String> snapshot = log.messages();
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add("b"));
        log.append("b");
        assertEquals(1, snapshot.size());
        assertEquals(2, log.messages().size());
    }
}
