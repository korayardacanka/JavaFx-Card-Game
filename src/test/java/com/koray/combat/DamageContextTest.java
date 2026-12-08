package com.koray.combat;

import com.koray.enemies.Enemy;
import com.koray.enemies.EnemyFactory;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

/** Boundary and equivalence tests for {@link DamageContext}. IDs: TC-DC-01 ... TC-DC-05. */
public class DamageContextTest {

    /** TC-DC-01: a negative base damage is invalid. */
    @Test
    public void negativeBaseDamageIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new DamageContext(-1));
    }

    /** TC-DC-02: zero is the lowest valid base damage. */
    @Test
    public void zeroBaseDamageIsAccepted() {
        DamageContext context = new DamageContext(0);
        assertEquals(0, context.baseDamage());
        assertEquals(0, context.totalDamage());
    }

    /** TC-DC-03: zero and negative bonuses are ignored. */
    @Test
    public void nonPositiveBonusesAreIgnored() {
        DamageContext context = new DamageContext(10);
        context.addBonus(0);
        context.addBonus(-3);
        assertEquals(0, context.bonusDamage());
        assertEquals(10, context.totalDamage());
    }

    /** TC-DC-04: positive bonuses accumulate on top of the base damage. */
    @Test
    public void bonusesAccumulate() {
        DamageContext context = new DamageContext(10);
        context.addBonus(2);
        context.addBonus(3);
        assertEquals(5, context.bonusDamage());
        assertEquals(10, context.baseDamage());
        assertEquals(15, context.totalDamage());
    }

    /** TC-DC-05: only the bonus (not the base) is applied to the enemy, and only if it is positive. */
    @Test
    public void applyBonusDamageHitsTheEnemyOnlyForThePositiveBonus() {
        Enemy enemy = EnemyFactory.createEnemy(1);
        int hp = enemy.getHp();
        DamageContext context = new DamageContext(10);

        context.applyBonusDamage(enemy);
        assertEquals(hp, enemy.getHp());

        context.addBonus(7);
        context.applyBonusDamage(enemy);
        assertEquals(hp - 7, enemy.getHp());
    }
}
