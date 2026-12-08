package com.koray.combat;

import com.koray.cards.Card;
import com.koray.cards.CardFactory;
import com.koray.cards.DamageEffect;
import com.koray.cards.ShieldEffect;
import com.koray.core.DeckManager;
import com.koray.core.Game;
import com.koray.core.RewardSystem;
import com.koray.enemies.Enemy;
import com.koray.enemies.EnemyFactory;
import com.koray.events.EventBus;
import com.koray.relics.GoldRushRelic;
import com.koray.relics.MaxHpRelic;
import com.koray.relics.PassiveShieldRelic;
import com.koray.relics.ThornRelic;
import com.koray.relics.VampireRelic;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Branch-oriented (structural) tests for {@link CombatEngine}, written from the JaCoCo gap analysis.
 * IDs: TC-CB-01 ... TC-CB-28. A level-1 enemy has 52 HP and 10 attack; a new player has 100 HP,
 * 50 gold and 3 energy; a level-1 kill pays 13 gold.
 */
public class CombatEngineBranchTest {

    /** Listener that counts the callbacks and completes animations immediately. */
    private static class CountingListener implements CombatListener {
        int enemyHit, statusHit, enemyAttack, playerHurt, playerDeath, newTurn, defeated, enemyDeath;
        final List<String> logs = new ArrayList<>();
        @Override public void onEnemyHit() { enemyHit++; }
        @Override public void onEnemyStatusHit(Runnable done) { statusHit++; done.run(); }
        @Override public void onEnemyAttack(Runnable done) { enemyAttack++; done.run(); }
        @Override public void onPlayerHurt(Runnable done) { playerHurt++; done.run(); }
        @Override public void onPlayerDeath() { playerDeath++; }
        @Override public void onNewTurn() { newTurn++; }
        @Override public void onEnemyDefeated() { defeated++; }
        @Override public void onEnemyDeath(Enemy enemy, Runnable done) { enemyDeath++; done.run(); }
        @Override public void onLog(String message) { logs.add(message); }
    }

    private static Game newGame() {
        Game game = new Game();
        game.setEventBus(new EventBus());
        game.getEventBus().subscribe(new RewardSystem(game));
        game.setEnemy(EnemyFactory.createEnemy(1));
        return game;
    }

    private static Enemy enemyWithHp(int level, int hp) {
        Enemy enemy = EnemyFactory.createEnemy(level);
        enemy.takeDamage(enemy.getHp() - hp);
        return enemy;
    }

    private static Card card(String name, int cost, int damage) {
        return CardFactory.make(name, cost, 1, 1, new DamageEffect(damage));
    }

    private static CombatEngine engine(Game game, CombatListener listener) {
        return new CombatEngine(game, new DeckManager(game), listener);
    }

    private static void fillDeck(Game game, int cards) {
        for (int i = 0; i < cards; i++) {
            game.getPlayer().addToDeck(card("Deck" + i, 1, 1));
        }
    }

    // ── playCard ──────────────────────────────────────────────────────────

    /** TC-CB-01: a null listener is replaced by a no-op listener. */
    @Test
    public void nullListenerIsReplacedByANoOpListener() {
        Game game = newGame();
        Card strike = card("Strike", 1, 10);
        game.getPlayer().addToHand(strike);
        CombatEngine engine = new CombatEngine(game, new DeckManager(game), null);
        engine.playCard(strike);
        assertEquals(42, game.getEnemy().getHp());
    }

    /** TC-CB-02: cards cannot be played outside the player's turn. */
    @Test
    public void cardIsRejectedOutsideThePlayersTurn() {
        Game game = newGame();
        Card strike = card("Strike", 1, 10);
        game.getPlayer().addToHand(strike);
        CombatEngine engine = engine(game, new CountingListener());
        engine.setState(CombatEngine.BattleState.ENEMY_TURN);

        engine.playCard(strike);

        assertEquals(52, game.getEnemy().getHp());
        assertEquals(3, game.getPlayer().getEnergy());
        assertTrue(game.getPlayer().getHand().contains(strike));
    }

