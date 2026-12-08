package com.koray.enemies;

import com.koray.ui.UIConstants;
import javafx.scene.layout.Pane;
import javafx.scene.shape.Circle;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class EnemyPortraitFactoryTest {

    @Test
    public void createsPortraitsForEveryFamilyAndPhase() {
        for (int level = 1; level <= 20; level++) {
            Enemy enemy = EnemyFactory.createEnemy(level);
            Pane portrait = EnemyPortraitFactory.create(enemy);
            int family = enemy.getFamily();
            int phase = enemy.getPhase();
            int familyDetails = family == 0 ? 0 : family == 1 ? 1 : 2;
            int expectedChildren = 14 + phase - 1 + familyDetails
                + (enemy.isBoss() ? 1 : 0);

            assertEquals(UIConstants.ENEMY_SIZE, portrait.getPrefWidth(), 0.001);
            assertEquals(UIConstants.ENEMY_SIZE, portrait.getPrefHeight(), 0.001);
            assertEquals(expectedChildren, portrait.getChildren().size());
            assertEquals(phase + (family == 1 ? 1 : 0),
                portrait.getChildren().stream().filter(Circle.class::isInstance).count());
            assertTrue(portrait.getChildren().size() > 0);
        }
    }
}
