package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.effect.EffectType;
import edu.towson.cosc442.halls7800.entity.Monster;
import edu.towson.cosc442.halls7800.entity.MonsterType;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.item.Potion;
import edu.towson.cosc442.halls7800.item.ThrownWeapon;
import edu.towson.cosc442.halls7800.world.Position;
import edu.towson.cosc442.halls7800.world.Terrain;
import org.junit.jupiter.api.Test;

class ThrowCommandTest {

    @Test
    void thrownPoisonAlwaysAffectsTargetConsumesOneAndIdentifiesTheKind() {
        GameSession game = game();
        Monster target = addMonster(game, MonsterType.OFF_BY_ONE_GOBLIN, 3);
        Potion potions = addPotion(game, Potion.Kind.POISON, 2);
        int slot = game.player().inventory().indexOf(potions);

        CommandResult result = new ThrowCommand(slot).execute(game);

        assertTrue(result.performed());
        assertEquals(game.player().actionCost(), result.timeCost());
        assertEquals(1, potions.quantity());
        assertEquals(6, target.effects().remaining(EffectType.POISONED));
        assertEquals(2, target.effects().magnitude(EffectType.POISONED));
        assertEquals(Monster.State.HUNTING, target.state());
        assertTrue(game.identification().isKnown(Potion.Kind.POISON));
        assertTrue(result.message().contains("potion of poison"));
    }

    @Test
    void repeatedThrownPoisonUsesExistingEffectStackingRules() {
        GameSession game = game();
        Monster target = addMonster(game, MonsterType.OFF_BY_ONE_GOBLIN, 3);
        target.applyEffect(EffectType.POISONED, 4, 1);
        Potion potion = addPotion(game, Potion.Kind.POISON, 1);

        new ThrowCommand(game.player().inventory().indexOf(potion)).execute(game);

        assertEquals(6, target.effects().remaining(EffectType.POISONED));
        assertEquals(3, target.effects().magnitude(EffectType.POISONED));
    }

    @Test
    void thrownConfusionAndBlindnessUseTheirSpecifiedDurations() {
        assertThrownEffect(Potion.Kind.CONFUSION, EffectType.CONFUSED, 8);
        assertThrownEffect(Potion.Kind.BLINDNESS, EffectType.BLINDED, 10);
    }

    @Test
    void poisonImmunityResistsThePotionWithoutIdentifyingIt() {
        GameSession game = game();
        Monster target = addMonster(game, MonsterType.MEMORY_LEAK_OOZE, 3);
        Potion potion = addPotion(game, Potion.Kind.POISON, 1);

        CommandResult result = new ThrowCommand(game.player().inventory().indexOf(potion)).execute(game);

        assertFalse(target.effects().has(EffectType.POISONED));
        assertFalse(game.identification().isKnown(Potion.Kind.POISON));
        assertTrue(result.message().contains("unaffected"));
        assertEquals(Monster.State.HUNTING, target.state());
    }

    @Test
    void beneficialPotionIsWastedWithoutBeingIdentified() {
        GameSession game = game();
        Monster target = addMonster(game, MonsterType.OFF_BY_ONE_GOBLIN, 3);
        Potion potion = addPotion(game, Potion.Kind.HASTE, 1);

        CommandResult result = new ThrowCommand(game.player().inventory().indexOf(potion)).execute(game);

        assertTrue(result.message().contains("wasted"));
        assertFalse(game.identification().isKnown(Potion.Kind.HASTE));
        assertEquals(Monster.State.HUNTING, target.state());
    }

    @Test
    void successfulPotionThrowAdvancesOneTurn() {
        GameSession game = game();
        addMonster(game, MonsterType.OFF_BY_ONE_GOBLIN, 3);
        Potion potion = addPotion(game, Potion.Kind.HASTE, 1);
        int slot = game.player().inventory().indexOf(potion);

        CommandResult result = game.submit(new ThrowCommand(slot));

        assertTrue(result.performed());
        assertEquals(1, game.turn());
        assertFalse(game.player().inventory().ofType(Potion.class).stream()
                .anyMatch(item -> item.kind() == Potion.Kind.HASTE));
    }

    @Test
    void potionThrowWithoutTargetIsRejectedWithoutConsumingThePotion() {
        GameSession game = game();
        Potion potion = addPotion(game, Potion.Kind.POISON, 1);
        int slot = game.player().inventory().indexOf(potion);

        CommandResult result = new ThrowCommand(slot).execute(game);

        assertFalse(result.performed());
        assertEquals(0, game.turn());
        assertTrue(game.player().inventory().contains(potion));
        assertFalse(game.identification().isKnown(Potion.Kind.POISON));
    }

    @Test
    void blockedLiquidFireThrowFallsShortWithoutAffectingMonster() {
        GameSession game = game("########", "#@.....#", "########");
        Position chasm = new Position(3, 1);
        Position landing = new Position(2, 1);
        game.floor().setTerrain(chasm, Terrain.CHASM);
        Monster target = addMonster(game, MonsterType.OFF_BY_ONE_GOBLIN, 5);
        Potion potion = addPotion(game, Potion.Kind.LIQUID_FIRE, 1);

        CommandResult result = new ThrowCommand(game.player().inventory().indexOf(potion)).execute(game);

        assertTrue(result.message().contains("falls short"));
        assertFalse(target.effects().has(EffectType.BURNING));
        assertFalse(game.identification().isKnown(Potion.Kind.LIQUID_FIRE));
        assertTrue(game.player().inventory().ofType(Potion.class).stream()
                .noneMatch(item -> item.kind() == Potion.Kind.LIQUID_FIRE));
        assertTrue(game.itemsAt(landing).isEmpty());
    }

