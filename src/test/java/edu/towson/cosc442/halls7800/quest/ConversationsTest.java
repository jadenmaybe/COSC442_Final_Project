package edu.towson.cosc442.halls7800.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.entity.Npc;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.item.QuestItem;
import edu.towson.cosc442.halls7800.item.Scroll;
import edu.towson.cosc442.halls7800.world.Position;
import org.junit.jupiter.api.Test;

class ConversationsTest {

    @Test
    void archivistCompletesQuestAndGivesRewardOnlyOnce() {
        GameSession game = newGame();
        Npc archivist = new Npc(Npc.Role.ARCHIVIST, new Position(1, 1));
        Quest quest = game.quests().get(Quest.Id.LOST_REQUIREMENTS);
        Conversations.talk(game, archivist);

        assertTrue(game.player().inventory()
                .add(new QuestItem(QuestItem.Kind.REQUIREMENTS_PAGE, 3)));
        game.quests().update(game);
        assertEquals(Quest.State.READY, quest.state());

        int goldBeforeTurnIn = game.player().gold();
        Conversations.talk(game, archivist);

        assertEquals(Quest.State.COMPLETED, quest.state());
        assertEquals(goldBeforeTurnIn + Conversations.REQUIREMENTS_GOLD, game.player().gold());
        assertEquals(0, QuestLog.countQuestItems(
                game.player().inventory(), QuestItem.Kind.REQUIREMENTS_PAGE));
        assertEquals(1, game.player().inventory().ofType(Scroll.class).stream()
                .filter(scroll -> scroll.kind() == Scroll.Kind.REFACTORING)
                .mapToInt(Scroll::quantity)
                .sum());
        assertTrue(game.identification().isKnown(Scroll.Kind.REFACTORING));

        Conversations.talk(game, archivist);

        assertEquals(goldBeforeTurnIn + Conversations.REQUIREMENTS_GOLD, game.player().gold());
        assertEquals(1, game.player().inventory().ofType(Scroll.class).stream()
                .filter(scroll -> scroll.kind() == Scroll.Kind.REFACTORING)
                .mapToInt(Scroll::quantity)
                .sum());
    }

    private GameSession newGame() {
        FixedFloorSource floors = new FixedFloorSource()
                .add("Hub", "#####", "#@..#", "#####");
        return new GameSession(1L, floors, "Tester");
    }
}
