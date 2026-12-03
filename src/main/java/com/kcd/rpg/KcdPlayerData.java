package com.kcd.rpg;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/**
 * All RPG data of a single player: stats, skills, perk points and vitals.
 *
 * <p>An instance is stored as an attachment on the player entity (see
 * {@code com.kcd.attachment.KcdAttachments}). The server owns it; the client only receives a copy
 * through the attachment sync and must never modify it.
 *
 * <p>Every mutator marks the data dirty. The server tick sends the data to the owning client at a
 * throttled rate, or immediately after a level-up.
 */
public final class KcdPlayerData {
    /** Nourishment above this value counts as overeating. */
    public static final float NOURISHMENT_OVEREATING = 100.0F;
    /** Nourishment can exceed 100 when the character overeats. */
    public static final float NOURISHMENT_MAX = 120.0F;
    public static final float ENERGY_MAX = 100.0F;

    private static final float DEFAULT_STAMINA = 65.0F;

    public static final StreamCodec<RegistryFriendlyByteBuf, KcdPlayerData> STREAM_CODEC =
            StreamCodec.of(KcdPlayerData::write, KcdPlayerData::read);

    private final int[] statLevels = new int[Stat.COUNT];
    private final int[] statXp = new int[Stat.COUNT];
    private final int[] statPerkPoints = new int[Stat.COUNT];
    private final int[] skillLevels = new int[Skill.COUNT];
    private final int[] skillXp = new int[Skill.COUNT];
    private final int[] skillPerkPoints = new int[Skill.COUNT];

    private float stamina;
    private float staminaCap;
    private float nourishment = NOURISHMENT_OVEREATING;
    private float energy = ENERGY_MAX;

    private boolean winded;
    private int staminaRegenDelay;
    private int ticksSinceHurt;
    private int starvationTimer;
    private float healthRegenProgress;
    private float travelDistance;
    private int mainPerkPoints;

    private transient boolean dirty;
    private transient boolean urgentDirty;

    public KcdPlayerData() {
        for (int i = 0; i < Stat.COUNT; i++) {
            statLevels[i] = RpgLevel.MIN;
        }
        for (int i = 0; i < Skill.COUNT; i++) {
            skillLevels[i] = RpgLevel.MIN;
        }
        this.stamina = DEFAULT_STAMINA;
        this.staminaCap = DEFAULT_STAMINA;
    }

    // ------------------------------------------------------------------ stats

    public int getStatLevel(Stat stat) {
        return statLevels[stat.ordinal()];
    }

    public int getStatXp(Stat stat) {
        return statXp[stat.ordinal()];
    }

    /** @return unspent perk points of this stat. */
    public int getStatPerkPoints(Stat stat) {
        return statPerkPoints[stat.ordinal()];
    }

    /**
     * Adds experience to a stat.
     *
     * @return {@code true} if the stat gained at least one level.
     */
    public boolean grantStatXp(Stat stat, int amount) {
        if (amount <= 0) {
            return false;
        }
        int index = stat.ordinal();
        int oldLevel = statLevels[index];
        if (oldLevel >= RpgLevel.MAX) {
            return false;
        }
        int oldMainLevel = computeMainLevel();
        int newLevel = addXp(statLevels, statXp, index, amount);
        if (newLevel == oldLevel) {
            markDirty();
            return false;
        }
        statPerkPoints[index] += stat.perkPointsAt(newLevel) - stat.perkPointsAt(oldLevel);
        awardMainPerkPoints(oldMainLevel, computeMainLevel());
        markUrgent();
        return true;
    }

    /** Sets a stat level directly (commands and trainers). */
    public void setStatLevel(Stat stat, int level) {
        int index = stat.ordinal();
        int oldLevel = statLevels[index];
        int newLevel = Mth.clamp(level, RpgLevel.MIN, RpgLevel.MAX);
        int oldMainLevel = computeMainLevel();
        statLevels[index] = newLevel;
        statXp[index] = 0;
        statPerkPoints[index] = Math.max(0, statPerkPoints[index] + stat.perkPointsAt(newLevel) - stat.perkPointsAt(oldLevel));
        awardMainPerkPoints(oldMainLevel, computeMainLevel());
        markUrgent();
    }

