package com.koray.core;

import com.koray.enemies.Enemy;
import com.koray.enemies.EnemyFactory;
import com.koray.events.EnemyDeathEvent;
import com.koray.events.RelicEvent;
import com.koray.relics.RelicItem;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Tests for {@link RewardSystem}. IDs: TC-RW-01 ... TC-RW-04. */
public class RewardSystemTest {

    /** TC-RW-01: a normal enemy pays 10 + 3 x level gold (level 1 -> 13). */
    @Test
    public void normalEnemyAtLevelOnePays13Gold() {
        Game game = new Game();
        new RewardSystem(game).onEvent(new EnemyDeathEvent(EnemyFactory.createEnemy(1)));
        assertEquals(63, game.getPlayer().getGold());
        assertTrue(game.getEventLog().toDisplayString().contains("+13 gold"));
    }

    /** TC-RW-02: the normal reward scales with the current level (level 7 -> 31). */
    @Test
    public void normalRewardScalesWithLevel() {
        Game game = new Game();
        for (int i = 0; i < 6; i++) {
            game.advanceLevel();
        }
        new RewardSystem(game).onEvent(new EnemyDeathEvent(EnemyFactory.createEnemy(7)));
        assertEquals(50 + 31, game.getPlayer().getGold());
    }

    /** TC-RW-03: a boss pays a flat 50 gold regardless of the level. */
    @Test
    public void bossPaysAFlatFiftyGold() {
        Game game = new Game();
        Enemy boss = EnemyFactory.createEnemy(5);
        assertTrue(boss.isBoss());
        new RewardSystem(game).onEvent(new EnemyDeathEvent(boss));
        assertEquals(100, game.getPlayer().getGold());
        assertTrue(game.getEventLog().toDisplayString().contains("+50 gold"));
    }

    /** TC-RW-04: events other than enemy deaths do not change gold or the log. */
    @Test
    public void otherEventsAreIgnored() {
        Game game = new Game();
        RelicItem relic = new RelicItem("test", "test", 1) { };
        new RewardSystem(game).onEvent(new RelicEvent(relic));
        assertEquals(50, game.getPlayer().getGold());
        assertTrue(game.getEventLog().isEmpty());
    }
}