    /** TC-CB-03: a dead player cannot play cards. */
    @Test
    public void deadPlayerCannotPlayCards() {
        Game game = newGame();
        Card strike = card("Strike", 1, 10);
        game.getPlayer().addToHand(strike);
        game.getPlayer().takeDamage(100);
        CombatEngine engine = engine(game, new CountingListener());

        engine.playCard(strike);

        assertEquals(52, game.getEnemy().getHp());
        assertTrue(game.getPlayer().getHand().contains(strike));
    }

    /** TC-CB-04: energy boundary: cost 4 with 3 energy is rejected, cost 3 is accepted. */
    @Test
    public void cardCostBoundaryIsEnergyPlusOne() {
        Game game = newGame();
        Card tooExpensive = card("Too expensive", 4, 10);
        Card exact = card("Exact", 3, 10);
        game.getPlayer().addToHand(tooExpensive);
        game.getPlayer().addToHand(exact);
        CombatEngine engine = engine(game, new CountingListener());

        engine.playCard(tooExpensive);
        assertEquals(3, game.getPlayer().getEnergy());
        assertEquals(52, game.getEnemy().getHp());
        assertTrue(game.getPlayer().getHand().contains(tooExpensive));

        engine.playCard(exact);
        assertEquals(0, game.getPlayer().getEnergy());
        assertEquals(42, game.getEnemy().getHp());
    }

    /** TC-CB-05: a card that deals no damage triggers neither the hit callback nor lifesteal. */
    @Test
    public void nonDamageCardSkipsHitCallbackAndDamageRelics() {
        Game game = newGame();
        game.getPlayer().takeDamage(20);
        game.addOwnedRelic(new VampireRelic(0.20));
        Card shield = CardFactory.make("Shield", 1, 1, 1, new ShieldEffect(5));
        game.getPlayer().addToHand(shield);
        CountingListener listener = new CountingListener();

        engine(game, listener).playCard(shield);

        assertEquals(0, listener.enemyHit);
        assertEquals(5, game.getPlayer().getShield());
        assertEquals(80, game.getPlayer().getHp());
    }

    /** TC-CB-06: a damage card triggers the hit callback exactly once. */
    @Test
    public void damageCardTriggersTheHitCallbackOnce() {
        Game game = newGame();
        Card strike = card("Strike", 1, 10);
        game.getPlayer().addToHand(strike);
        CountingListener listener = new CountingListener();

        engine(game, listener).playCard(strike);

        assertEquals(1, listener.enemyHit);
    }

    // ── endTurn / enemy turn ──────────────────────────────────────────────

    /** TC-CB-07: ending the turn is ignored while an animation is running. */
    @Test
    public void endTurnIsIgnoredWhileAnimating() {
        Game game = newGame();
        CountingListener listener = new CountingListener();
        CombatEngine engine = engine(game, listener);
        engine.setState(CombatEngine.BattleState.ANIMATING);

        engine.endTurn();

        assertEquals(100, game.getPlayer().getHp());
        assertEquals(CombatEngine.BattleState.ANIMATING, engine.getState());
        assertEquals(0, listener.enemyAttack);
    }

    /** TC-CB-08: poison that does not kill triggers the status-hit animation, then the attack. */
    @Test
    public void survivingPoisonTriggersStatusHitThenEnemyAttack() {
        Game game = newGame();
        game.getEnemy().addPoison(3);
        CountingListener listener = new CountingListener();
        CombatEngine engine = engine(game, listener);

        engine.endTurn();

        assertEquals(49, game.getEnemy().getHp());
        assertEquals(1, listener.statusHit);
        assertEquals(1, listener.enemyAttack);
        assertEquals(90, game.getPlayer().getHp());
        assertEquals(1, listener.playerHurt);
        assertEquals(CombatEngine.BattleState.PLAYER_TURN, engine.getState());
    }

    /** TC-CB-09: without status effects there is no status-hit animation. */
    @Test
    public void noStatusEffectsMeansNoStatusHit() {
        Game game = newGame();
        CountingListener listener = new CountingListener();
        CombatEngine engine = engine(game, listener);

        engine.endTurn();

        assertEquals(0, listener.statusHit);
        assertEquals(1, listener.enemyAttack);
        assertEquals(90, game.getPlayer().getHp());
        assertEquals(CombatEngine.BattleState.PLAYER_TURN, engine.getState());
        assertEquals(1, listener.newTurn);
    }

