package com.astrax.skillweapon.api;

import com.astrax.skillweapon.skill.SkillDefinition;
import com.astrax.skillweapon.skill.TriggerType;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/** Phat ra truoc khi ky nang duoc kich hoat; huy su kien de chan viec dung ky nang (khong tinh hoi chieu). */
public class SkillCastEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final SkillDefinition skill;
    private final int level;
    private final TriggerType trigger;
    private boolean cancelled;

    public SkillCastEvent(Player player, SkillDefinition skill, int level, TriggerType trigger) {
        this.player = player;
        this.skill = skill;
        this.level = level;
        this.trigger = trigger;
    }

    public Player getPlayer() {
        return player;
    }

    public SkillDefinition getSkill() {
        return skill;
    }

    public int getLevel() {
        return level;
    }

    /** Phim kich hoat; co the null neu ky nang duoc goi truc tiep qua API. */
    public TriggerType getTrigger() {
        return trigger;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
