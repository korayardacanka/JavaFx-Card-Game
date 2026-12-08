package com.koray.relics;

import com.koray.combat.DamageContext;
import com.koray.core.Game;
import com.koray.core.Player;
import com.koray.enemies.Enemy;
import com.koray.enemies.EnemyFactory;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Functional and boundary tests for the relic hooks. IDs: TC-RL-01 ... TC-RL-16.
 * Level-1 enemies have 52 HP (30% = 15.6 HP), a new player has 100/100 HP and 3 energy.
 */
public class RelicHooksTest {

    private static Enemy enemyWithHp(int hp) {
        Enemy enemy = EnemyFactory.createEnemy(1);
        enemy.takeDamage(enemy.getHp() - hp);
        return enemy;
    }

    /** TC-RL-01: Gold Pouch grants its amount every turn. */
    @Test
    public void goldRushAddsGoldEveryTurn() {
        Game game = new Game();
        RelicItem relic = new GoldRushRelic(3);
        relic.applyPassive(game.getPlayer(), game);
        relic.applyPassive(game.getPlayer(), game);
        assertEquals(56, game.getPlayer().getGold());
    }

    /** TC-RL-02: Regen Amulet heals but never above max HP. */
    @Test
    public void passiveHealRestoresHpUpToTheMaximum() {
        Game game = new Game();
        Player player = game.getPlayer();
        player.takeDamage(10);
        RelicItem relic = new PassiveHealRelic(5);
        relic.applyPassive(player, game);
        assertEquals(95, player.getHp());
        relic.applyPassive(player, game);
        relic.applyPassive(player, game);
        assertEquals(100, player.getHp());
    }

    /** TC-RL-03: Iron Skin stacks shield every turn. */
    @Test
    public void passiveShieldAddsShieldEveryTurn() {
        Game game = new Game();
        RelicItem relic = new PassiveShieldRelic(4);
        relic.applyPassive(game.getPlayer(), game);
        relic.applyPassive(game.getPlayer(), game);
        assertEquals(8, game.getPlayer().getShield());
    }

    /** TC-RL-04: Vital Stone raises max HP and current HP by the same amount. */
    @Test
    public void maxHpRelicRaisesMaxAndCurrentHp() {
        Game game = new Game();
        Player player = game.getPlayer();
        player.takeDamage(40);
        new MaxHpRelic(25).applyOnBuy(player, game);
        assertEquals(125, player.getMaxHp());
        assertEquals(85, player.getHp());
    }

    /** TC-RL-05: a relic that overrides nothing inherits harmless defaults. */
    @Test
    public void baseRelicHooksAreNoOps() {
        Game game = new Game();
        Player player = game.getPlayer();
        Enemy enemy = EnemyFactory.createEnemy(1);
        RelicItem relic = new RelicItem("Plain", "Does nothing", 12) { };
        DamageContext context = new DamageContext(10);

        assertTrue(relic.canPurchase(game));
        relic.applyOnBuy(player, game);
        relic.applyPassive(player, game);
        relic.onDamageTaken(player, enemy, game, 5);
        relic.addDamageBonus(player, enemy, game, context);
        relic.onEnemyDamaged(player, enemy, game, context);

        assertEquals("Plain", relic.name);
        assertEquals("Does nothing", relic.description);
        assertEquals(12, relic.price);
        assertEquals(100, player.getHp());
        assertEquals(50, player.getGold());
        assertEquals(0, context.bonusDamage());
        assertEquals(enemy.getMaxHp(), enemy.getHp());
        assertTrue(game.getEventLog().isEmpty());
    }

    /** TC-RL-06: Wrath Stone threshold with an even max HP (100): 49 triggers, 50 and 51 do not. */
    @Test
    public void wrathTriggersOnlyBelowHalfOfAnEvenMaxHp() {
        RelicItem relic = new WrathRelic(1);
        int[] hps = {49, 50, 51};
        int[] expectedEnergy = {4, 3, 3};
        for (int i = 0; i < hps.length; i++) {
            Game game = new Game();
            game.getPlayer().takeDamage(100 - hps[i]);
            relic.applyPassive(game.getPlayer(), game);
            assertEquals("hp " + hps[i], expectedEnergy[i], game.getPlayer().getEnergy());
        }
    }

    /** TC-RL-07: the Wrath Stone bonus equals its configured amount. */
    @Test
    public void wrathGrantsItsConfiguredBonusEnergy() {
        Game game = new Game();
        game.getPlayer().takeDamage(80);
        new WrathRelic(2).applyPassive(game.getPlayer(), game);
        assertEquals(5, game.getPlayer().getEnergy());
    }