    /** TC-CB-10: a frozen enemy skips its attack and loses one freeze turn. */
    @Test
    public void frozenEnemySkipsItsAttack() {
        Game game = newGame();
        game.getEnemy().addFreeze(2);
        CountingListener listener = new CountingListener();
        CombatEngine engine = engine(game, listener);

        engine.endTurn();

        assertEquals(100, game.getPlayer().getHp());
        assertEquals(1, game.getEnemy().getFreezeTurns());
        assertEquals(0, listener.enemyAttack);
        assertEquals(0, listener.playerHurt);
        assertEquals(1, listener.newTurn);
        assertEquals(CombatEngine.BattleState.PLAYER_TURN, engine.getState());
    }

    /** TC-CB-11: shield that absorbs the whole attack means no hurt animation and no thorn reflection. */
    @Test
    public void fullyAbsorbedAttackIsNotAHit() {
        Game game = newGame();
        game.getPlayer().addShield(50);
        game.addOwnedRelic(new ThornRelic(4));
        CountingListener listener = new CountingListener();

        engine(game, listener).endTurn();

        assertEquals(100, game.getPlayer().getHp());
        assertEquals(40, game.getPlayer().getShield());
        assertEquals(0, listener.playerHurt);
        assertEquals(1, listener.enemyAttack);
        assertEquals(52, game.getEnemy().getHp());
    }

    /** TC-CB-12: an unabsorbed attack triggers the hurt animation and thorn reflection. */
    @Test
    public void unabsorbedAttackTriggersHurtAndThorn() {
        Game game = newGame();
        game.addOwnedRelic(new ThornRelic(4));
        CountingListener listener = new CountingListener();

        engine(game, listener).endTurn();

        assertEquals(90, game.getPlayer().getHp());
        assertEquals(1, listener.playerHurt);
        assertEquals(48, game.getEnemy().getHp());
    }

    /** TC-CB-13: thorn reflection can kill a (non-frozen) attacking enemy, which still pays the reward. */
    @Test
    public void thornCanKillAnAttackingEnemy() {
        Game game = newGame();
        game.setEnemy(enemyWithHp(1, 3));
        game.addOwnedRelic(new ThornRelic(5));
        CountingListener listener = new CountingListener();
        CombatEngine engine = engine(game, listener);

        engine.endTurn();

        assertEquals(90, game.getPlayer().getHp());
        assertEquals(2, game.getLevel());
        assertEquals(63, game.getPlayer().getGold());
        assertEquals(1, listener.enemyAttack);
        assertEquals(1, listener.enemyDeath);
        assertEquals(CombatEngine.BattleState.PLAYER_TURN, engine.getState());
    }

    /**
     * TC-CB-28: defensive path. If the enemy is dead by the time the (possibly asynchronous) status-hit
     * animation finishes, a frozen enemy must still be handled as a death and not as an attack.
     * This path is not reachable through normal play, only through a listener that finishes late.
     */
    @Test
    public void enemyKilledDuringTheStatusAnimationIsStillRewarded() {
        Game game = newGame();
        game.getEnemy().addPoison(3);
        game.getEnemy().addFreeze(1);
        CountingListener listener = new CountingListener() {
            @Override public void onEnemyStatusHit(Runnable done) {
                statusHit++;
                game.getEnemy().takeDamage(1000);
                done.run();
            }
        };
        CombatEngine engine = engine(game, listener);

        engine.endTurn();

        assertEquals(2, game.getLevel());
        assertEquals(63, game.getPlayer().getGold());
        assertEquals(100, game.getPlayer().getHp());
        assertEquals(CombatEngine.BattleState.PLAYER_TURN, engine.getState());
    }

    // ── rerollHand ────────────────────────────────────────────────────────

