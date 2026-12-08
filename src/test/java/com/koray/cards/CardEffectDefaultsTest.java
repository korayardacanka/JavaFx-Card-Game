package com.koray.cards;

import com.koray.core.Player;
import com.koray.enemies.Enemy;
import com.koray.enemies.EnemyFactory;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Tests for the default methods of {@link CardEffect} and for {@link FreezeEffect}. IDs: TC-CE-01 ... TC-CE-03. */
public class CardEffectDefaultsTest {

    /** TC-CE-01: an effect that only implements the abstract methods inherits neutral defaults. */
    @Test
    public void defaultIconColorAndDirectDamageAreNeutral() {
        CardEffect minimal = new CardEffect() {
            @Override public String describe() { return "minimal"; }
            @Override public void apply(Player player, Enemy enemy) { enemy.takeDamage(1); }
        };
        assertEquals("", minimal.icon());
        assertEquals("", minimal.color());
        assertFalse(minimal.isDirectDamage());
        Enemy enemy = EnemyFactory.createEnemy(1);
        int hp = enemy.getHp();
        minimal.apply(new Player(), enemy);
        assertEquals(hp - 1, enemy.getHp());
    }

    /** TC-CE-02: freeze adds turns to the enemy and describes singular/plural correctly. */
    @Test
    public void freezeEffectAddsTurnsAndPluralizesItsDescription() {
        Enemy enemy = EnemyFactory.createEnemy(1);
        new FreezeEffect(1).apply(new Player(), enemy);
        assertEquals(1, enemy.getFreezeTurns());
        new FreezeEffect(2).apply(new Player(), enemy);
        assertEquals(3, enemy.getFreezeTurns());
        assertEquals("Freeze for 1 turn", new FreezeEffect(1).describe());
        assertEquals("Freeze for 2 turns", new FreezeEffect(2).describe());
        assertFalse(new FreezeEffect(1).isDirectDamage());
    }

    /** TC-CE-03: the shop offers between one and four cards when called without an explicit Random. */
    @Test
    public void shopCardsOverloadWithoutRandomReturnsOneToFourCards() {
        int size = CardFactory.shopCards(1, new Player()).size();
        assertTrue(size >= 1 && size <= 4);
    }
}
