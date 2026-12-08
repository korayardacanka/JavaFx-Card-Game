package com.koray.ui;

import com.koray.cards.Card;
import com.koray.cards.CardFactory;
import com.koray.cards.DamageEffect;
import com.koray.core.Game;
import com.koray.events.EventBus;
import com.koray.relics.BloodPactRelic;
import com.koray.relics.RelicItem;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.After;
import org.junit.BeforeClass;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class ShopUiTest {

    @BeforeClass
    public static void startJavaFx() throws InterruptedException {
        CountDownLatch started = new CountDownLatch(1);
        try {
            Platform.startup(() -> {
                Platform.setImplicitExit(false);
                started.countDown();
            });
        } catch (IllegalStateException alreadyStarted) {
            Platform.runLater(() -> {
                Platform.setImplicitExit(false);
                started.countDown();
            });
        }
        assertTrue(started.await(5, TimeUnit.SECONDS));
    }

    @After
    public void closeShopWindows() throws Exception {
        runOnFxThread(() -> {
            for (Window window : new ArrayList<>(Window.getWindows())) {
                window.hide();
            }
        });
    }

    @Test
    public void buyingCardAndBossRelicUpdatesGoldInventoryAndButtons() throws Exception {
        runOnFxThread(() -> {
            Game game = new Game();
            game.setEventBus(new EventBus());
            Card card = CardFactory.make("Shop card", 1, 10, 1, new DamageEffect(5));
            RelicItem relic = new RelicItem("Test Relic", "A shop relic", 20) {};
            game.setCurrentShopCards(List.of(card));
            game.addCurrentBossRelic(relic);
            int[] updates = {0};
            Stage shop = openShop(game, () -> updates[0]++, () -> {});

            Button cardButton = findButton(shop, "Buy for 10 gold");
            assertFalse(cardButton.isDisable());
            cardButton.fire();

            assertEquals(40, game.getPlayer().getGold());
            assertEquals(List.of(card), game.getPlayer().getDeck());
            assertEquals("Added to deck", cardButton.getText());
            assertTrue(cardButton.isDisable());
            assertEquals(1, updates[0]);

            Button relicButton = findButton(shop, "Buy for 20 gold");
            relicButton.fire();

            assertEquals(20, game.getPlayer().getGold());
            assertTrue(game.getOwnedRelics().contains(relic));
            assertEquals("Owned", relicButton.getText());
            assertTrue(relicButton.isDisable());
        });
    }

    @Test
    public void shopReportsInsufficientGoldIfBalanceChangesBeforePurchase() throws Exception {
        runOnFxThread(() -> {
            Game game = new Game();
            Card card = CardFactory.make("Expensive card", 1, 60, 1,
                new DamageEffect(5));
            game.setCurrentShopCards(List.of(card));
            game.getPlayer().addGold(20);
            Stage shop = openShop(game, () -> {}, () -> {});
            Button cardButton = findButton(shop, "Buy for 60 gold");

            assertFalse(cardButton.isDisable());
            assertTrue(game.getPlayer().spendGold(20));
            cardButton.fire();

            assertEquals(50, game.getPlayer().getGold());
            assertTrue(game.getPlayer().getDeck().isEmpty());
            assertNotNull(findLabel(shop, "Not enough gold for Expensive card."));
        });
    }

    @Test
    public void relicPurchaseIsRejectedWhenGoldIsSpentAfterShopOpens() throws Exception {
        runOnFxThread(() -> {
            Game game = new Game();
            RelicItem relic = new RelicItem("Late Purchase Relic", "A test relic", 40) {};
            game.addCurrentBossRelic(relic);
            Stage shop = openShop(game, () -> {}, () -> {});
            Button relicButton = findButton(shop, "Buy for 40 gold");

            assertFalse(relicButton.isDisable());
            assertTrue(game.getPlayer().spendGold(game.getPlayer().getGold()));
            relicButton.fire();

            assertEquals(0, game.getPlayer().getGold());
            assertFalse(game.getOwnedRelics().contains(relic));
            assertNotNull(findLabel(shop, "Not enough gold for " + relic.name + "."));
        });
    }

    @Test
    public void bloodPactPurchaseIsRejectedWhenHpRequirementFailsAfterShopOpens()
        throws Exception {
        runOnFxThread(() -> {
            Game game = new Game();
            BloodPactRelic relic = new BloodPactRelic();
            game.addCurrentBossRelic(relic);
            Stage shop = openShop(game, () -> {}, () -> {});
            Button relicButton = findButton(shop, "Buy for 0 gold");

            assertFalse(relicButton.isDisable());
            game.getPlayer().takeDamage(70);
            relicButton.fire();

            assertEquals(30, game.getPlayer().getHp());
            assertEquals(3, game.getMaxEnergy());
            assertFalse(game.getOwnedRelics().contains(relic));
            assertNotNull(findLabel(shop,
                "Requirements are not met for " + relic.name + "."));
        });
    }

    @Test
    public void handUpgradeButtonUpdatesLimitAndGold() throws Exception {
        runOnFxThread(() -> {
            Game game = new Game();
            game.getPlayer().addGold(50);
            int[] handUpdates = {0};
            int[] gameUpdates = {0};
            Stage shop = openShop(game, () -> gameUpdates[0]++,
                () -> handUpdates[0]++);
            Button upgrade = findButtonStartingWith(shop, "Upgrade hand");

            assertFalse(upgrade.isDisable());
            upgrade.fire();

            assertEquals(0, game.getPlayer().getGold());
            assertEquals(5, game.getHandSizeLimit());
            assertEquals(1, handUpdates[0]);
            assertEquals(1, gameUpdates[0]);
            assertTrue(upgrade.isDisable());
        });
    }

    @Test
    public void handUpgradeShowsMaximumAfterAllUpgradesArePurchased() throws Exception {
        runOnFxThread(() -> {
            Game game = new Game();
            for (int i = 0; i < 3; i++) {
                int cost = game.getNextHandSizeUpgradeCost();
                game.getPlayer().addGold(cost);
                assertTrue(game.purchaseHandSizeUpgrade());
            }
            Stage shop = openShop(game, () -> {}, () -> {});
            Button upgrade = findButtonStartingWith(shop, "Hand size maxed");

            assertEquals("Hand size maxed  ·  7 cards", upgrade.getText());
            assertTrue(upgrade.isDisable());
        });
    }

    @Test
    public void bloodPactRequirementIsShownAndUnpurchasableRewardCanBeDismissed()
        throws Exception {
        runOnFxThread(() -> {
            Game game = new Game();
            game.getPlayer().takeDamage(70);
            BloodPactRelic relic = new BloodPactRelic();
            game.addCurrentBossRelic(relic);
            Stage shop = openShop(game, () -> {}, () -> {});

            Button relicButton = findButton(shop, "[Requires HP + Shield > 30]");
            assertTrue(relicButton.isDisable());
            findButton(shop, "Close").fire();

            assertTrue(game.getCurrentBossRelics().isEmpty());
            assertFalse(shop.isShowing());
        });
    }

    @Test
    public void bossRewardConfirmationKeepsRelicOnCancelAndDiscardsItOnConfirm()
        throws Exception {
        runOnFxThread(() -> {
            Game game = new Game();
            RelicItem relic = new RelicItem("Reward Relic", "A reward", 40) {};
            game.addCurrentBossRelic(relic);
            Stage shop = openShop(game, () -> {}, () -> {});

            respondToNextConfirmation(shop, ButtonType.CANCEL);
            findButton(shop, "Close").fire();
            assertTrue(game.getCurrentBossRelics().contains(relic));
            assertTrue(shop.isShowing());

            respondToNextConfirmation(shop, ButtonType.OK);
            findButton(shop, "Close").fire();
            assertTrue(game.getCurrentBossRelics().isEmpty());
            assertFalse(shop.isShowing());
        });
    }

    @Test
    public void shopOmitsCardPanelWhenPlayerAlreadyOwnsTwoOfEveryCard() throws Exception {
        runOnFxThread(() -> {
            Game game = new Game();
            for (Card card : CardFactory.allCardsForLevel(game.getLevel())) {
                game.getPlayer().addToDeck(card);
                game.getPlayer().addToDeck(card);
            }
            Stage shop = openShop(game, () -> {}, () -> {});

            assertFalse(hasLabel(shop, "TRAVELER'S SUPPLIES"));
        });
    }

    private static Stage openShop(Game game, Runnable onGameChanged,
                                  Runnable onHandSizeChanged) {
        Stage owner = new Stage();
        owner.show();
        Shop.open(game, owner, onGameChanged, onHandSizeChanged);
        return Window.getWindows().stream()
            .filter(Stage.class::isInstance)
            .map(Stage.class::cast)
            .filter(stage -> stage != owner && stage.isShowing())
            .findFirst()
            .orElseThrow(() -> new AssertionError("Shop stage was not opened"));
    }

    private static void respondToNextConfirmation(Stage shop, ButtonType response) {
        Platform.runLater(() -> {
            Stage dialog = Window.getWindows().stream()
                .filter(Stage.class::isInstance)
                .map(Stage.class::cast)
                .filter(stage -> stage != shop && stage.isShowing()
                    && "Boss rewards will be lost".equals(stage.getTitle()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Confirmation dialog was not opened"));
            DialogPane pane = (DialogPane) dialog.getScene().getRoot();
            Button responseButton = (Button) pane.lookupButton(response);
            responseButton.fire();
        });
    }

    private static Button findButton(Stage stage, String text) {
        return findButtons(stage).stream()
            .filter(button -> text.equals(button.getText()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("Button not found: " + text));
    }

    private static Button findButtonStartingWith(Stage stage, String prefix) {
        return findButtons(stage).stream()
            .filter(button -> button.getText().startsWith(prefix))
            .findFirst()
            .orElseThrow(() -> new AssertionError("Button not found: " + prefix));
    }

    private static List<Button> findButtons(Stage stage) {
        Parent root = stage.getScene().getRoot();
        List<Button> buttons = new ArrayList<>();
        for (Node node : root.lookupAll(".button")) {
            if (node instanceof Button button) {
                buttons.add(button);
            }
        }
        return buttons;
    }

    private static Label findLabel(Stage stage, String text) {
        Parent root = stage.getScene().getRoot();
        return root.lookupAll(".label").stream()
            .filter(Label.class::isInstance)
            .map(Label.class::cast)
            .filter(label -> text.equals(label.getText()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("Label not found: " + text));
    }

    private static boolean hasLabel(Stage stage, String text) {
        Parent root = stage.getScene().getRoot();
        return root.lookupAll(".label").stream()
            .filter(Label.class::isInstance)
            .map(Label.class::cast)
            .anyMatch(label -> text.equals(label.getText()));
    }

    private static void runOnFxThread(Runnable action) throws Exception {
        FutureTask<Void> task = new FutureTask<>(() -> {
            action.run();
            return null;
        });
        Platform.runLater(task);
        task.get(10, TimeUnit.SECONDS);
    }
}