    /** TC-CB-14: rerolling is ignored outside the player's turn. */
    @Test
    public void rerollIsIgnoredOutsideThePlayersTurn() {
        Game game = newGame();
        game.getPlayer().addToHand(card("A", 1, 1));
        CountingListener listener = new CountingListener();
        CombatEngine engine = engine(game, listener);
        engine.setState(CombatEngine.BattleState.ENEMY_TURN);

        engine.rerollHand();

        assertEquals(50, game.getPlayer().getGold());
        assertTrue(listener.logs.isEmpty());
    }

    /** TC-CB-15: rerolling an empty hand is refused and logged. */
    @Test
    public void rerollWithAnEmptyHandIsRefusedAndLogged() {
        Game game = newGame();
        CountingListener listener = new CountingListener();

        engine(game, listener).rerollHand();

        assertEquals(50, game.getPlayer().getGold());
        assertEquals(List.of("There are no cards in hand to reroll."), listener.logs);
    }

    private Game rerollGame(int gold, CountingListener listener, int[] out) {
        Game game = newGame();
        game.getPlayer().spendGold(50 - gold);
        game.getPlayer().addToHand(card("Old", 1, 1));
        fillDeck(game, 5);
        engine(game, listener).rerollHand();
        out[0] = game.getPlayer().getGold();
        return game;
    }

    /** TC-CB-16: gold boundary for rerolling: 9 gold is refused. */
    @Test
    public void rerollWithNineGoldIsRefused() {
        CountingListener listener = new CountingListener();
        int[] gold = new int[1];
        Game game = rerollGame(9, listener, gold);
        assertEquals(9, gold[0]);
        assertEquals("Old", game.getPlayer().getHand().get(0).getName());
        assertTrue(listener.logs.get(0).startsWith("Not enough gold"));
    }

    /** TC-CB-17: gold boundary for rerolling: exactly 10 gold is accepted and leaves 0. */
    @Test
    public void rerollWithExactlyTenGoldIsAccepted() {
        CountingListener listener = new CountingListener();
        int[] gold = new int[1];
        Game game = rerollGame(10, listener, gold);
        assertEquals(0, gold[0]);
        assertEquals(1, game.getPlayer().getHand().size());
        assertFalse("Old".equals(game.getPlayer().getHand().get(0).getName()));
        assertEquals("Old", game.getPlayer().getDiscard().get(0).getName());
    }

    /** TC-CB-18: gold boundary for rerolling: 11 gold is accepted and leaves 1. */
    @Test
    public void rerollWithElevenGoldLeavesOneGold() {
        int[] gold = new int[1];
        rerollGame(11, new CountingListener(), gold);
        assertEquals(1, gold[0]);
    }

    /** TC-CB-19: rerolling never loses or duplicates cards. */
    @Test
    public void rerollConservesTheTotalCardCountAndHandSize() {
        Game game = newGame();
        game.getPlayer().addToHand(card("H1", 1, 1));
        game.getPlayer().addToHand(card("H2", 1, 1));
        game.getPlayer().addToHand(card("H3", 1, 1));
        fillDeck(game, 6);
        int total = game.getPlayer().getTotalCardCount();

        engine(game, new CountingListener()).rerollHand();

        assertEquals(total, game.getPlayer().getTotalCardCount());
        assertEquals(3, game.getPlayer().getHand().size());
    }

    // ── drawing and new turn ──────────────────────────────────────────────

    /** TC-CB-20: missing cards are only drawn during the player's turn. */
    @Test
    public void missingCardsAreNotDrawnOutsideThePlayersTurn() {
        Game game = newGame();
        fillDeck(game, 10);
        CombatEngine engine = engine(game, new CountingListener());
        engine.setState(CombatEngine.BattleState.ENEMY_TURN);

        engine.drawMissingHandCardsIfPlayerTurn();

        assertEquals(0, game.getPlayer().getHand().size());
    }

    /** TC-CB-21: during the player's turn the hand is topped up to the hand-size limit. */
    @Test
    public void missingCardsAreDrawnUpToTheHandLimit() {
        Game game = newGame();
        fillDeck(game, 10);

        engine(game, new CountingListener()).drawMissingHandCardsIfPlayerTurn();

        assertEquals(game.getHandSizeLimit(), game.getPlayer().getHand().size());
    }

