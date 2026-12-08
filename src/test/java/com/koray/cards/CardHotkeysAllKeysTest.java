package com.koray.cards;

import java.util.Arrays;
import java.util.Collection;
import javafx.scene.input.KeyCode;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.junit.runners.Parameterized.Parameters;
import static org.junit.Assert.assertEquals;

/**
 * Equivalence-class / boundary test for {@link CardHotkeys}: every mapped key (DIGIT1-7, NUMPAD1-7)
 * and the keys just outside the mapped range (0, 8, 9) plus unrelated keys.
 * IDs: TC-HK-01 ... TC-HK-22.
 */
@RunWith(Parameterized.class)
public class CardHotkeysAllKeysTest {

    @Parameters(name = "{index}: {0} -> {1}")
    public static Collection<Object[]> keys() {
        return Arrays.asList(new Object[][] {
            {KeyCode.DIGIT1, 0}, {KeyCode.DIGIT2, 1}, {KeyCode.DIGIT3, 2}, {KeyCode.DIGIT4, 3},
            {KeyCode.DIGIT5, 4}, {KeyCode.DIGIT6, 5}, {KeyCode.DIGIT7, 6},
            {KeyCode.NUMPAD1, 0}, {KeyCode.NUMPAD2, 1}, {KeyCode.NUMPAD3, 2}, {KeyCode.NUMPAD4, 3},
            {KeyCode.NUMPAD5, 4}, {KeyCode.NUMPAD6, 5}, {KeyCode.NUMPAD7, 6},
            {KeyCode.DIGIT0, -1}, {KeyCode.DIGIT8, -1}, {KeyCode.DIGIT9, -1},
            {KeyCode.NUMPAD0, -1}, {KeyCode.NUMPAD8, -1}, {KeyCode.NUMPAD9, -1},
            {KeyCode.A, -1}, {KeyCode.ENTER, -1}
        });
    }

    private final KeyCode key;
    private final int expectedIndex;

    public CardHotkeysAllKeysTest(KeyCode key, int expectedIndex) {
        this.key = key;
        this.expectedIndex = expectedIndex;
    }

    @Test
    public void mapsKeyToTheExpectedHandIndex() {
        assertEquals(expectedIndex, CardHotkeys.handIndexFor(key));
    }
}
