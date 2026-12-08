package com.koray.ui;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.junit.BeforeClass;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class StartScreenTest {

    @BeforeClass
    public static void startJavaFx() throws Exception {
        JavaFxTestSupport.start();
    }

    @Test
    public void createBuildsStartScreenAndInvokesStartAction() throws Exception {
        JavaFxTestSupport.runOnFxThread(() -> {
            int[] starts = {0};
            VBox root = StartScreen.create(() -> starts[0]++);
            VBox titleCard = (VBox) root.getChildren().get(0);

            assertEquals("✦     ⚔     ✦",
                ((Label) titleCard.getChildren().get(0)).getText());
            assertEquals("A DECK-BUILDING ADVENTURE",
                ((Label) titleCard.getChildren().get(1)).getText());
            assertEquals("CARD GAME",
                ((Label) titleCard.getChildren().get(2)).getText());
            assertEquals("Build your deck. Face the unknown. Survive the run.",
                ((Label) titleCard.getChildren().get(3)).getText());

            HBox features = (HBox) titleCard.getChildren().get(4);
            assertEquals(3, features.getChildren().size());
            assertEquals("TACTICAL COMBAT", featureLabel(features, 0).getText());
            assertEquals("RARE RELICS", featureLabel(features, 1).getText());
            assertEquals("BUILD YOUR DECK", featureLabel(features, 2).getText());

            Button start = (Button) titleCard.getChildren().get(5);
            assertEquals("BEGIN YOUR RUN", start.getText());
            assertTrue(start.getMinWidth() >= 230);
            assertEquals("Press 1–7 to play cards  ·  E to end your turn",
                ((Label) titleCard.getChildren().get(6)).getText());

            start.fire();
            assertEquals(1, starts[0]);
        });
    }

    private static Label featureLabel(HBox features, int index) {
        VBox feature = (VBox) features.getChildren().get(index);
        return (Label) feature.getChildren().get(1);
    }
}
