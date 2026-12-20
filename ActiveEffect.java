package com.astrax.skillweapon.effect;

import com.astrax.skillweapon.AstraxSkillWeapon;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * Mot hieu ung dang chay. EffectManager goi {@link #tick(int)} theo chu ky chung,
 * nen chi co mot scheduler duy nhat cho toan bo hieu ung.
 */
public abstract class ActiveEffect {

    protected final AstraxSkillWeapon plugin;
    protected final LivingEntity owner;
    protected final UUID ownerId;
    protected final World world;
    /** Tuoi hieu ung (tick). */
    protected int age;
    private final float boost;
    private boolean done;
    private boolean stopped;

    protected ActiveEffect(AstraxSkillWeapon plugin, LivingEntity owner) {
        this.plugin = plugin;
        this.owner = owner;
        this.ownerId = owner.getUniqueId();
        this.world = owner.getWorld();
        this.boost = plugin.effects().currentBoost();
        Model.ctxOwner = owner;
    }

    final float boost() {
        return boost;
    }

    public final UUID ownerId() {
        return ownerId;
    }

    /** Hieu ung trang tri (khong tinh vao gioi han so hieu ung dong thoi cua nguoi choi) tra ve false. */
    public boolean isCounted() {
        return true;
    }

    public final boolean isDone() {
        return done;
    }

    /** Danh dau ket thuc; onStop se duoc goi boi manager. */
    protected final void finish() {
        done = true;
    }

    /** Cap nhat mot nhip. dt la so tick troi qua ke tu lan goi truoc. */
    protected abstract void tick(int dt);

    /** Don dep (xoa Display Entity). Tu dong goi dung mot lan. */
    protected abstract void onStop();

    final void runTick(int dt) {
        age += dt;
        tick(dt);
    }

    final void stop() {
        if (!stopped) {
            stopped = true;
            done = true;
            onStop();
        }
    }

    protected final EffectManager fx() {
        return plugin.effects();
    }
}
