package com.koray.enemies;

import com.koray.ui.JavaFxTestSupport;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import javafx.animation.PauseTransition;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;
import org.junit.BeforeClass;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class EnemyAnimationPlayerTest {

    @BeforeClass
    public static void startJavaFx() throws Exception {
        JavaFxTestSupport.start();
    }

    @Test
    public void attackAndHurtAnimationsResetViewAndInvokeCallbacks() throws Exception {
        StackPane view = new StackPane();
        EnemyAnimationPlayer player = new EnemyAnimationPlayer(view);
        AtomicInteger callbacks = new AtomicInteger();
        CountDownLatch attackFinished = new CountDownLatch(1);

        JavaFxTestSupport.runOnFxThread(() -> player.playAttack(() -> {
            callbacks.incrementAndGet();
            attackFinished.countDown();
        }));

        assertTrue(attackFinished.await(3, TimeUnit.SECONDS));
        JavaFxTestSupport.runOnFxThread(() -> assertViewReset(view));
        assertEquals(1, callbacks.get());

        CountDownLatch hurtFinished = new CountDownLatch(1);
        JavaFxTestSupport.runOnFxThread(() -> player.playHurt(() -> {
            callbacks.incrementAndGet();
            hurtFinished.countDown();
        }));

        assertTrue(hurtFinished.await(3, TimeUnit.SECONDS));
        JavaFxTestSupport.runOnFxThread(() -> assertViewReset(view));
        assertEquals(2, callbacks.get());
    }

    @Test
    public void deathAnimationInvokesCallbackAndStopRestoresView() throws Exception {
        StackPane view = new StackPane();
        EnemyAnimationPlayer player = new EnemyAnimationPlayer(view);
        CountDownLatch finished = new CountDownLatch(1);

        JavaFxTestSupport.runOnFxThread(() -> player.playDeath(finished::countDown));

        assertTrue(finished.await(3, TimeUnit.SECONDS));
        JavaFxTestSupport.runOnFxThread(() -> {
            assertEquals(0.0, view.getOpacity(), 0.02);
            assertEquals(42.0, view.getTranslateY(), 0.5);
            assertEquals(28.0, view.getRotate(), 0.5);
            assertEquals(0.55, view.getScaleX(), 0.02);
            assertEquals(0.55, view.getScaleY(), 0.02);

            player.stop();

            assertViewReset(view);
        });
    }

    @Test
    public void stoppingIdleAndFiniteAnimationsResetsAllTransforms() throws Exception {
        StackPane view = new StackPane();
        EnemyAnimationPlayer player = new EnemyAnimationPlayer(view);
        CountDownLatch finished = new CountDownLatch(1);

        JavaFxTestSupport.runOnFxThread(() -> {
            view.setTranslateX(12);
            view.setTranslateY(9);
            view.setRotate(6);
            view.setScaleX(0.8);
            view.setScaleY(0.7);
            view.setOpacity(0.6);
            player.playIdle();
            player.playAttack(null);

            PauseTransition waitForAttack = new PauseTransition(Duration.millis(600));
            waitForAttack.setOnFinished(event -> {
                player.playHurt(null);
                PauseTransition waitForHurt = new PauseTransition(Duration.millis(350));
                waitForHurt.setOnFinished(hurtEvent -> {
                    player.playDeath(null);
                    PauseTransition waitForDeath = new PauseTransition(Duration.millis(750));
                    waitForDeath.setOnFinished(deathEvent -> {
                        assertEquals(0.0, view.getOpacity(), 0.02);
                        player.stop();
                        assertViewReset(view);
                        finished.countDown();
                    });
                    waitForDeath.play();
                });
                waitForHurt.play();
            });
            waitForAttack.play();
        });

        assertTrue(finished.await(5, TimeUnit.SECONDS));
    }

    private static void assertViewReset(StackPane view) {
        assertEquals(0.0, view.getTranslateX(), 0.001);
        assertEquals(0.0, view.getTranslateY(), 0.001);
        assertEquals(0.0, view.getRotate(), 0.001);
        assertEquals(1.0, view.getScaleX(), 0.001);
        assertEquals(1.0, view.getScaleY(), 0.001);
        assertEquals(1.0, view.getOpacity(), 0.001);
    }
}
