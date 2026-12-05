package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.effect.EffectType;
import edu.towson.cosc442.halls7800.entity.Monster;
import edu.towson.cosc442.halls7800.entity.MonsterType;
import edu.towson.cosc442.halls7800.entity.Player;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.item.Armor;
import edu.towson.cosc442.halls7800.item.Food;
import edu.towson.cosc442.halls7800.item.Inventory;
import edu.towson.cosc442.halls7800.item.Item;
import edu.towson.cosc442.halls7800.item.KeyItem;
import edu.towson.cosc442.halls7800.item.Potion;
import edu.towson.cosc442.halls7800.item.QuestItem;
import edu.towson.cosc442.halls7800.item.Scroll;
import edu.towson.cosc442.halls7800.item.Wand;
import edu.towson.cosc442.halls7800.item.Weapon;
import edu.towson.cosc442.halls7800.world.Position;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UseItemCommandTest {

    private GameSession game;

    @BeforeEach
    void setUp() {
        game = newGame("#####", "#@..#", "#####");
    }

    @Test
    void drinkingAnUnknownPotionIdentifiesIt() {
        Potion potion = new Potion(Potion.Kind.HASTE, 1);
        int slot = addItem(potion);
        assertFalse(game.identification().isKnown(Potion.Kind.HASTE));

        CommandResult result = game.submit(new UseItemCommand(slot));

        assertTrue(result.performed());
        assertTrue(game.identification().isKnown(Potion.Kind.HASTE));
    }

    @ParameterizedTest
    @MethodSource("outOfRangeSlots")
    void rejectsOutOfRangeSlotsWithoutChangingInventoryOrTurn(int slot) {
        Inventory inventory = game.player().inventory();
        List<Item> itemsBefore = List.copyOf(inventory.items());

        CommandResult result = game.submit(new UseItemCommand(slot));

        assertFalse(result.performed());
        assertEquals(0, result.timeCost());
        assertEquals(0, game.turn());
        assertEquals(itemsBefore, inventory.items());
    }

    @Test
    void rejectsAnEmptyInRangeSlotWithoutAdvancingTheTurn() {
        Inventory inventory = game.player().inventory();
        int emptySlot = inventory.size();
        List<Item> itemsBefore = List.copyOf(inventory.items());
        assertTrue(emptySlot < inventory.capacity());
        assertNull(inventory.get(emptySlot));

        CommandResult result = game.submit(new UseItemCommand(emptySlot));

        assertFalse(result.performed());
        assertEquals(0, game.turn());
        assertEquals(itemsBefore, inventory.items());
    }

    @ParameterizedTest
    @MethodSource("healingDamageCases")
    void healingPotionCuresPoisonAndNeverExceedsMaximumHealth(int damage) {
        Player player = game.player();
        Potion potion = player.inventory().ofType(Potion.class).stream()
                .filter(item -> item.kind() == Potion.Kind.HEALING)
                .findFirst()
                .orElseThrow();
        int slot = player.inventory().indexOf(potion);
        int quantityBefore = potion.quantity();
        player.takeDamage(damage);
        player.applyEffect(EffectType.POISONED, 5, 2);
        int hpBefore = player.hp();
        int expectedHp = Math.min(player.maxHp(), hpBefore + Math.max(10, player.maxHp() / 2));

        CommandResult result = new UseItemCommand(slot).execute(game);

        assertTrue(result.performed());
        assertEquals(expectedHp, player.hp());
        assertFalse(player.effects().has(EffectType.POISONED));
        if (quantityBefore == 1) {
            assertFalse(player.inventory().contains(potion));
        } else {
            assertTrue(player.inventory().contains(potion));
            assertEquals(quantityBefore - 1, potion.quantity());
        }
    }

    @Test
    void usingStackedPotionConsumesExactlyOneUnit() {
        Potion potions = new Potion(Potion.Kind.HASTE, 2);
        int slot = addItem(potions);

        CommandResult result = new UseItemCommand(slot).execute(game);

        assertTrue(result.performed());
        assertTrue(game.player().inventory().contains(potions));
        assertEquals(1, potions.quantity());
    }

    @Test
    void blindedPlayerCannotReadOrConsumeScroll() {
        Scroll scroll = new Scroll(Scroll.Kind.DOCUMENTATION, 1);
        int slot = addItem(scroll);
        game.player().applyEffect(EffectType.BLINDED, 5, 0);

        CommandResult result = game.submit(new UseItemCommand(slot));

        assertFalse(result.performed());
        assertEquals(0, game.turn());
        assertTrue(game.player().inventory().contains(scroll));
        assertFalse(game.identification().isKnown(Scroll.Kind.DOCUMENTATION));
    }

    @Test
    void refactoringScrollUpgradesAndUncursesWornArmor() {
        Armor armor = new Armor(Armor.Kind.LEATHER, -1, false);
        Scroll scroll = new Scroll(Scroll.Kind.REFACTORING, 1);
        addItem(armor);
        int scrollSlot = addItem(scroll);
        game.player().setWeapon(null);
        game.player().setWornArmor(armor);

        CommandResult result = new UseItemCommand(scrollSlot).execute(game);

        assertTrue(result.performed());
        assertEquals(0, armor.upgrade());
        assertFalse(armor.isCursed());
        assertTrue(armor.isKnown());
        assertFalse(game.player().inventory().contains(scroll));
    }

    @Test
    void cursedWeaponCannotBeReplaced() {
        Weapon cursed = new Weapon(Weapon.Kind.DAGGER, -1, true);
        Weapon replacement = new Weapon(Weapon.Kind.SHORT_SWORD, 0, true);
        addItem(cursed);
        int replacementSlot = addItem(replacement);
        game.player().setWeapon(cursed);

        CommandResult result = game.submit(new UseItemCommand(replacementSlot));

        assertFalse(result.performed());
        assertSame(cursed, game.player().weapon());
        assertTrue(game.player().inventory().contains(replacement));
        assertEquals(0, game.turn());
    }

    @Test
    void cursedArmorCannotBeRemoved() {
        Armor armor = new Armor(Armor.Kind.LEATHER, -1, true);
        int slot = addItem(armor);
        game.player().setWornArmor(armor);

        CommandResult result = game.submit(new UseItemCommand(slot));

        assertFalse(result.performed());
        assertSame(armor, game.player().wornArmor());
        assertEquals(0, game.turn());
    }

    @Test
    void equippingAndRemovingArmorCostsTwiceTheNormalAction() {
        Armor armor = new Armor(Armor.Kind.LEATHER, 0, true);
        int slot = addItem(armor);
        int expectedCost = game.player().actionCost() * 2;

        CommandResult equip = new UseItemCommand(slot).execute(game);
        assertSame(armor, game.player().wornArmor());
        assertEquals(expectedCost, equip.timeCost());

        CommandResult remove = new UseItemCommand(slot).execute(game);
        assertNull(game.player().wornArmor());
        assertEquals(expectedCost, remove.timeCost());
    }

    @Test
    void equippingAndRemovingWeaponUsesNormalActionCost() {
        Weapon weapon = new Weapon(Weapon.Kind.DAGGER, 0, false);
        int slot = addItem(weapon);
        int expectedCost = game.player().actionCost();

        CommandResult equip = new UseItemCommand(slot).execute(game);
        assertSame(weapon, game.player().weapon());
        assertTrue(weapon.isKnown());
        assertEquals(expectedCost, equip.timeCost());

        CommandResult remove = new UseItemCommand(slot).execute(game);
        assertNull(game.player().weapon());
        assertEquals(expectedCost, remove.timeCost());
    }

    @Test
    void wandWithoutVisibleTargetDoesNotSpendChargeOrAdvanceTurn() {
        Wand wand = new Wand(Wand.Kind.THROTTLING, 1);
        int slot = addItem(wand);

        CommandResult result = game.submit(new UseItemCommand(slot));

        assertFalse(result.performed());
        assertEquals(1, wand.charges());
        assertEquals(0, game.turn());
        assertTrue(game.player().inventory().contains(wand));
    }

    @Test
    void zappingVisibleMonsterConsumesAChargeAndSlowsIt() {
        Monster monster = new Monster(MonsterType.OFF_BY_ONE_GOBLIN, new Position(3, 1), false);
        game.addMonster(monster);
        Wand wand = new Wand(Wand.Kind.THROTTLING, 2);
        int slot = addItem(wand);

        CommandResult result = new UseItemCommand(slot).execute(game);

        assertTrue(result.performed());
        assertEquals(1, wand.charges());
        assertTrue(monster.effects().has(EffectType.SLOWED));
        assertEquals(Monster.State.HUNTING, monster.state());
    }

    @Test
    void eatingFoodRestoresSatietyAndHealthAndConsumesIt() {
        Player player = game.player();
        Food food = player.inventory().ofType(Food.class).stream()
                .filter(item -> item.kind() == Food.Kind.TRAIL_RATION)
                .findFirst()
                .orElseThrow();
        int slot = player.inventory().indexOf(food);
        player.takeDamage(4);
        int expectedHp = player.hp() + Food.Kind.TRAIL_RATION.healing();

        CommandResult result = new UseItemCommand(slot).execute(game);

        assertTrue(result.performed());
        assertEquals(Player.MAX_SATIETY, player.satiety());
        assertEquals(expectedHp, player.hp());
        assertFalse(player.inventory().contains(food));
    }

    @Test
    void keyMustBeUsedOnDoorAndIsNotConsumedByUseItemCommand() {
        KeyItem key = new KeyItem(1);
        int slot = addItem(key);

        CommandResult result = game.submit(new UseItemCommand(slot));

        assertFalse(result.performed());
        assertTrue(game.player().inventory().contains(key));
        assertEquals(0, game.turn());
    }

    @Test
    void diplomaCannotBeUsedWhileAlreadyInTheHub() {
        QuestItem diploma = new QuestItem(QuestItem.Kind.DIPLOMA, 1);
        int slot = addItem(diploma);

        CommandResult result = game.submit(new UseItemCommand(slot));

        assertFalse(result.performed());
        assertEquals(0, game.depth());
        assertEquals(0, game.turn());
        assertTrue(game.player().inventory().contains(diploma));
    }

    @Test
    void diplomaReturnsPlayerToHubFromAnotherFloor() {
        game.changeFloor(1);
        QuestItem diploma = new QuestItem(QuestItem.Kind.DIPLOMA, 1);
        int slot = addItem(diploma);

        CommandResult result = new UseItemCommand(slot).execute(game);

        assertTrue(result.performed());
        assertEquals(0, game.depth());
        assertEquals(new Position(1, 1), game.player().position());
        assertTrue(game.player().inventory().contains(diploma));
    }

    @Test
    void debuggingScrollLiftsCursesFromAllCarriedEquipment() {
        Weapon weapon = new Weapon(Weapon.Kind.DAGGER, -1, false);
        Armor armor = new Armor(Armor.Kind.LEATHER, -2, false);
        Scroll scroll = new Scroll(Scroll.Kind.DEBUGGING, 1);
        addItem(weapon);
        addItem(armor);
        int slot = addItem(scroll);

        CommandResult result = new UseItemCommand(slot).execute(game);

        assertTrue(result.performed());
        assertFalse(weapon.isCursed());
        assertFalse(armor.isCursed());
        assertTrue(weapon.isKnown());
        assertTrue(armor.isKnown());
        assertFalse(game.player().inventory().contains(scroll));
    }

    @Test
    void documentationScrollExploresTheWholeFloor() {
        game = newGame("#############", "#@..........#", "#############");
        Position distantTile = new Position(10, 1);
        Scroll scroll = new Scroll(Scroll.Kind.DOCUMENTATION, 1);
        int slot = addItem(scroll);
        assertFalse(game.floor().isExplored(distantTile));

        CommandResult result = new UseItemCommand(slot).execute(game);

        assertTrue(result.performed());
        assertTrue(game.floor().isExplored(distantTile));
        assertFalse(game.player().inventory().contains(scroll));
    }

    @Test
    void contextSwitchingScrollMovesToAnUnoccupiedDistantTile() {
        game = newGame("#############", "#@..........#", "#############");
        Scroll scroll = new Scroll(Scroll.Kind.CONTEXT_SWITCHING, 1);
        int slot = addItem(scroll);
        Position origin = game.player().position();

        CommandResult result = new UseItemCommand(slot).execute(game);

        Position destination = game.player().position();
        assertTrue(result.performed());
        assertTrue(game.floor().isPassable(destination));
        assertTrue(destination.distanceTo(origin) > 5);
        assertFalse(game.player().inventory().contains(scroll));
    }

    @Test
    void contextSwitchingScrollIsConsumedWithoutMovingWhenNoDistantTileExists() {
        Scroll scroll = new Scroll(Scroll.Kind.CONTEXT_SWITCHING, 1);
        int slot = addItem(scroll);
        Position origin = game.player().position();

        CommandResult result = new UseItemCommand(slot).execute(game);

        assertTrue(result.performed());
        assertEquals(origin, game.player().position());
        assertFalse(game.player().inventory().contains(scroll));
    }

    @Test
    void codeReviewScrollFrightensVisibleMonstersButNotHiddenOnes() {
        game = newGame("#############", "#@..........#", "#############");
        Monster visible = new Monster(MonsterType.OFF_BY_ONE_GOBLIN, new Position(3, 1), false);
        Monster hidden = new Monster(MonsterType.OFF_BY_ONE_GOBLIN, new Position(10, 1), false);
        game.addMonster(visible);
        game.addMonster(hidden);
        Scroll scroll = new Scroll(Scroll.Kind.CODE_REVIEW, 1);
        int slot = addItem(scroll);
        assertTrue(game.currentFloor().isVisible(visible.position()));
        assertFalse(game.currentFloor().isVisible(hidden.position()));

        CommandResult result = new UseItemCommand(slot).execute(game);

        assertTrue(result.performed());
        assertEquals(Monster.State.FLEEING, visible.state());
        assertEquals(UseItemCommand.FEAR_TURNS, visible.fearTurns());
        assertEquals(Monster.State.WANDERING, hidden.state());
        assertEquals(0, hidden.fearTurns());
        assertFalse(game.player().inventory().contains(scroll));
    }

    private static Stream<Integer> outOfRangeSlots() {
        return Stream.of(-1, Inventory.DEFAULT_CAPACITY, Integer.MAX_VALUE);
    }

    private static Stream<Integer> healingDamageCases() {
        int healingAmount = Math.max(10, Player.STARTING_HP / 2);
        return Stream.of(0, 1, healingAmount - 1, healingAmount, healingAmount + 1, Player.STARTING_HP)
                .distinct();
    }

    private int addItem(Item item) {
        assertTrue(game.player().inventory().add(item));
        return game.player().inventory().indexOf(item);
    }

    private GameSession newGame(String... firstFloor) {
        FixedFloorSource floors = new FixedFloorSource()
                .add("Room", firstFloor)
                .add("Below", "#####", "#<..#", "#####");
        return new GameSession(7L, floors, "Tester");
    }
}
