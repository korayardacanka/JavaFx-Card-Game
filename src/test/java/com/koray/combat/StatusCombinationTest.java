package com.koray.combat;

import com.koray.core.DeckManager;
import com.koray.core.Game;
import com.koray.core.RewardSystem;
import com.koray.enemies.Enemy;
import com.koray.enemies.EnemyFactory;
import com.koray.events.EventBus;
import java.util.Arrays;
import java.util.Collection;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.junit.runners.Parameterized.Parameters;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Combinatorial test of one enemy turn: poison x burn x freeze x enemy HP x player shield.
 * Five two-valued factors would need 2^5 = 32 exhaustive cases; the first six rows below are a
 * pairwise (2-way) covering array that covers all 40 value pairs. The seventh row is an
 * additional risk-based case (poison + burn + low HP), a 3-way interaction (death by status
 * effects) that pairwise coverage alone does not guarantee. IDs: TC-SC-01 ... TC-SC-07.
 *
 * Factor values: poison 0 or 3 stacks, burn 0 or 2 stacks, freeze 0 or 1 turn,
 * enemy HP 4 (low) or 52 (high), player shield 0 or 20. The enemy attacks for 10.
 * Expected values come from an independent restatement of the rules, not from the production code.
 */
@RunWith(Parameterized.class)
public class StatusCombinationTest {

    @Parameters(name = "{index}: poison={0} burn={1} freeze={2} lowHp={3} shield={4}")
    public static Collection<Object[]> rows() {
        return Arrays.asList(new Object[][] {
            // poison, burn, freeze, hpHigh(1)/low(0), shield
            {0, 0, 0, 1, 0},
            {0, 2, 0, 0, 20},
            {0, 2, 1, 0, 0},
            {3, 0, 0, 1, 20},
            {3, 0, 1, 0, 0},
            {3, 2, 1, 1, 20},
            {3, 2, 0, 0, 0}   // risk-based extra row: poison + burn kill a low-HP enemy
        });
    }

    private final int poison;
    private final int burn;
    private final int freeze;
    private final int enemyStartHp;
    private final int shield;

    public StatusCombinationTest(int poison, int burn, int freeze, int hpHigh, int shield) {
        this.poison = poison;
        this.burn = burn;
        this.freeze = freeze;
        this.enemyStartHp = hpHigh == 1 ? 52 : 4;
        this.shield = shield;
    }

    @Test
    public void enemyTurnFollowsTheStatusAndAttackRules() {
        Game game = new Game();
        game.setEventBus(new EventBus());
        game.getEventBus().subscribe(new RewardSystem(game));
        Enemy enemy = EnemyFactory.createEnemy(1);
        enemy.takeDamage(enemy.getHp() - enemyStartHp);
        enemy.addPoison(poison);
        enemy.addBurn(burn);
        enemy.addFreeze(freeze);
        game.setEnemy(enemy);
        game.getPlayer().addShield(shield);
        CombatEngine engine = new CombatEngine(game, new DeckManager(game), new CombatListener() {});

        engine.endTurn();

        // Independent oracle.
        int hpAfterStatus = Math.max(0, Math.max(0, enemyStartHp - poison) - burn);
        boolean enemyDies = hpAfterStatus == 0;
        if (enemyDies) {
            assertEquals(2, game.getLevel());
            assertEquals(63, game.getPlayer().getGold());
            assertEquals(100, game.getPlayer().getHp());
            assertEquals(shield, game.getPlayer().getShield());
            return;
        }
        assertEquals(1, game.getLevel());
        assertTrue(enemy.isAlive());
        assertEquals(hpAfterStatus, enemy.getHp());
        assertEquals(Math.max(0, burn - 1), enemy.getBurnStacks());
        assertEquals(poison, enemy.getPoisonStacks());
        if (freeze > 0) {
            assertEquals(freeze - 1, enemy.getFreezeTurns());
            assertEquals(100, game.getPlayer().getHp());
            assertEquals(shield, game.getPlayer().getShield());
        } else if (shield > 0) {
            assertEquals(100, game.getPlayer().getHp());
            assertEquals(shield - 10, game.getPlayer().getShield());
        } else {
            assertEquals(90, game.getPlayer().getHp());
            assertEquals(0, game.getPlayer().getShield());
        }
        assertEquals(CombatEngine.BattleState.PLAYER_TURN, engine.getState());
        assertFalse(game.getPlayer().getHp() <= 0);
    }
}
