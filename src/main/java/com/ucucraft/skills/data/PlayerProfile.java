package com.ucucraft.skills.data;

import java.util.UUID;

/** Mutable per-player state: which class, level and XP toward the next level. */
public final class PlayerProfile {

    private final UUID uuid;
    private String classId;
    private int level = 1;
    private double xp;
    private boolean guardStance;
    private long nextStanceSwitch;
    private final java.util.Set<String> learned = new java.util.LinkedHashSet<>();
    private long nextTreeReset;

    public PlayerProfile(UUID uuid) {
        this.uuid = uuid;
    }

    public UUID uuid() {
        return uuid;
    }

    public String classId() {
        return classId;
    }

    public void classId(String classId) {
        this.classId = classId;
        setGuardStance(false, 0);
    }

    /** Profiles created before stances default to Assault. */
    public boolean inGuardStance() {
        return guardStance && hasWarriorStances();
    }

    /** Stances come from the Warrior tree's Battle Stance node. */
    public boolean hasWarriorStances() {
        return "warrior".equals(classId) && learned.contains("battle-stance");
    }

    /** Skill tree nodes learned for the current class, root not included. */
    public java.util.Set<String> learned() {
        return learned;
    }

    public long nextTreeReset() {
        return nextTreeReset;
    }

    public void nextTreeReset(long at) {
        nextTreeReset = at;
    }

    public long nextStanceSwitch() {
        return nextStanceSwitch;
    }

    public void setGuardStance(boolean enabled, long nextSwitch) {
        guardStance = enabled;
        nextStanceSwitch = nextSwitch;
    }

    public boolean hasClass() {
        return classId != null && !classId.isBlank();
    }

    public int level() {
        return level;
    }

    public void level(int level) {
        this.level = level;
    }

    public double xp() {
        return xp;
    }

    public void xp(double xp) {
        this.xp = xp;
    }
}
