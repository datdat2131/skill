package com.astrax.skillweapon.data;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Du lieu luu cua mot nguoi choi: hoi chieu con lai va so lan dung ky nang. */
public final class PlayerProfile {

    private final UUID uuid;
    private final Map<String, Long> cooldownEnd = new HashMap<>();
    private final Map<String, Long> cooldownTotal = new HashMap<>();
    private final Map<String, Integer> casts = new HashMap<>();
    private boolean dirty;

    public PlayerProfile(UUID uuid) {
        this.uuid = uuid;
    }

    public UUID uuid() {
        return uuid;
    }

    public boolean dirty() {
        return dirty;
    }

    public void clean() {
        dirty = false;
    }

    public long remainingMillis(String skillId) {
        Long end = cooldownEnd.get(skillId);
        if (end == null) {
            return 0;
        }
        long left = end - System.currentTimeMillis();
        if (left <= 0) {
            cooldownEnd.remove(skillId);
            cooldownTotal.remove(skillId);
            dirty = true;
            return 0;
        }
        return left;
    }

    public long totalMillis(String skillId) {
        return cooldownTotal.getOrDefault(skillId, 0L);
    }

    public void startCooldown(String skillId, long millis) {
        cooldownEnd.put(skillId, System.currentTimeMillis() + millis);
        cooldownTotal.put(skillId, millis);
        dirty = true;
    }

    public void clearCooldown(String skillId) {
        cooldownEnd.remove(skillId);
        cooldownTotal.remove(skillId);
        dirty = true;
    }

    public void clearAllCooldowns() {
        cooldownEnd.clear();
        cooldownTotal.clear();
        dirty = true;
    }

    public int casts(String skillId) {
        return casts.getOrDefault(skillId, 0);
    }

    public void addCast(String skillId) {
        casts.merge(skillId, 1, Integer::sum);
        dirty = true;
    }

    Map<String, Long> cooldownEndMap() {
        return cooldownEnd;
    }

    Map<String, Long> cooldownTotalMap() {
        return cooldownTotal;
    }

    Map<String, Integer> castsMap() {
        return casts;
    }
}
