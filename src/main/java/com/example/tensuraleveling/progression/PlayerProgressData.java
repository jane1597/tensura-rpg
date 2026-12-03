package com.example.tensuraleveling.progression;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Optional;

/** Persistent per-player progression data. Stored by NeoForge's entity attachment system. */
public final class PlayerProgressData {
    public static final int MAX_LEVEL = 1_000_000;
    public static final Codec<PlayerProgressData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(1, MAX_LEVEL).optionalFieldOf("level", 1).forGetter(PlayerProgressData::getLevel),
            Codec.LONG.optionalFieldOf("xp", 0L).forGetter(PlayerProgressData::getXp),
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("points", 0).forGetter(PlayerProgressData::getUnspentPoints),
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("strength", 0).forGetter(PlayerProgressData::getStrength),
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("vitality", 0).forGetter(PlayerProgressData::getVitality),
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("agility", 0).forGetter(PlayerProgressData::getAgility),
            // Read the new field first. If an older save has only "magicule", migrate those points to Potential.
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("potential")
                    .forGetter(data -> Optional.of(data.getPotential())),
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("magicule")
                    .forGetter(data -> Optional.<Integer>empty()),
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("defense", 0).forGetter(PlayerProgressData::getDefense),
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("intelligence", 0).forGetter(PlayerProgressData::getIntelligence),
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("magic", 0).forGetter(PlayerProgressData::getMagic)
    ).apply(instance, PlayerProgressData::new));

    private int level;
    private long xp;
    private int unspentPoints;
    private int strength;
    private int vitality;
    private int agility;
    private int potential;
    private int defense;
    private int intelligence;
    private int magic;

    public PlayerProgressData() {
        this(1, 0L, 0, 0, 0, 0, Optional.of(0), Optional.empty(), 0, 0, 0);
    }

    private PlayerProgressData(int level, long xp, int unspentPoints,
                               int strength, int vitality, int agility,
                               Optional<Integer> potential, Optional<Integer> legacyMagicule,
                               int defense, int intelligence, int magic) {
        this.level = Math.max(1, Math.min(MAX_LEVEL, level));
        this.xp = Math.max(0L, xp);
        this.unspentPoints = Math.max(0, unspentPoints);
        this.strength = Math.max(0, strength);
        this.vitality = Math.max(0, vitality);
        this.agility = Math.max(0, agility);
        this.potential = Math.max(0, potential.orElseGet(() -> legacyMagicule.orElse(0)));
        this.defense = Math.max(0, defense);
        this.intelligence = Math.max(0, intelligence);
        this.magic = Math.max(0, magic);
    }

    /** Adds XP and returns how many levels were gained. */
    public int addExperience(long amount) {
        if (amount <= 0 || level >= MAX_LEVEL) {
            return 0;
        }

        xp = (Long.MAX_VALUE - xp < amount) ? Long.MAX_VALUE : xp + amount;
        int levelsGained = 0;
        while (level < MAX_LEVEL) {
            long required = xpToNextLevel(level);
            if (xp < required) {
                break;
            }
            xp -= required;
            level++;
            unspentPoints = (int) Math.min(Integer.MAX_VALUE, (long) unspentPoints + 5L);
            levelsGained++;
        }
        return levelsGained;
    }

    /** XP needed to progress from the supplied level to the next level. */
    public static long xpToNextLevel(int currentLevel) {
        long level = Math.max(1, currentLevel);
        return 100L + (level * 35L) + (5L * level * level);
    }

    public boolean spendPoints(String statName, int amount) {
        if (amount <= 0 || amount > unspentPoints) {
            return false;
        }
        String stat = statName.toLowerCase(java.util.Locale.ROOT);
        switch (stat) {
            case "strength" -> strength = safeAdd(strength, amount);
            case "vitality" -> vitality = safeAdd(vitality, amount);
            case "agility" -> agility = safeAdd(agility, amount);
            case "potential" -> potential = safeAdd(potential, amount);
            case "defense" -> defense = safeAdd(defense, amount);
            case "intelligence" -> intelligence = safeAdd(intelligence, amount);
            case "magic" -> magic = safeAdd(magic, amount);
            default -> {
                return false;
            }
        }
        unspentPoints -= amount;
        return true;
    }

    private static int safeAdd(int current, int amount) {
        return (int) Math.min(Integer.MAX_VALUE, (long) current + amount);
    }

    public int getLevel() { return level; }
    public long getXp() { return xp; }
    public int getUnspentPoints() { return unspentPoints; }
    public int getStrength() { return strength; }
    public int getVitality() { return vitality; }
    public int getAgility() { return agility; }
    public int getPotential() { return potential; }
    public int getDefense() { return defense; }
    public int getIntelligence() { return intelligence; }
    public int getMagic() { return magic; }
}