    /** TC-CB-22: a new turn restores energy, applies relic passives and clears the log. */
    @Test
    public void newTurnRestoresEnergyAppliesPassivesAndClearsTheLog() {
        Game game = newGame();
        game.getPlayer().spendEnergy(3);
        game.getEventLog().append("old message");
        game.addOwnedRelic(new GoldRushRelic(5));
        game.addOwnedRelic(new PassiveShieldRelic(4));
        CountingListener listener = new CountingListener();
        CombatEngine engine = engine(game, listener);

        engine.startNewTurn();

        assertEquals(game.getMaxEnergy(), game.getPlayer().getEnergy());
        assertEquals(55, game.getPlayer().getGold());
        assertEquals(4, game.getPlayer().getShield());
        assertTrue(game.getEventLog().isEmpty());
        assertEquals(1, listener.newTurn);
        assertTrue(listener.logs.contains("New turn started."));
        assertEquals(CombatEngine.BattleState.PLAYER_TURN, engine.getState());
    }

    // ── enemy death handling ──────────────────────────────────────────────

    private static void kill(Game game, CombatEngine engine, int enemyLevel) {
        game.setEnemy(enemyWithHp(enemyLevel, 1));
        Card finisher = card("Finisher", 1, 5);
        game.getPlayer().addToHand(finisher);
        engine.playCard(finisher);
    }

    /** TC-CB-23: killing a boss pays 50 gold and offers three boss relics. */
    @Test
    public void killingABossGrantsFlatGoldAndBossRelicChoices() {
        Game game = newGame();
        for (int i = 0; i < 4; i++) {
            game.advanceLevel();
        }
        CombatEngine engine = engine(game, new CountingListener());

        kill(game, engine, 5);

        assertEquals(6, game.getLevel());
        assertEquals(100, game.getPlayer().getGold());
        assertEquals(3, game.getCurrentBossRelics().size());
    }

    /** TC-CB-24: killing a normal enemy clears any pending boss-relic choices. */
    @Test
    public void killingANormalEnemyClearsPendingBossRelics() {
        Game game = newGame();
        game.addCurrentBossRelic(new MaxHpRelic(10));
        CombatEngine engine = engine(game, new CountingListener());

        kill(game, engine, 1);

        assertTrue(game.getCurrentBossRelics().isEmpty());
    }

    /** TC-CB-25: max energy grows only when the level just reached is even (2, 4, ...). */
    @Test
    public void maxEnergyGrowsOnlyWhenTheNewLevelIsEven() {
        Game game = newGame();
        int start = game.getMaxEnergy();
        CombatEngine engine = engine(game, new CountingListener());

        kill(game, engine, 1);
        assertEquals(2, game.getLevel());
        assertEquals(start + 1, game.getMaxEnergy());

        kill(game, engine, 2);
        assertEquals(3, game.getLevel());
        assertEquals(start + 1, game.getMaxEnergy());

        kill(game, engine, 3);
        assertEquals(4, game.getLevel());
        assertEquals(start + 2, game.getMaxEnergy());
    }

    /** TC-CB-26: resolving a dead enemy is ignored once the game is over. */
    @Test
    public void enemyDeathIsIgnoredAfterGameOver() {
        Game game = newGame();
        game.getEnemy().takeDamage(1000);
        CombatEngine engine = engine(game, new CountingListener());
        engine.setState(CombatEngine.BattleState.GAME_OVER);

        engine.resolveCurrentEnemyDeath();

        assertEquals(1, game.getLevel());
        assertEquals(50, game.getPlayer().getGold());
    }

    /** TC-CB-27: resolving the enemy's death does nothing while the enemy is still alive. */
    @Test
    public void enemyDeathIsIgnoredWhileTheEnemyIsAlive() {
        Game game = newGame();
        CombatEngine engine = engine(game, new CountingListener());

        engine.resolveCurrentEnemyDeath();

        assertEquals(1, game.getLevel());
        assertEquals(CombatEngine.BattleState.PLAYER_TURN, engine.getState());
    }
}
