package edu.towson.cosc442.halls7800.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.entity.Player;
import edu.towson.cosc442.halls7800.item.Identification;
import edu.towson.cosc442.halls7800.item.Item;
import edu.towson.cosc442.halls7800.item.ItemGenerator;
import edu.towson.cosc442.halls7800.item.Potion;
import edu.towson.cosc442.halls7800.item.QuestItem;
import edu.towson.cosc442.halls7800.item.Weapon;
import edu.towson.cosc442.halls7800.util.SplitMixRng;
import edu.towson.cosc442.halls7800.world.Position;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ShopTest {

    private Player player;
    private Shop shop;
    private Identification identification;

    @BeforeEach
    void setUp() {
        player = new Player("Tester", new Position(1, 1));
        shop = new Shop(new ItemGenerator(), new SplitMixRng(7L));
        identification = new Identification(new SplitMixRng(11L));
    }

    @Test
    void successfulPurchaseChargesPlayerAndIdentifiesPotion() {
        Item item = shop.stock().get(0);
        int price = Shop.buyPrice(item);
        int stockSize = shop.stock().size();
        player.addGold(price);

        shop.buy(0, player, identification);

        assertEquals(0, player.gold());
        assertEquals(stockSize - 1, shop.stock().size());
        assertFalse(shop.stock().contains(item));
        assertEquals(1, player.inventory().ofType(Potion.class).stream()
                .filter(potion -> potion.kind() == Potion.Kind.HEALING)
                .mapToInt(Potion::quantity)
                .sum());
        assertTrue(identification.isKnown(Potion.Kind.HEALING));
    }

    @Test
    void fullInventoryPurchaseDoesNotChargeOrRemoveStock() {
        fillInventoryToCapacity();
        Item item = shop.stock().get(2);
        int price = Shop.buyPrice(item);
        player.addGold(price);
        int stockSize = shop.stock().size();

        shop.buy(2, player, identification);

        assertEquals(price, player.gold());
        assertEquals(stockSize, shop.stock().size());
        assertTrue(shop.stock().contains(item));
        assertFalse(player.inventory().ofType(Potion.class).stream()
                .anyMatch(potion -> potion.kind() == Potion.Kind.SHIELDING));
    }

    @Test
    void fullInventoryCanPurchasePotionThatStacks() {
        Potion healingPotion = new Potion(Potion.Kind.HEALING, 1);
        assertTrue(player.inventory().add(healingPotion));
        fillInventoryToCapacity();
        Item item = shop.stock().get(0);
        int price = Shop.buyPrice(item);
        player.addGold(price);

        shop.buy(0, player, identification);

        assertEquals(0, player.gold());
        assertEquals(player.inventory().capacity(), player.inventory().size());
        assertEquals(2, healingPotion.quantity());
        assertFalse(shop.stock().contains(item));
    }

    @Test
    void insufficientGoldLeavesPlayerAndStockUnchanged() {
        Item item = shop.stock().get(0);
        int price = Shop.buyPrice(item);
        player.addGold(price - 1);
        int stockSize = shop.stock().size();

        shop.buy(0, player, identification);

        assertEquals(price - 1, player.gold());
        assertEquals(stockSize, shop.stock().size());
        assertTrue(shop.stock().contains(item));
        assertTrue(player.inventory().ofType(Potion.class).isEmpty());
        assertFalse(identification.isKnown(Potion.Kind.HEALING));
    }

    @Test
    void invalidStockIndexLeavesPlayerAndStockUnchanged() {
        player.addGold(100);
        int gold = player.gold();
        var stockBefore = shop.stock().stream().toList();

        shop.buy(-1, player, identification);
        shop.buy(stockBefore.size(), player, identification);

        assertEquals(gold, player.gold());
        assertEquals(stockBefore, shop.stock());
        assertTrue(player.inventory().items().isEmpty());
    }

    @Test
    void sellingStackPaysForQuantityAndAddsItToStock() {
        Potion potions = new Potion(Potion.Kind.HEALING, 3);
        assertTrue(player.inventory().add(potions));
        int expectedGold = Shop.sellPrice(potions);

        shop.sell(potions, player, identification);

        assertEquals(expectedGold, player.gold());
        assertFalse(player.inventory().contains(potions));
        assertTrue(shop.stock().contains(potions));
    }

    @Test
    void equippedWeaponCannotBeSold() {
        Weapon weapon = new Weapon(Weapon.Kind.DAGGER, 0, true);
        assertTrue(player.inventory().add(weapon));
        player.setWeapon(weapon);

        shop.sell(weapon, player, identification);

        assertEquals(0, player.gold());
        assertTrue(player.inventory().contains(weapon));
        assertFalse(shop.stock().contains(weapon));
    }

    @Test
    void questItemCannotBeSold() {
        QuestItem page = new QuestItem(QuestItem.Kind.REQUIREMENTS_PAGE, 3);
        assertTrue(player.inventory().add(page));

        shop.sell(page, player, identification);

        assertEquals(0, player.gold());
        assertTrue(player.inventory().contains(page));
        assertFalse(shop.stock().contains(page));
    }

    private void fillInventoryToCapacity() {
        while (!player.inventory().isFull()) {
            assertTrue(player.inventory().add(new Weapon(Weapon.Kind.DAGGER, 0, true)));
        }
    }
}
