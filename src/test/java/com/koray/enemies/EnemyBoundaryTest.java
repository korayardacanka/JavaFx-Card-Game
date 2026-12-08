package com.koray.enemies;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Boundary tests for {@link Enemy} damage and status processing. IDs: TC-EN-01 ... TC-EN-04. */
public class EnemyBoundaryTest {

    /** TC-EN-01: zero and negative damage are ignored. */
    @Test
    public void nonPositiveDamageIsIgnored() {
        Enemy enemy = EnemyFactory.createEnemy(1);
        int hp = enemy.getHp();
        enemy.takeDamage(0);
        enemy.takeDamage(-5);
        assertEquals(hp, enemy.getHp());
    }

    /** TC-EN-02: lethal boundary: HP-1 leaves the enemy alive, HP kills it. */
    @Test
    public void lethalBoundaryIsExactlyCurrentHp() {
        Enemy enemy = EnemyFactory.createEnemy(1);
        enemy.takeDamage(enemy.getHp() - 1);
        assertEquals(1, enemy.getHp());
        assertTrue(enemy.isAlive());
        enemy.takeDamage(1);
        assertEquals(0, enemy.getHp());
        assertFalse(enemy.isAlive());
    }

    /** TC-EN-03: without status effects the status log is empty and HP is untouched. */
    @Test
    public void noStatusEffectsProduceNoLog() {
        Enemy enemy = EnemyFactory.createEnemy(1);
        int hp = enemy.getHp();
        assertEquals("", enemy.processStatusEffects());
        assertEquals(hp, enemy.getHp());
    }

    /** TC-EN-04: burn decays by one stack per turn and never becomes negative. */
    @Test
    public void burnDecaysToZeroAndStaysThere() {
        Enemy enemy = EnemyFactory.createEnemy(1);
        enemy.addBurn(1);
        enemy.processStatusEffects();
        assertEquals(0, enemy.getBurnStacks());
        enemy.processStatusEffects();
        assertEquals(0, enemy.getBurnStacks());
    }
}