    @Test
    void liquidFireIgnitesGrassAtTheMonsterTile() {
        GameSession game = game();
        Position grass = new Position(3, 1);
        game.floor().setTerrain(grass, Terrain.TALL_GRASS);
        Monster target = addMonster(game, MonsterType.OFF_BY_ONE_GOBLIN, 3);
        Potion potion = addPotion(game, Potion.Kind.LIQUID_FIRE, 1);

        new ThrowCommand(game.player().inventory().indexOf(potion)).execute(game);

        assertTrue(game.contents().fireAt(grass) > 0);
        assertTrue(target.effects().has(EffectType.BURNING));
        assertTrue(game.identification().isKnown(Potion.Kind.LIQUID_FIRE));
    }

    @Test
    void liquidFireCannotBurnWetMonster() {
        GameSession game = game();
        Monster target = addMonster(game, MonsterType.OFF_BY_ONE_GOBLIN, 3);
        target.applyEffect(EffectType.WET, 10, 0);
        Potion potion = addPotion(game, Potion.Kind.LIQUID_FIRE, 1);

        new ThrowCommand(game.player().inventory().indexOf(potion)).execute(game);

        assertFalse(target.effects().has(EffectType.BURNING));
        assertFalse(game.identification().isKnown(Potion.Kind.LIQUID_FIRE));
    }

    @Test
    void fireImmuneMonsterResistsThrownLiquidFireWithoutIdentifyingIt() {
        GameSession game = game();
        Monster target = addMonster(game, MonsterType.FIREWALL_ELEMENTAL, 3);
        Potion potion = addPotion(game, Potion.Kind.LIQUID_FIRE, 1);

        new ThrowCommand(game.player().inventory().indexOf(potion)).execute(game);

        assertFalse(target.effects().has(EffectType.BURNING));
        assertFalse(game.identification().isKnown(Potion.Kind.LIQUID_FIRE));
    }

    @Test
    void throwingDartsStillUsesTheExistingMissileLandingBehavior() {
        GameSession game = game();
        Monster target = addMonster(game, MonsterType.OFF_BY_ONE_GOBLIN, 3);
        ThrownWeapon darts = new ThrownWeapon(ThrownWeapon.Kind.DART, 2);
        assertTrue(game.player().inventory().add(darts));
        int slot = game.player().inventory().indexOf(darts);

        CommandResult result = new ThrowCommand(slot).execute(game);

        assertTrue(result.performed());
        assertEquals(1, darts.quantity());
        assertTrue(game.itemsAt(target.position()).stream()
                .anyMatch(item -> item instanceof ThrownWeapon));
    }

    @Test
    void recordedPotionThrowReplaysWithTheSameResult() {
        GameSession original = game();
        Monster originalTarget = addMonster(original, MonsterType.OFF_BY_ONE_GOBLIN, 3);
        Potion originalPotion = addPotion(original, Potion.Kind.POISON, 1);
        int originalSlot = original.player().inventory().indexOf(originalPotion);
        assertTrue(original.submit(new ThrowCommand(originalSlot)).performed());

        GameSession replay = game();
        Monster replayTarget = addMonster(replay, MonsterType.OFF_BY_ONE_GOBLIN, 3);
        Potion replayPotion = addPotion(replay, Potion.Kind.POISON, 1);
        for (String action : original.recording()) {
            CommandCodec.apply(replay, action);
        }

        assertEquals(original.recording(), replay.recording());
        assertEquals(originalTarget.effects().remaining(EffectType.POISONED),
                replayTarget.effects().remaining(EffectType.POISONED));
        assertEquals(originalTarget.effects().magnitude(EffectType.POISONED),
                replayTarget.effects().magnitude(EffectType.POISONED));
        assertEquals(original.identification().knownPotions(), replay.identification().knownPotions());
        assertEquals(originalPotion.quantity(), replayPotion.quantity());
        assertEquals(original.render(), replay.render());
    }

    private void assertThrownEffect(Potion.Kind kind, EffectType effect, int duration) {
        GameSession game = game();
        Monster target = addMonster(game, MonsterType.OFF_BY_ONE_GOBLIN, 3);
        Potion potion = addPotion(game, kind, 1);

        new ThrowCommand(game.player().inventory().indexOf(potion)).execute(game);

        assertEquals(duration, target.effects().remaining(effect));
        assertTrue(game.identification().isKnown(kind));
    }

    private Potion addPotion(GameSession game, Potion.Kind kind, int quantity) {
        assertTrue(game.player().inventory().add(new Potion(kind, quantity)));
        return game.player().inventory().ofType(Potion.class).stream()
                .filter(potion -> potion.kind() == kind)
                .findFirst()
                .orElseThrow();
    }

    private Monster addMonster(GameSession game, MonsterType type, int x) {
        Monster monster = new Monster(type, new Position(x, 1), false);
        game.addMonster(monster);
        return monster;
    }

    private GameSession game() {
        return game("#######", "#@....#", "#######");
    }

    private GameSession game(String... firstFloor) {
        FixedFloorSource floors = new FixedFloorSource()
                .add("Test floor", firstFloor)
                .add("Below", "#####", "#<..#", "#####");
        return new GameSession(12L, floors, "Tester");
    }
}