    /**
     * @return the overall character level, derived from the four primary stats.
     */
    public int getMainLevel() {
        return computeMainLevel();
    }

    /** @return unspent perk points earned from the overall character level. */
    public int getMainPerkPoints() {
        return mainPerkPoints;
    }

    private int computeMainLevel() {
        int sum = 0;
        for (int level : statLevels) {
            sum += level;
        }
        return Mth.clamp(Math.round((float) sum / Stat.COUNT), RpgLevel.MIN, RpgLevel.MAX);
    }

    private void awardMainPerkPoints(int oldMainLevel, int newMainLevel) {
        int gained = newMainLevel / 2 - oldMainLevel / 2;
        if (gained > 0) {
            mainPerkPoints += gained;
        }
    }

    // ----------------------------------------------------------------- skills

    public int getSkillLevel(Skill skill) {
        return skillLevels[skill.ordinal()];
    }

    public int getSkillXp(Skill skill) {
        return skillXp[skill.ordinal()];
    }

    /** @return unspent perk points of this skill. */
    public int getSkillPerkPoints(Skill skill) {
        return skillPerkPoints[skill.ordinal()];
    }

    /**
     * Adds experience to a skill.
     *
     * @return {@code true} if the skill gained at least one level.
     */
    public boolean grantSkillXp(Skill skill, int amount) {
        if (amount <= 0) {
            return false;
        }
        int index = skill.ordinal();
        int oldLevel = skillLevels[index];
        if (oldLevel >= RpgLevel.MAX) {
            return false;
        }
        int newLevel = addXp(skillLevels, skillXp, index, amount);
        if (newLevel == oldLevel) {
            markDirty();
            return false;
        }
        skillPerkPoints[index] += skill.perkPointsAt(newLevel) - skill.perkPointsAt(oldLevel);
        markUrgent();
        return true;
    }

    /** Sets a skill level directly (commands and trainers). */
    public void setSkillLevel(Skill skill, int level) {
        int index = skill.ordinal();
        int oldLevel = skillLevels[index];
        int newLevel = Mth.clamp(level, RpgLevel.MIN, RpgLevel.MAX);
        skillLevels[index] = newLevel;
        skillXp[index] = 0;
        skillPerkPoints[index] = Math.max(0, skillPerkPoints[index] + skill.perkPointsAt(newLevel) - skill.perkPointsAt(oldLevel));
        markUrgent();
    }

    private static int addXp(int[] levels, int[] xp, int index, int amount) {
        int level = levels[index];
        int total = xp[index] + amount;
        while (level < RpgLevel.MAX && total >= RpgLevel.xpToNext(level)) {
            total -= RpgLevel.xpToNext(level);
            level++;
        }
        if (level >= RpgLevel.MAX) {
            level = RpgLevel.MAX;
            total = 0;
        }
        levels[index] = level;
        xp[index] = total;
        return level;
    }

    // ----------------------------------------------------------------- vitals

    public float getStamina() {
        return stamina;
    }

    public void setStamina(float value) {
        this.stamina = Math.max(0.0F, value);
        markDirty();
    }

    /** @return the current effective stamina cap, computed by the server from vitals and health. */
    public float getStaminaCap() {
        return staminaCap;
    }

    public void setStaminaCap(float value) {
        this.staminaCap = Math.max(1.0F, value);
        markDirty();
    }

    public float getNourishment() {
        return nourishment;
    }

    public void setNourishment(float value) {
        this.nourishment = Mth.clamp(value, 0.0F, NOURISHMENT_MAX);
        markDirty();
    }

    public void addNourishment(float delta) {
        setNourishment(nourishment + delta);
    }

    public float getEnergy() {
        return energy;
    }

    public void setEnergy(float value) {
        this.energy = Mth.clamp(value, 0.0F, ENERGY_MAX);
        markDirty();
    }

    public void addEnergy(float delta) {
        setEnergy(energy + delta);
    }

