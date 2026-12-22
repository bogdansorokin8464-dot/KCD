package com.zimovka.health;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

import java.util.EnumMap;
import java.util.Map;

/** Everything the mod remembers about one player: diseases, medicine, immunity and exposure. */
public final class PlayerHealth {
    public static final float DEFAULT_IMMUNITY = 60;

    /** One active disease. */
    public static final class Case {
        private float severity;
        private float trend;

        private Case(float severity) {
            this.severity = severity;
        }

        public float severity() {
            return severity;
        }

        public int stage() {
            return Disease.stage(severity);
        }

        /** Change of severity during the last second: positive means getting worse. */
        public float trend() {
            return trend;
        }
    }

    private final EnumMap<Disease, Case> cases = new EnumMap<>(Disease.class);
    private final EnumMap<Medicine, Integer> medicine = new EnumMap<>(Medicine.class);
    private final EnumMap<Disease, Integer> resistance = new EnumMap<>(Disease.class);

    private float immunity = DEFAULT_IMMUNITY;
    /** Exposure meters from 0 to 100; a full meter may make the player ill. */
    private float chill;
    private float frost;
    private float heat;
    /** From 0 (dry) to 1 (soaked). */
    private float wetness;
    /** Seconds during which wounds cannot get infected. */
    private int protection;
    /** Seconds of the bonus a full night of sleep gives. */
    private int rested;

    // Not saved: timers of the symptoms.
    int coughCooldown;
    int damageTimer;
    boolean nearHeat;
    int nearHeatAge;

    /** Whether a fire or another source of warmth was in reach the last time the server looked. */
    public boolean nearHeat() {
        return nearHeat;
    }

    public boolean has(Disease disease) {
        return cases.containsKey(disease);
    }

    public Case get(Disease disease) {
        return cases.get(disease);
    }

    /** Active diseases in the order of {@link Disease}. */
    public Map<Disease, Case> cases() {
        return cases;
    }

    public int stage(Disease disease) {
        Case active = cases.get(disease);
        return active == null ? 0 : active.stage();
    }

    /** Adds a disease or changes the severity of an active one; zero or less removes it. */
    public void setSeverity(Disease disease, float severity) {
        if (severity <= 0) {
            cases.remove(disease);
            return;
        }
        float clamped = Math.min(severity, Disease.MAX_SEVERITY);
        Case active = cases.get(disease);
        if (active == null) {
            cases.put(disease, new Case(clamped));
        } else {
            active.severity = clamped;
        }
    }

    void setTrend(Disease disease, float trend) {
        Case active = cases.get(disease);
        if (active != null) {
            active.trend = trend;
        }
    }

    public void cureAll() {
        cases.clear();
        chill = 0;
        frost = 0;
        heat = 0;
    }

    public int medicineSeconds(Medicine remedy) {
        return medicine.getOrDefault(remedy, 0);
    }

    public boolean isActive(Medicine remedy) {
        return medicineSeconds(remedy) > 0;
    }

    void setMedicine(Medicine remedy, int seconds) {
        if (seconds > 0) {
            medicine.put(remedy, seconds);
        } else {
            medicine.remove(remedy);
        }
    }

    /** Whether any remedy that works against the disease is active. */
    public boolean isTreated(Disease disease) {
        Case active = cases.get(disease);
        if (active == null) {
            return false;
        }
        for (Medicine remedy : medicine.keySet()) {
            if (remedy.power(disease, active.severity) > 0) {
                return true;
            }
        }
        return false;
    }

    public int resistanceSeconds(Disease disease) {
        return resistance.getOrDefault(disease, 0);
    }

    void setResistance(Disease disease, int seconds) {
        if (seconds > 0) {
            resistance.put(disease, seconds);
        } else {
            resistance.remove(disease);
        }
    }

    public float immunity() {
        return immunity;
    }

    public void setImmunity(float value) {
        immunity = Mth.clamp(value, 0, 100);
    }

    public float chill() {
        return chill;
    }

    public void setChill(float value) {
        chill = Mth.clamp(value, 0, 100);
    }

    public float frost() {
        return frost;
    }

    public void setFrost(float value) {
        frost = Mth.clamp(value, 0, 100);
    }

    public float heat() {
        return heat;
    }

    public void setHeat(float value) {
        heat = Mth.clamp(value, 0, 100);
    }

    public float wetness() {
        return wetness;
    }

    public void setWetness(float value) {
        wetness = Mth.clamp(value, 0, 1);
    }

    public int protectionSeconds() {
        return protection;
    }

    void setProtection(int seconds) {
        protection = Math.max(0, seconds);
    }

    public int restedSeconds() {
        return rested;
    }

    public void setRested(int seconds) {
        rested = Math.max(0, seconds);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        CompoundTag diseases = new CompoundTag();
        cases.forEach((disease, active) -> {
            CompoundTag entry = new CompoundTag();
            entry.putFloat("severity", active.severity);
            entry.putFloat("trend", active.trend);
            diseases.put(disease.id(), entry);
        });
        tag.put("diseases", diseases);
        CompoundTag remedies = new CompoundTag();
        medicine.forEach((remedy, seconds) -> remedies.putInt(remedy.id(), seconds));
        tag.put("medicine", remedies);
        CompoundTag immune = new CompoundTag();
        resistance.forEach((disease, seconds) -> immune.putInt(disease.id(), seconds));
        tag.put("resistance", immune);
        tag.putFloat("immunity", immunity);
        tag.putFloat("chill", chill);
        tag.putFloat("frost", frost);
        tag.putFloat("heat", heat);
        tag.putFloat("wetness", wetness);
        tag.putInt("protection", protection);
        tag.putInt("rested", rested);
        return tag;
    }

    public void load(CompoundTag tag) {
        cases.clear();
        medicine.clear();
        resistance.clear();
        CompoundTag diseases = tag.getCompound("diseases");
        CompoundTag remedies = tag.getCompound("medicine");
        CompoundTag immune = tag.getCompound("resistance");
        for (Disease disease : Disease.values()) {
            if (diseases.contains(disease.id())) {
                CompoundTag entry = diseases.getCompound(disease.id());
                setSeverity(disease, entry.getFloat("severity"));
                setTrend(disease, entry.getFloat("trend"));
            }
            setResistance(disease, immune.getInt(disease.id()));
        }
        for (Medicine remedy : Medicine.values()) {
            setMedicine(remedy, remedies.getInt(remedy.id()));
        }
        setImmunity(tag.contains("immunity") ? tag.getFloat("immunity") : DEFAULT_IMMUNITY);
        setChill(tag.getFloat("chill"));
        setFrost(tag.getFloat("frost"));
        setHeat(tag.getFloat("heat"));
        setWetness(tag.getFloat("wetness"));
        setProtection(tag.getInt("protection"));
        setRested(tag.getInt("rested"));
    }
}
