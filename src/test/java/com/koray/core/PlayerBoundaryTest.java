package com.koray.core;

import com.koray.cards.Card;
import com.koray.cards.CardFactory;
import com.koray.cards.DamageEffect;
import java.util.List;
import java.util.Random;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Boundary-value and equivalence-class tests for {@link Player}.
 * Test IDs: TC-PL-01 ... TC-PL-15.
 * A new Player starts with HP 100/100, shield 0, gold 50 and energy 3.
 */
public class PlayerBoundaryTest {

    private static Card card(String name) {
        return CardFactory.make(name, 1, 1, 1, new DamageEffect(1));
    }

    /** TC-PL-01: shield equal to the damage absorbs everything (boundary). */
    @Test
    public void shieldEqualToDamageAbsorbsEverything() {
        Player p = new Player();
        p.addShield(10);
        p.takeDamage(10);
        assertEquals(0, p.getShield());
        assertEquals(100, p.getHp());
    }

    /** TC-PL-02: damage one point above the shield spills exactly one point to HP. */
    @Test
    public void damageOnePointAboveShieldSpillsOnePointToHp() {
        Player p = new Player();
        p.addShield(10);
        p.takeDamage(11);
        assertEquals(0, p.getShield());
        assertEquals(99, p.getHp());
    }

    /** TC-PL-03: damage one point below the shield leaves one shield point. */
    @Test
    public void damageOnePointBelowShieldLeavesOneShieldPoint() {
        Player p = new Player();
        p.addShield(10);
        p.takeDamage(9);
        assertEquals(1, p.getShield());
        assertEquals(100, p.getHp());
    }

    /** TC-PL-04: zero and negative damage are ignored (invalid class). */
    @Test
    public void zeroAndNegativeDamageAreIgnored() {
        Player p = new Player();
        p.addShield(5);
        p.takeDamage(0);
        p.takeDamage(-7);
        assertEquals(100, p.getHp());
        assertEquals(5, p.getShield());
    }

    /** TC-PL-05: damage equal to HP kills, damage of HP-1 leaves the player alive. */
    @Test
    public void lethalBoundaryIsExactlyCurrentHp() {
        Player survivor = new Player();
        survivor.takeDamage(99);
        assertEquals(1, survivor.getHp());
        assertTrue(survivor.isAlive());

        Player dead = new Player();
        dead.takeDamage(100);
        assertEquals(0, dead.getHp());
        assertFalse(dead.isAlive());
    }

    /** TC-PL-06: overkill never makes HP negative. */
    @Test
    public void overkillDamageClampsHpAtZero() {
        Player p = new Player();
        p.takeDamage(500);
        assertEquals(0, p.getHp());
    }

    /** TC-PL-07: healing boundaries: zero, negative, exactly to max, above max. */
    @Test
    public void healingBoundaries() {
        Player p = new Player();
        p.takeDamage(10);
        p.heal(0);
        p.heal(-5);
        assertEquals(90, p.getHp());
        p.heal(10);
        assertEquals(100, p.getHp());
        p.heal(1);
        assertEquals(100, p.getHp());
    }

    /** TC-PL-08: energy spending boundary (cost = energy, cost = energy + 1, cost 0). */
    @Test
    public void spendEnergyBoundary() {
        Player p = new Player();
        assertFalse(p.spendEnergy(4));
        assertEquals(3, p.getEnergy());
        assertTrue(p.spendEnergy(3));
        assertEquals(0, p.getEnergy());
        assertTrue(p.spendEnergy(0));
        assertFalse(p.spendEnergy(1));
        assertEquals(0, p.getEnergy());
    }

    /** TC-PL-09: gold spending boundary (price = gold, price = gold + 1, price 0). */
    @Test
    public void spendGoldBoundary() {
        Player p = new Player();
        assertFalse(p.spendGold(51));
        assertEquals(50, p.getGold());
        assertTrue(p.spendGold(50));
        assertEquals(0, p.getGold());
        assertTrue(p.spendGold(0));
        assertFalse(p.spendGold(1));
        assertEquals(0, p.getGold());
    }