    /** @return {@code true} while the character is out of breath after emptying the stamina bar. */
    public boolean isWinded() {
        return winded;
    }

    public void setWinded(boolean value) {
        this.winded = value;
        markDirty();
    }

    /** @return ticks left before stamina starts to regenerate. */
    public int getStaminaRegenDelay() {
        return staminaRegenDelay;
    }

    public void setStaminaRegenDelay(int ticks) {
        this.staminaRegenDelay = Math.max(0, ticks);
    }

    /** @return ticks since the character last took damage. */
    public int getTicksSinceHurt() {
        return ticksSinceHurt;
    }

    public void incrementTicksSinceHurt() {
        if (ticksSinceHurt < Integer.MAX_VALUE) {
            ticksSinceHurt++;
        }
    }

    public void resetTicksSinceHurt() {
        this.ticksSinceHurt = 0;
    }

    /** @return the starvation timer after it has been advanced by one tick. */
    public int incrementStarvationTimer() {
        return ++starvationTimer;
    }

    public void resetStarvationTimer() {
        this.starvationTimer = 0;
    }

    /** @return the accumulated health regeneration after adding {@code amount}. */
    public float addHealthRegenProgress(float amount) {
        healthRegenProgress = Math.max(0.0F, healthRegenProgress + amount);
        return healthRegenProgress;
    }

    /** @return the accumulated travel distance after adding {@code amount}. */
    public float addTravelDistance(float amount) {
        travelDistance += amount;
        return travelDistance;
    }

    public void consumeTravelDistance(float amount) {
        travelDistance = Math.max(0.0F, travelDistance - amount);
    }

    // ------------------------------------------------------------ dirty state

    public boolean isDirty() {
        return dirty;
    }

    public boolean isUrgentDirty() {
        return urgentDirty;
    }

    public void clearDirty() {
        this.dirty = false;
        this.urgentDirty = false;
    }

    private void markDirty() {
        this.dirty = true;
    }

    private void markUrgent() {
        this.dirty = true;
        this.urgentDirty = true;
    }

    // ----------------------------------------------------------- serialization

    /** Serializes the data for the save file. Entries are keyed by name so that reordering the enums is safe. */
    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();

        CompoundTag stats = new CompoundTag();
        for (Stat stat : Stat.values()) {
            int i = stat.ordinal();
            stats.put(stat.getSerializedName(), saveEntry(statLevels[i], statXp[i], statPerkPoints[i]));
        }
        tag.put("stats", stats);

        CompoundTag skills = new CompoundTag();
        for (Skill skill : Skill.values()) {
            int i = skill.ordinal();
            skills.put(skill.getSerializedName(), saveEntry(skillLevels[i], skillXp[i], skillPerkPoints[i]));
        }
        tag.put("skills", skills);

