package edu.towson.cosc442.halls7800.entity;

import edu.towson.cosc442.halls7800.combat.AttackProfile;
import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.world.Position;

/**
 * A black-and-gold tiger cub who joins the player after they rub the Atrium's tiger statue.
 * The companion follows the player between floors and attacks nearby monsters, growing stronger
 * as the player levels up. Monsters may attack the companion; a knocked-out companion retreats
 * to the Atrium to rest and rejoins the next time the player is there.
 */
public class Companion extends Creature {

    /** The default cub's name. */
    public static final String NAME = "Doc";
    /** The Shifu Easter egg's cub name. */
    public static final String TIGRESS_NAME = "Tigress";
    /** HP at player level 1. */
    public static final int BASE_HP = 20;
    /** HP at player level 1 for Tigress. */
    public static final int TIGRESS_BASE_HP = 35;
    /** Minimum attack damage at player level 1. */
    public static final int BASE_MIN_DAMAGE = 2;
    /** Maximum attack damage at player level 1. */
    public static final int BASE_MAX_DAMAGE = 5;
    /** Minimum attack damage at player level 1 for Tigress. */
    public static final int TIGRESS_MIN_DAMAGE = 5;
    /** Maximum attack damage at player level 1 for Tigress. */
    public static final int TIGRESS_MAX_DAMAGE = 8;
    /** Extra maximum HP per player level above 1. */
    public static final int HP_PER_LEVEL = 3;
    /** Turns between the companion's natural healing of 1 HP. */
    public static final int REGEN_INTERVAL = 5;

    private final int baseMinDamage;
    private final int baseMaxDamage;
    private int level = 1;
    private int kills;
    private int turnsSinceRegen;

    /**
     * @param position where the companion appears
     */
    public Companion(Position position) {
        this(position, NAME, BASE_HP, BASE_MIN_DAMAGE, BASE_MAX_DAMAGE);
    }

    /**
     * @param position where the companion appears
     * @param name the companion's display name
     * @param baseHp the companion's maximum HP at player level 1
     * @param minDamage the companion's minimum attack damage at player level 1
     * @param maxDamage the companion's maximum attack damage at player level 1
     */
    public Companion(Position position, String name, int baseHp, int minDamage, int maxDamage) {
        super(name, position, baseHp);
        if (minDamage < 0 || maxDamage < minDamage) {
            throw new IllegalArgumentException("Invalid companion damage range " + minDamage + "-" + maxDamage);
        }
        this.baseMinDamage = minDamage;
        this.baseMaxDamage = maxDamage;
        setBaseAccuracy(6);
        setBaseEvasion(5);
        setBaseArmor(1);
    }

    /**
     * Grows the companion to match the player's level.
     *
     * @param playerLevel the player's current level
     */
    public void syncLevel(int playerLevel) {
        if (playerLevel > level) {
            int gained = playerLevel - level;
            level = playerLevel;
            setMaxHp(maxHp() + gained * HP_PER_LEVEL);
            heal(gained * HP_PER_LEVEL);
        }
    }

    /** @return the level the companion has grown to */
    public int level() {
        return level;
    }

    @Override
    public int accuracy() {
        return super.accuracy() + level / 2;
    }

    @Override
    public AttackProfile meleeAttack() {
        int bonus = level / 3;
        return AttackProfile.basic(accuracy(), baseMinDamage + bonus, baseMaxDamage + bonus, 8, "bite");
    }

    @Override
    public String subject() {
        return name();
    }

    @Override
    public String object() {
        return name();
    }

    /** @return monsters the companion has defeated */
    public int kills() {
        return kills;
    }

    /** Records one monster defeated by the companion. */
    public void recordKill() {
        kills++;
    }

    /**
     * Heals 1 HP every {@link #REGEN_INTERVAL} of the companion's turns.
     */
    void regenerate() {
        turnsSinceRegen++;
        if (turnsSinceRegen >= REGEN_INTERVAL) {
            turnsSinceRegen = 0;
            heal(1);
        }
    }

    @Override
    protected int act(GameSession session) {
        return CompanionAi.takeTurn(this, session);
    }
}
