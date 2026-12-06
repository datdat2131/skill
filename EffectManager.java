package com.astrax.skillweapon.effect;

import com.astrax.skillweapon.AstraxSkillWeapon;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/** Quan ly toan bo hieu ung: mot task duy nhat, gioi han so Display Entity de bao ve hieu nang. */
public final class EffectManager {

    public static final String TAG = "asw_fx";

    private final AstraxSkillWeapon plugin;
    private final List<ActiveEffect> effects = new ArrayList<>();
    private final List<ActiveEffect> pending = new ArrayList<>();
    private BukkitTask task;
    private int displayCount;
    private int interval = 2;
    private float currentBoost = 1f;

    public EffectManager(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stopTask();
        interval = Math.max(1, Math.min(10, plugin.getConfig().getInt("effects.update-interval-ticks", 2)));
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1L, interval);
    }

    private void stopTask() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    /** He so kich thuoc hinh anh theo cap ky nang cua hieu ung dang chay / dang duoc tao. */
    public float currentBoost() {
        return currentBoost;
    }

    public void setBoost(float boost) {
        this.currentBoost = boost;
    }

    public int interval() {
        return interval;
    }

    public int displayCount() {
        return displayCount;
    }

    public int effectCount() {
        return effects.size();
    }

    // ------------------------------------------------------------------ ngan sach entity

    /** Xin cap n Display Entity; tra ve so luong thuc su duoc cap (co the < n). */
    int reserve(int n) {
        int max = plugin.getConfig().getInt("effects.max-total-displays", 400);
        int granted = Math.max(0, Math.min(n, max - displayCount));
        displayCount += granted;
        return granted;
    }

    void release(int n) {
        displayCount = Math.max(0, displayCount - n);
    }

    public int maxPerEffect() {
        return Math.max(1, plugin.getConfig().getInt("effects.max-displays-per-effect", 40));
    }

    public int activeFor(UUID owner) {
        int c = 0;
        for (ActiveEffect e : effects) {
            if (!e.isDone() && e.isCounted() && e.ownerId().equals(owner)) {
                c++;
            }
        }
        for (ActiveEffect e : pending) {
            if (!e.isDone() && e.isCounted() && e.ownerId().equals(owner)) {
                c++;
            }
        }
        return c;
    }

    public boolean canStart(UUID owner) {
        int max = plugin.getConfig().getInt("effects.max-active-effects-per-player", 3);
        return activeFor(owner) < max;
    }

    public boolean serverBusy() {
        int max = plugin.getConfig().getInt("effects.max-total-displays", 400);
        return displayCount >= max;
    }

    // ------------------------------------------------------------------ vong doi hieu ung

    /** Dang ky hieu ung; duoc nhap vao danh sach chay o nhip ke tiep (an toan khi goi trong luc dang tick). */
    public void run(ActiveEffect effect) {
        pending.add(effect);
    }

    private void tick() {
        if (!pending.isEmpty()) {
            effects.addAll(pending);
            pending.clear();
        }
        if (effects.isEmpty()) {
            return;
        }
        Iterator<ActiveEffect> it = effects.iterator();
        while (it.hasNext()) {
            ActiveEffect e = it.next();
            try {
                if (!e.isDone()) {
                    currentBoost = e.boost();
                    e.runTick(interval);
                }
            } catch (Throwable t) {
                plugin.getLogger().warning("Hieu ung " + e.getClass().getSimpleName() + " gap loi va bi huy: " + t);
                e.finish();
            } finally {
                currentBoost = 1f;
            }
            if (e.isDone()) {
                try {
                    e.stop();
                } catch (Throwable t) {
                    plugin.getLogger().warning("Loi don dep hieu ung: " + t);
                }
                it.remove();
            }
        }
    }

    public void stopOwner(UUID owner) {
        effects.addAll(pending);
        pending.clear();
        Iterator<ActiveEffect> it = effects.iterator();
        while (it.hasNext()) {
            ActiveEffect e = it.next();
            if (e.ownerId().equals(owner)) {
                e.stop();
                it.remove();
            }
        }
    }

    public void stopAll() {
        stopTask();
        effects.addAll(pending);
        pending.clear();
        for (ActiveEffect e : new ArrayList<>(effects)) {
            try {
                e.stop();
            } catch (Throwable ignored) {
                // dang tat plugin
            }
        }
        effects.clear();
        displayCount = 0;
        sweep();
    }

    /** Xoa moi Display Entity co tag cua plugin (phong khi con sot lai). */
    public int sweep() {
        int removed = 0;
        for (World w : Bukkit.getWorlds()) {
            for (Entity e : w.getEntitiesByClass(Display.class)) {
                if (e.getScoreboardTags().contains(TAG)) {
                    e.remove();
                    removed++;
                }
            }
        }
        return removed;
    }
}
