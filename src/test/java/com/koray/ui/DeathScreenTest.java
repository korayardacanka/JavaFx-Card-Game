package com.koray.ui;

import com.koray.core.RunSummary;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.junit.BeforeClass;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class DeathScreenTest {

    @BeforeClass
    public static void startJavaFx() throws Exception {
        JavaFxTestSupport.start();
    }

    @Test
    public void createDisplaysRunSummaryRelicsAndBothActions() throws Exception {
        JavaFxTestSupport.runOnFxThread(() -> {
            int[] restarts = {0};
            int[] menuVisits = {0};
            RunSummary summary = new RunSummary(7, 42,
                java.util.List.of("Relic A", "Relic B"), 13);
            VBox root = DeathScreen.create(summary,
                () -> restarts[0]++, () -> menuVisits[0]++);
            VBox panel = (VBox) root.getChildren().get(0);

            assertEquals("☠", ((Label) panel.getChildren().get(0)).getText());
            assertEquals("YOUR RUN ENDS", ((Label) panel.getChildren().get(1)).getText());
            assertEquals("The road was hard. Your legend continues.",
                ((Label) panel.getChildren().get(2)).getText());

            HBox highlights = (HBox) panel.getChildren().get(3);
            assertEquals("LEVEL REACHED", statCaption(highlights, 0));
            assertEquals("7", statValue(highlights, 0));
            assertEquals("GOLD KEPT", statCaption(highlights, 1));
            assertEquals("42", statValue(highlights, 1));
            assertEquals("TOTAL CARDS", statCaption(highlights, 2));
            assertEquals("13", statValue(highlights, 2));
            assertEquals("RELICS COLLECTED",
                ((Label) panel.getChildren().get(4)).getText());
            assertEquals("Relic A   ·   Relic B",
                ((Label) panel.getChildren().get(5)).getText());

            HBox actions = (HBox) panel.getChildren().get(6);
            Button restart = (Button) actions.getChildren().get(0);
            Button menu = (Button) actions.getChildren().get(1);
            assertEquals("PLAY AGAIN", restart.getText());
            assertEquals("MAIN MENU", menu.getText());
            restart.fire();
            menu.fire();
            assertEquals(1, restarts[0]);
            assertEquals(1, menuVisits[0]);
        });
    }

    @Test
    public void createShowsEmptyRelicMessageWhenRunHasNoRelics() throws Exception {
        JavaFxTestSupport.runOnFxThread(() -> {
            RunSummary summary = new RunSummary(1, 0, java.util.List.of(), 0);
            VBox root = DeathScreen.create(summary, () -> {}, () -> {});
            VBox panel = (VBox) root.getChildren().get(0);

            assertEquals("No relics collected this run",
                ((Label) panel.getChildren().get(5)).getText());
        });
    }

    private static String statCaption(HBox highlights, int index) {
        VBox card = (VBox) highlights.getChildren().get(index);
        return ((Label) card.getChildren().get(0)).getText();
    }

    private static String statValue(HBox highlights, int index) {
        VBox card = (VBox) highlights.getChildren().get(index);
        return ((Label) card.getChildren().get(1)).getText();
    }
}
