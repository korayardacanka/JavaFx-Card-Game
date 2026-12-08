package com.koray.ui;

import com.koray.cards.Card;
import com.koray.cards.CardFactory;
import com.koray.cards.DamageEffect;
import com.koray.combat.BattleController;
import com.koray.core.DeckManager;
import com.koray.core.Game;
import com.koray.enemies.EnemyAnimationPlayer;
import java.util.concurrent.atomic.AtomicReference;
import javafx.event.ActionEvent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.junit.BeforeClass;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class HandViewTest {

    @BeforeClass
    public static void startJavaFx() throws Exception {
        JavaFxTestSupport.start();
    }

    @Test
    public void updateRendersCardsAndActionsDispatchToController() throws Exception {
        JavaFxTestSupport.runOnFxThread(() -> {
            Game game = new Game();
            Card plainCard = new Card("Plain Strike", 1, 10,
                new DamageEffect(5), null);
            Card designedCard = CardFactory.make("Designed Strike", 2, 10, 1,
                new DamageEffect(8));
            game.getPlayer().addToHand(plainCard);
            game.getPlayer().addToHand(designedCard);
            RecordingController controller = new RecordingController(game);
            HandView view = new HandView(game, () -> controller);

            view.update(controller);

            HBox cards = (HBox) view.getView().getChildren().get(0);
            assertEquals(2, cards.getChildren().size());
            VBox firstCard = (VBox) cards.getChildren().get(0);
            assertEquals("⚔ Plain Strike", ((Label) firstCard.getChildren().get(0)).getText());
            assertEquals("Deal 5 damage", ((Label) firstCard.getChildren().get(1)).getText());
            assertEquals("Cost: 1", ((Label) firstCard.getChildren().get(2)).getText());
            assertFalse(((Button) firstCard.getChildren().get(3)).isDisable());
            assertTrue(firstCard.getStyle().contains("#ffffff"));
            assertTrue(((VBox) cards.getChildren().get(1)).getStyle()
                .contains(designedCard.getDesign().getBackground()));

            ((Button) firstCard.getChildren().get(3)).fire();
            assertEquals(1, controller.cardPlays);
            assertEquals(plainCard, controller.lastCard);

            view.playCardAt(1, controller);
            view.playCardAt(-1, controller);
            view.playCardAt(2, controller);
            view.playCardAt(0, null);
            assertEquals(2, controller.cardPlays);
            assertEquals(designedCard, controller.lastCard);

            HBox controls = (HBox) view.getView().getChildren().get(1);
            Button endTurn = (Button) controls.getChildren().get(0);
            Button reroll = (Button) controls.getChildren().get(1);
            assertFalse(endTurn.isDisable());
            assertFalse(reroll.isDisable());
            endTurn.fire();
            reroll.fire();
            assertEquals(1, controller.endTurnCalls);
            assertEquals(1, controller.rerollCalls);

            view.setLog("Combat message");
            assertEquals("Combat message",
                ((Label) view.getView().getChildren().get(2)).getText());
        });
    }

    @Test
    public void updateDisablesActionsWhenTurnOrEnergyDoesNotPermitPlay() throws Exception {
        JavaFxTestSupport.runOnFxThread(() -> {
            Game game = new Game();
            Card card = CardFactory.make("Heavy Strike", 2, 10, 1,
                new DamageEffect(10));
            game.getPlayer().addToHand(card);
            game.getPlayer().restoreEnergy(1);
            RecordingController controller = new RecordingController(game);
            HandView view = new HandView(game, () -> controller);

            controller.canAct = false;
            controller.turnLocked = true;
            view.update(controller);

            HBox cards = (HBox) view.getView().getChildren().get(0);
            VBox cardBox = (VBox) cards.getChildren().get(0);
            assertTrue(((Button) cardBox.getChildren().get(3)).isDisable());
            HBox controls = (HBox) view.getView().getChildren().get(1);
            assertTrue(((Button) controls.getChildren().get(0)).isDisable());
            assertTrue(((Button) controls.getChildren().get(1)).isDisable());
            view.playCardAt(0, controller);
            assertEquals(0, controller.cardPlays);

            controller.canAct = true;
            controller.turnLocked = false;
            view.update(controller);
            VBox updatedCardBox = (VBox) ((HBox) view.getView().getChildren().get(0))
                .getChildren().get(0);
            assertTrue(((Button) updatedCardBox.getChildren().get(3)).isDisable());
            view.playCardAt(0, controller);
            assertEquals(0, controller.cardPlays);

            HandView noControllerView = new HandView(game, () -> null);
            noControllerView.update(null);
            HBox noController = (HBox) noControllerView.getView().getChildren().get(1);
            assertTrue(((Button) noController.getChildren().get(0)).isDisable());
            assertTrue(((Button) noController.getChildren().get(1)).isDisable());
        });
    }

    @Test
    public void turnButtonsIgnoreMissingControllerAndEndTurnRequiresPlayerTurn()
        throws Exception {
        JavaFxTestSupport.runOnFxThread(() -> {
            Game game = new Game();
            game.getPlayer().addToHand(CardFactory.make("Strike", 1, 10, 1,
                new DamageEffect(5)));
            RecordingController controller = new RecordingController(game);
            AtomicReference<BattleController> currentController =
                new AtomicReference<>(controller);
            HandView view = new HandView(game, currentController::get);
            view.update(controller);
            HBox controls = (HBox) view.getView().getChildren().get(1);
            Button endTurn = (Button) controls.getChildren().get(0);
            Button reroll = (Button) controls.getChildren().get(1);

            currentController.set(null);
            endTurn.fire();
            reroll.fire();
            assertEquals(0, controller.endTurnCalls);
            assertEquals(0, controller.rerollCalls);

            currentController.set(controller);
            controller.canAct = false;
            endTurn.fire();
            assertEquals(0, controller.endTurnCalls);
        });
    }

    @Test
    public void updateDisablesRerollForEmptyHandAndInsufficientGold() throws Exception {
        JavaFxTestSupport.runOnFxThread(() -> {
            Game game = new Game();
            assertTrue(game.getPlayer().spendGold(game.getPlayer().getGold()));
            RecordingController controller = new RecordingController(game);
            HandView view = new HandView(game, () -> controller);
            view.update(controller);

            HBox cards = (HBox) view.getView().getChildren().get(0);
            HBox controls = (HBox) view.getView().getChildren().get(1);
            Button reroll = (Button) controls.getChildren().get(1);
            assertTrue(cards.getChildren().isEmpty());
            assertTrue(reroll.isDisable());

            game.getPlayer().addToHand(CardFactory.make("Strike", 1, 10, 1,
                new DamageEffect(5)));
            view.update(controller);

            assertEquals(1, cards.getChildren().size());
            assertTrue(reroll.isDisable());
        });
    }

    @Test
    public void playCardAtIgnoresHandCardsNotRenderedByTheLatestUpdate() throws Exception {
        JavaFxTestSupport.runOnFxThread(() -> {
            Game game = new Game();
            game.getPlayer().addToHand(CardFactory.make("First", 1, 10, 1,
                new DamageEffect(1)));
            RecordingController controller = new RecordingController(game);
            HandView view = new HandView(game, () -> controller);
            view.update(controller);
            game.getPlayer().addToHand(CardFactory.make("Added later", 1, 10, 1,
                new DamageEffect(1)));

            view.playCardAt(1, controller);

            assertEquals(0, controller.cardPlays);
        });
    }

    @Test
    public void playButtonHandlerIgnoresNullInactiveAndEnergyBlockedPlays()
        throws Exception {
        JavaFxTestSupport.runOnFxThread(() -> {
            Game game = new Game();
            Card card = CardFactory.make("Heavy Strike", 3, 10, 1,
                new DamageEffect(10));
            game.getPlayer().addToHand(card);

            HandView withoutController = new HandView(game, () -> null);
            withoutController.update(null);
            firePlayButtonHandler(withoutController);

            RecordingController controller = new RecordingController(game);
            HandView inactiveView = new HandView(game, () -> controller);
            controller.canAct = false;
            inactiveView.update(controller);
            firePlayButtonHandler(inactiveView);

            controller.canAct = true;
            game.getPlayer().restoreEnergy(2);
            HandView lowEnergyView = new HandView(game, () -> controller);
            lowEnergyView.update(controller);
            firePlayButtonHandler(lowEnergyView);

            assertEquals(0, controller.cardPlays);
        });
    }

    private static void firePlayButtonHandler(HandView view) {
        HBox cards = (HBox) view.getView().getChildren().get(0);
        VBox cardBox = (VBox) cards.getChildren().get(0);
        Button playButton = (Button) cardBox.getChildren().get(3);
        playButton.getOnAction().handle(new ActionEvent(playButton, null));
    }

    private static final class RecordingController extends BattleController {

        private boolean canAct = true;
        private boolean turnLocked;
        private int cardPlays;
        private int endTurnCalls;
        private int rerollCalls;
        private Card lastCard;

        private RecordingController(Game game) {
            super(game, new DeckManager(game),
                new AnimationPlayer(new ImageView(), HandViewTest.class) {
                    @Override
                    public void playAnimation(String prefix, int frameCount, boolean loop,
                                              Runnable onFinish) {}
                    @Override
                    public void playCardEffect(VBox cardBox, Runnable onFinish) {}
                },
                new EnemyAnimationPlayer(new StackPane()) {},
                () -> {}, () -> {}, () -> {}, message -> {});
        }

        @Override
        public boolean canPlayerAct() {
            return canAct;
        }

        @Override
        public boolean isTurnLocked() {
            return turnLocked;
        }

        @Override
        public void handleCardPlay(Card card, VBox cardBox) {
            cardPlays++;
            lastCard = card;
        }

        @Override
        public void handleEndTurn() {
            endTurnCalls++;
        }

        @Override
        public void handleHandReroll() {
            rerollCalls++;
        }
    }
}
