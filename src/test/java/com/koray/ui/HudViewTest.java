package com.koray.ui;

import com.koray.core.Game;
import com.koray.enemies.EnemyFactory;
import com.koray.relics.RelicItem;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import org.junit.BeforeClass;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class HudViewTest {

    @BeforeClass
    public static void startJavaFx() throws InterruptedException {
        CountDownLatch started = new CountDownLatch(1);
        try {
            Platform.startup(started::countDown);
        } catch (IllegalStateException alreadyStarted) {
            started.countDown();
        }
        assertTrue(started.await(5, TimeUnit.SECONDS));
    }

    @Test
    public void updateDisplaysPlayerResourcesBossStatusesAndRelics() throws Exception {
        runOnFxThread(() -> {
            Game game = new Game();
            game.getPlayer().takeDamage(60);
            game.getPlayer().addShield(30);
            game.getPlayer().restoreEnergy(2);
            game.setEnemy(EnemyFactory.createEnemy(5));
            game.getEnemy().addPoison(2);
            game.getEnemy().addBurn(3);
            game.getEnemy().addFreeze(1);
            game.addOwnedRelic(new RelicItem("🔮 Test Relic", "A test relic", 10) {});
            HudView view = new HudView();

            view.update(game);

            VBox left = view.getLeftPanel();
            VBox right = view.getRightPanel();
            assertEquals("LEVEL 1", ((Label) view.getTopPanel().getChildren().get(0)).getText());
            assertEquals("❤  40 / 100", ((Label) left.getChildren().get(1)).getText());
            assertEquals(0.4, ((ProgressBar) left.getChildren().get(2)).getProgress(), 0.001);
            assertEquals("🛡  30", ((Label) left.getChildren().get(3)).getText());
            assertTrue(((Label) left.getChildren().get(3)).isVisible());
            assertEquals("⚡  Energy: 2 / 3", ((Label) left.getChildren().get(7)).getText());
            assertEquals("✦  Gold: 50", ((Label) left.getChildren().get(8)).getText());

            Label enemyLabel = (Label) right.getChildren().get(1);
            assertTrue(enemyLabel.getText().startsWith("⚠️  "));
            assertTrue(enemyLabel.getText().contains("❄ FROZEN"));
            assertEquals("☠ x2  🔥 x3  ❄ x1",
                ((Label) right.getChildren().get(5)).getText());

            FlowPane relics = (FlowPane) left.getChildren().get(12);
            assertEquals(1, relics.getChildren().size());
            assertEquals("🔮", ((Label) relics.getChildren().get(0)).getText());
        });
    }

    @Test
    public void updateHidesEmptyShieldAndShowsNoStatusesAtZeroHealth() throws Exception {
        runOnFxThread(() -> {
            Game game = new Game();
            game.getPlayer().takeDamage(100);
            HudView view = new HudView();

            view.update(game);

            VBox left = view.getLeftPanel();
            VBox right = view.getRightPanel();
            assertEquals(0, ((ProgressBar) left.getChildren().get(2)).getProgress(), 0.001);
            assertTrue(((ProgressBar) left.getChildren().get(2)).getStyle()
                .contains("#880000"));
            assertFalse(((Label) left.getChildren().get(3)).isVisible());
            assertFalse(((ProgressBar) left.getChildren().get(4)).isVisible());
            assertEquals("No active effects", ((Label) right.getChildren().get(5)).getText());
        });
    }

    private static void runOnFxThread(Runnable action) throws Exception {
        FutureTask<Void> task = new FutureTask<>(() -> {
            action.run();
            return null;
        });
        Platform.runLater(task);
        task.get(5, TimeUnit.SECONDS);
    }
}