        tag.putFloat("stamina", stamina);
        tag.putFloat("staminaCap", staminaCap);
        tag.putFloat("nourishment", nourishment);
        tag.putFloat("energy", energy);
        tag.putBoolean("winded", winded);
        tag.putInt("staminaRegenDelay", staminaRegenDelay);
        tag.putInt("ticksSinceHurt", ticksSinceHurt);
        tag.putInt("starvationTimer", starvationTimer);
        tag.putFloat("healthRegenProgress", healthRegenProgress);
        tag.putFloat("travelDistance", travelDistance);
        tag.putInt("mainPerkPoints", mainPerkPoints);
        return tag;
    }

    /** Reads data written by {@link #save()}. Missing entries fall back to their defaults. */
    public static KcdPlayerData load(CompoundTag tag) {
        KcdPlayerData data = new KcdPlayerData();

        CompoundTag stats = tag.getCompound("stats");
        for (Stat stat : Stat.values()) {
            int i = stat.ordinal();
            CompoundTag entry = stats.getCompound(stat.getSerializedName());
            data.statLevels[i] = Mth.clamp(readInt(entry, "level", RpgLevel.MIN), RpgLevel.MIN, RpgLevel.MAX);
            data.statXp[i] = data.statLevels[i] >= RpgLevel.MAX ? 0 : Math.max(0, readInt(entry, "xp", 0));
            data.statPerkPoints[i] = Math.max(0, readInt(entry, "perkPoints", 0));
        }

        CompoundTag skills = tag.getCompound("skills");
        for (Skill skill : Skill.values()) {
            int i = skill.ordinal();
            CompoundTag entry = skills.getCompound(skill.getSerializedName());
            data.skillLevels[i] = Mth.clamp(readInt(entry, "level", RpgLevel.MIN), RpgLevel.MIN, RpgLevel.MAX);
            data.skillXp[i] = data.skillLevels[i] >= RpgLevel.MAX ? 0 : Math.max(0, readInt(entry, "xp", 0));
            data.skillPerkPoints[i] = Math.max(0, readInt(entry, "perkPoints", 0));
        }

        data.stamina = Math.max(0.0F, tag.getFloat("stamina"));
        data.staminaCap = Math.max(1.0F, tag.getFloat("staminaCap"));
        data.nourishment = Mth.clamp(tag.getFloat("nourishment"), 0.0F, NOURISHMENT_MAX);
        data.energy = Mth.clamp(tag.getFloat("energy"), 0.0F, ENERGY_MAX);
        data.winded = tag.getBoolean("winded");
        data.staminaRegenDelay = Math.max(0, tag.getInt("staminaRegenDelay"));
        data.ticksSinceHurt = Math.max(0, tag.getInt("ticksSinceHurt"));
        data.starvationTimer = Math.max(0, tag.getInt("starvationTimer"));
        data.healthRegenProgress = Math.max(0.0F, tag.getFloat("healthRegenProgress"));
        data.travelDistance = Math.max(0.0F, tag.getFloat("travelDistance"));
        data.mainPerkPoints = Math.max(0, tag.getInt("mainPerkPoints"));
        return data;
    }

    private static CompoundTag saveEntry(int level, int xp, int perkPoints) {
        CompoundTag entry = new CompoundTag();
        entry.putInt("level", level);
        entry.putInt("xp", xp);
        entry.putInt("perkPoints", perkPoints);
        return entry;
    }

    private static int readInt(CompoundTag tag, String key, int fallback) {
        return tag.contains(key) ? tag.getInt(key) : fallback;
    }

    private static void write(RegistryFriendlyByteBuf buf, KcdPlayerData data) {
        for (int i = 0; i < Stat.COUNT; i++) {
            buf.writeVarInt(data.statLevels[i]);
            buf.writeVarInt(data.statXp[i]);
            buf.writeVarInt(data.statPerkPoints[i]);
        }
        for (int i = 0; i < Skill.COUNT; i++) {
            buf.writeVarInt(data.skillLevels[i]);
            buf.writeVarInt(data.skillXp[i]);
            buf.writeVarInt(data.skillPerkPoints[i]);
        }
        buf.writeFloat(data.stamina);
        buf.writeFloat(data.staminaCap);
        buf.writeFloat(data.nourishment);
        buf.writeFloat(data.energy);
        buf.writeBoolean(data.winded);
        buf.writeVarInt(data.mainPerkPoints);
    }

    private static KcdPlayerData read(RegistryFriendlyByteBuf buf) {
        KcdPlayerData data = new KcdPlayerData();
        for (int i = 0; i < Stat.COUNT; i++) {
            data.statLevels[i] = buf.readVarInt();
            data.statXp[i] = buf.readVarInt();
            data.statPerkPoints[i] = buf.readVarInt();
        }
        for (int i = 0; i < Skill.COUNT; i++) {
            data.skillLevels[i] = buf.readVarInt();
            data.skillXp[i] = buf.readVarInt();
            data.skillPerkPoints[i] = buf.readVarInt();
        }
        data.stamina = buf.readFloat();
        data.staminaCap = buf.readFloat();
        data.nourishment = buf.readFloat();
        data.energy = buf.readFloat();
        data.winded = buf.readBoolean();
        data.mainPerkPoints = buf.readVarInt();
        return data;
    }
}