    /**
     * TC-RL-08 (defect D2): with an odd max HP the relic must still trigger strictly below 50%.
     * At 62/125 HP (49.6%) integer division (125 / 2 = 62) made the old check 62 < 62 false.
     * 63/125 HP (50.4%) must not trigger.
     */
    @Test
    public void wrathThresholdIsExactForAnOddMaxHp() {
        RelicItem relic = new WrathRelic(1);

        Game below = new Game();
        below.getPlayer().increaseMaxHp(25);
        below.getPlayer().takeDamage(63);
        assertEquals(62, below.getPlayer().getHp());
        relic.applyPassive(below.getPlayer(), below);
        assertEquals(4, below.getPlayer().getEnergy());

        Game above = new Game();
        above.getPlayer().increaseMaxHp(25);
        above.getPlayer().takeDamage(62);
        assertEquals(63, above.getPlayer().getHp());
        relic.applyPassive(above.getPlayer(), above);
        assertEquals(3, above.getPlayer().getEnergy());
    }

    /** TC-RL-09: Executioner threshold: 15/52 HP (28.8%) triggers, 16/52 HP (30.8%) does not. */
    @Test
    public void executionerTriggersOnlyBelowThirtyPercentEnemyHp() {
        RelicItem relic = new ExecutionerRelic();
        Game game = new Game();

        DamageContext low = new DamageContext(10);
        relic.addDamageBonus(game.getPlayer(), enemyWithHp(15), game, low);
        assertEquals(5, low.bonusDamage());

        DamageContext high = new DamageContext(10);
        relic.addDamageBonus(game.getPlayer(), enemyWithHp(16), game, high);
        assertEquals(0, high.bonusDamage());
    }

    /** TC-RL-10: Executioner needs positive base damage. */
    @Test
    public void executionerIgnoresZeroBaseDamage() {
        Game game = new Game();
        DamageContext zero = new DamageContext(0);
        new ExecutionerRelic().addDamageBonus(game.getPlayer(), enemyWithHp(1), game, zero);
        assertEquals(0, zero.bonusDamage());
        assertTrue(game.getEventLog().isEmpty());
    }

    /** TC-RL-11: a base damage of 1 yields a truncated bonus of 0, so nothing is added or logged. */
    @Test
    public void executionerBonusIsTruncatedAndSmallBonusesAreNotLogged() {
        Game game = new Game();
        DamageContext one = new DamageContext(1);
        new ExecutionerRelic().addDamageBonus(game.getPlayer(), enemyWithHp(1), game, one);
        assertEquals(0, one.bonusDamage());
        assertTrue(game.getEventLog().isEmpty());

        DamageContext three = new DamageContext(3);
        new ExecutionerRelic().addDamageBonus(game.getPlayer(), enemyWithHp(1), game, three);
        assertEquals(1, three.bonusDamage());
        assertEquals(4, three.totalDamage());
    }

    /** TC-RL-12: Executioner logs the bonus it adds. */
    @Test
    public void executionerLogsItsBonus() {
        Game game = new Game();
        new ExecutionerRelic().addDamageBonus(game.getPlayer(), enemyWithHp(5), game, new DamageContext(10));
        assertTrue(game.getEventLog().toDisplayString().contains("+5 execute"));
    }

    /** TC-RL-13: Thorn Armor does not react to zero damage. */
    @Test
    public void thornIgnoresZeroDamage() {
        Game game = new Game();
        Enemy enemy = EnemyFactory.createEnemy(1);
        new ThornRelic(4).onDamageTaken(game.getPlayer(), enemy, game, 0);
        assertEquals(enemy.getMaxHp(), enemy.getHp());
        assertTrue(game.getEventLog().isEmpty());
    }

    /** TC-RL-14: Thorn Armor reflects its flat damage as soon as the damage taken is 1. */
    @Test
    public void thornReflectsFlatDamageForAnyPositiveHit() {
        Game game = new Game();
        Enemy enemy = EnemyFactory.createEnemy(1);
        new ThornRelic(4).onDamageTaken(game.getPlayer(), enemy, game, 1);
        assertEquals(enemy.getMaxHp() - 4, enemy.getHp());
        assertTrue(game.getEventLog().toDisplayString().contains("+4 reflected"));
    }

    /** TC-RL-15: reflected damage can kill the enemy and never drives HP below zero. */
    @Test
    public void thornCanKillTheEnemy() {
        Game game = new Game();
        Enemy enemy = enemyWithHp(3);
        new ThornRelic(100).onDamageTaken(game.getPlayer(), enemy, game, 1);
        assertEquals(0, enemy.getHp());
        assertTrue(!enemy.isAlive());
    }

    /** TC-RL-16: the boss relic pool offers three relics when called without an explicit Random. */
    @Test
    public void bossRelicOverloadWithoutRandomOffersThreeRelics() {
        List<RelicItem> offered = RelicFactory.bossRelics(5, new ArrayList<>());
        assertEquals(3, offered.size());
    }
}
