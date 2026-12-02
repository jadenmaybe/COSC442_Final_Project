package edu.towson.cosc442.halls7800.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.item.Inventory;
import edu.towson.cosc442.halls7800.item.QuestItem;
import org.junit.jupiter.api.Test;

class QuestLogTest {

    @Test
    void countsQuantityWithinOneStack() {
        Inventory inventory = new Inventory();
        assertTrue(inventory.add(new QuestItem(QuestItem.Kind.REQUIREMENTS_PAGE, 3)));

        assertEquals(3, QuestLog.countQuestItems(inventory, QuestItem.Kind.REQUIREMENTS_PAGE));
    }

    @Test
    void countsOnlyTheRequestedQuestItemKind() {
        Inventory inventory = new Inventory();
        assertTrue(inventory.add(new QuestItem(QuestItem.Kind.REQUIREMENTS_PAGE, 1)));
        assertTrue(inventory.add(new QuestItem(QuestItem.Kind.DIPLOMA, 1)));

        assertEquals(1, QuestLog.countQuestItems(inventory, QuestItem.Kind.REQUIREMENTS_PAGE));
        assertEquals(1, QuestLog.countQuestItems(inventory, QuestItem.Kind.DIPLOMA));
    }

    @Test
    void updatesLostRequirementsQuestToReadyAtThreePages() {
        GameSession game = newGame();
        Quest quest = game.quests().get(Quest.Id.LOST_REQUIREMENTS);
        quest.start();
        assertTrue(game.player().inventory()
                .add(new QuestItem(QuestItem.Kind.REQUIREMENTS_PAGE, 3)));

        game.quests().update(game);

        assertEquals(3, quest.progress());
        assertEquals(Quest.State.READY, quest.state());
    }

    @Test
    void reducingPagesAfterReadyReturnsQuestToActive() {
        GameSession game = newGame();
        Quest quest = game.quests().get(Quest.Id.LOST_REQUIREMENTS);
        quest.start();
        QuestItem pages = new QuestItem(QuestItem.Kind.REQUIREMENTS_PAGE, 3);
        assertTrue(game.player().inventory().add(pages));
        quest.setProgress(3);
        assertEquals(Quest.State.READY, quest.state());

        game.player().inventory().remove(pages, 2);
        game.quests().update(game);

        assertEquals(1, quest.progress());
        assertEquals(Quest.State.ACTIVE, quest.state());
    }

    private GameSession newGame() {
        FixedFloorSource floors = new FixedFloorSource()
                .add("Hub", "#####", "#@..#", "#####");
        return new GameSession(1L, floors, "Tester");
    }
}