    /** TC-PL-10: zero and negative additions of shield, energy and gold are ignored. */
    @Test
    public void nonPositiveAdditionsAreIgnored() {
        Player p = new Player();
        p.addShield(0);
        p.addShield(-1);
        p.addEnergy(0);
        p.addEnergy(-1);
        p.addGold(0);
        p.addGold(-1);
        assertEquals(0, p.getShield());
        assertEquals(3, p.getEnergy());
        assertEquals(50, p.getGold());
        p.addShield(1);
        p.addEnergy(1);
        p.addGold(1);
        assertEquals(1, p.getShield());
        assertEquals(4, p.getEnergy());
        assertEquals(51, p.getGold());
    }

    /** TC-PL-11: restoreEnergy sets an absolute value (it does not add). */
    @Test
    public void restoreEnergySetsAnAbsoluteValue() {
        Player p = new Player();
        p.spendEnergy(2);
        p.restoreEnergy(3);
        assertEquals(3, p.getEnergy());
    }

    /**
     * TC-PL-12 (defect D1): negative amounts must be rejected by the spend methods,
     * as the add methods already ignore non-positive amounts.
     * Before the fix, spendGold(-10) returned true and INCREASED the balance.
     */
    @Test
    public void negativeSpendAmountsAreRejectedAndDoNotChangeBalances() {
        Player p = new Player();
        assertFalse(p.spendGold(-10));
        assertEquals(50, p.getGold());
        assertFalse(p.spendEnergy(-1));
        assertEquals(3, p.getEnergy());
    }

    /** TC-PL-13: drawing from a deck, from a recycled discard pile, and from empty piles. */
    @Test
    public void drawCardCoversDeckRecycleAndEmptyPiles() {
        Player p = new Player();
        Card a = card("A");
        Card b = card("B");
        p.addToDeck(a);
        p.addToDeck(b);
        Random random = new Random(1);

        assertTrue(p.drawCard(random));
        assertEquals(1, p.getHand().size());
        assertEquals(1, p.getDeck().size());

        assertTrue(p.drawCard(random));
        assertEquals(2, p.getHand().size());
        assertTrue(p.getDeck().isEmpty());
        assertFalse(p.drawCard(random));

        p.moveHandToDiscard();
        assertTrue(p.getHand().isEmpty());
        assertEquals(2, p.getDiscard().size());
        assertTrue(p.drawCard(random));
        assertEquals(1, p.getDeck().size());
        assertTrue(p.getDiscard().isEmpty());
    }

    /** TC-PL-14: moving a card that is not in hand leaves every pile unchanged. */
    @Test
    public void movingACardThatIsNotInHandChangesNothing() {
        Player p = new Player();
        Card inHand = card("In hand");
        Card stranger = card("Stranger");
        p.addToHand(inHand);

        p.moveHandCardToDiscard(stranger);

        assertEquals(1, p.getHand().size());
        assertTrue(p.getDiscard().isEmpty());
        p.moveHandCardToDiscard(inHand);
        assertTrue(p.getHand().isEmpty());
        assertEquals(1, p.getDiscard().size());
    }

    /** TC-PL-15: pile helper methods keep the card count consistent. */
    @Test
    public void pileHelpersKeepCardsInTheExpectedPiles() {
        Player p = new Player();
        Card a = card("A");
        Card b = card("B");
        Card c = card("C");
        p.addToHand(a);
        p.addToHand(b);
        p.moveHandToDiscard(List.of(a, b));
        p.clearHand();
        assertTrue(p.getHand().isEmpty());
        assertEquals(2, p.getDiscard().size());

        p.addToHand(c);
        assertTrue(p.removeFromHand(c));
        assertFalse(p.removeFromHand(c));
        p.addToDiscard(c);
        assertEquals(3, p.getTotalCardCount());

        p.resetDeck(List.of(a));
        assertEquals(List.of(a), p.getDeck());
        p.clearCardPiles();
        assertEquals(0, p.getTotalCardCount());
    }
}
