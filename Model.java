package com.astrax.skillweapon.effect;

import com.astrax.skillweapon.AstraxSkillWeapon;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Mo hinh 3D ghep tu nhieu Display Entity. Chuyen dong, xoay, phong to / thu nho duoc noi suy
 * phia client (interpolation), nen chi can cap nhat vai tick mot lan.
 *
 * Mo hinh co mot goc (root) trong the gioi, mot phep quay va mot ti le chung; moi {@link Part}
 * co toa do cuc bo (tam khoi), phep quay va kich thuoc rieng.
 */
public final class Model {

    /** Khoang cach toi da giua vi tri thuc cua mo hinh va vi tri Entity truoc khi dich lai goc. */
    private static final double REBASE_DISTANCE = 6.0;

    private final AstraxSkillWeapon plugin;
    private final EffectManager fx;
    private final World world;
    private final List<Part> parts = new ArrayList<>();
    private final Vector pos;
    private final Vector base;
    private final Quaternionf rot = new Quaternionf();
    private float scale = 1f;
    boolean dirty = true;
    private boolean positionDirty = true;
    private boolean removed;
    private float boost;
    private int budgetLeft;
    /** Chu so huu hieu ung dang duoc tao (ActiveEffect dat truoc khi tao Model). */
    static org.bukkit.entity.LivingEntity ctxOwner;
    private org.bukkit.entity.LivingEntity lastOwner;
    private final List<org.bukkit.entity.Player> hiders = new ArrayList<>();

    public Model(AstraxSkillWeapon plugin, Location origin) {
        this.plugin = plugin;
        this.fx = plugin.effects();
        this.world = origin.getWorld();
        this.pos = origin.toVector();
        this.base = origin.toVector();
        this.budgetLeft = fx.maxPerEffect();
        this.boost = fx.currentBoost();
        org.bukkit.entity.LivingEntity owner = ctxOwner;
        ctxOwner = null;
        this.lastOwner = owner;
        if (owner != null && plugin.vfx() != null) {
            this.budgetLeft = Math.max(4, (int) Math.round(fx.maxPerEffect() * plugin.vfx().effectFactor(owner)));
            boolean boss = plugin.bosses() != null && plugin.bosses().isBoss(owner);
            for (org.bukkit.entity.Player v : world.getPlayers()) {
                com.astrax.skillweapon.vfx.VfxPrefs.Settings st = plugin.vfx().prefs().get(v.getUniqueId());
                if (boss ? st.hideBossFx : (owner instanceof org.bukkit.entity.Player && !v.equals(owner) && st.hideOthersFx)) {
                    hiders.add(v);
                }
            }
        }
    }

    // ------------------------------------------------------------------ tao khoi

    /** Nang tran so khoi cho mo hinh lon (rong boss); van nhan he so chat luong cua chu so huu. */
    public Model budget(int base) {
        double f = 1.0;
        org.bukkit.entity.LivingEntity o = lastOwner;
        if (o != null && plugin.vfx() != null) {
            f = plugin.vfx().effectFactor(o);
        }
        this.budgetLeft = Math.max(8, (int) Math.round(base * f));
        return this;
    }

    public Part block(Material material) {
        return block(material.createBlockData());
    }

    public Part block(BlockData data) {
        Display d = spawn(BlockDisplay.class, e -> e.setBlock(data));
        Part p = new Part(this, d, true);
        parts.add(p);
        return p;
    }

    public Part item(Material material) {
        return item(new ItemStack(material), ItemDisplay.ItemDisplayTransform.FIXED);
    }

    public Part item(ItemStack stack, ItemDisplay.ItemDisplayTransform mode) {
        Display d = spawn(ItemDisplay.class, e -> {
            e.setItemStack(stack);
            e.setItemDisplayTransform(mode);
        });
        Part p = new Part(this, d, false);
        parts.add(p);
        return p;
    }

    private <T extends Display> T spawn(Class<T> type, java.util.function.Consumer<T> init) {
        if (removed || budgetLeft <= 0 || fx.reserve(1) == 0) {
            return null;
        }
        budgetLeft--;
        int interp = fx.interval();
        float viewRange = (float) plugin.getConfig().getDouble("effects.view-range", 1.5);
        int light = Math.max(0, Math.min(15, plugin.getConfig().getInt("effects.brightness", 15)));
        Location at = new Location(world, base.getX(), base.getY(), base.getZ());
        try {
            T made = world.spawn(at, type, e -> {
                e.setPersistent(false);
                e.addScoreboardTag(EffectManager.TAG);
                e.setViewRange(viewRange);
                e.setBrightness(new Display.Brightness(light, light));
                e.setShadowRadius(0f);
                e.setBillboard(Display.Billboard.FIXED);
                e.setDisplayWidth(16f);
                e.setDisplayHeight(16f);
                e.setInterpolationDelay(0);
                e.setInterpolationDuration(interp);
                e.setTeleportDuration(Math.max(1, Math.min(59, interp)));
                e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0f), new Quaternionf()));
                init.accept(e);
            });
            for (org.bukkit.entity.Player v : hiders) {
                v.hideEntity(plugin, made);
            }
            return made;
        } catch (Throwable t) {
            fx.release(1);
            budgetLeft++;
            return null;
        }
    }

    // ------------------------------------------------------------------ trang thai goc

    public World world() {
        return world;
    }

    public Vector position() {
        return pos.clone();
    }

    public Location location() {
        return new Location(world, pos.getX(), pos.getY(), pos.getZ());
    }

    public Model moveTo(Vector v) {
        pos.copy(v);
        positionDirty = true;
        dirty = true;
        return this;
    }

    public Model moveTo(Location l) {
        return moveTo(l.toVector());
    }

    public Model rotation(Quaternionf q) {
        rot.set(q);
        dirty = true;
        return this;
    }

    public Quaternionf rotation() {
        return rot;
    }

    public Model scale(float s) {
        scale = s;
        dirty = true;
        return this;
    }

    public float scale() {
        return scale;
    }

    public List<Part> parts() {
        return parts;
    }

    public int size() {
        return parts.size();
    }

    public boolean removed() {
        return removed;
    }

    /** Doi tat ca khoi sang vi tri the gioi cua chung (goc = mo hinh, khong quay, ti le 1). */
    public void bake() {
        for (Part p : parts) {
            Vector3f c = new Vector3f(p.center).mul(scale * boost);
            rot.transform(c);
            p.center.set(c);
            p.rot.set(new Quaternionf(rot).mul(p.rot));
            p.size.mul(scale * boost);
        }
        rot.identity();
        scale = 1f;
        boost = 1f;
        dirty = true;
    }

    // ------------------------------------------------------------------ dong bo xuong entity

    /** Gui trang thai moi toi client; client noi suy trong {@code interpTicks} tick. */
    public void flush(int interpTicks) {
        if (removed || !dirty) {
            return;
        }
        dirty = false;
        int interp = Math.max(1, Math.min(59, interpTicks));

        Vector off = pos.clone().subtract(base);
        boolean rebase = positionDirty && off.length() > REBASE_DISTANCE;
        if (rebase) {
            base.copy(pos);
            off = new Vector(0, 0, 0);
        }
        positionDirty = false;

        Vector3f offset = new Vector3f((float) off.getX(), (float) off.getY(), (float) off.getZ());
        Location baseLoc = new Location(world, base.getX(), base.getY(), base.getZ());

        for (Part p : parts) {
            Display d = p.display;
            if (d == null || !d.isValid()) {
                continue;
            }
            if (rebase) {
                d.setTeleportDuration(interp);
                d.teleport(baseLoc);
            }
            Quaternionf left = new Quaternionf(rot).mul(p.rot);
            float s = p.visible ? scale * boost : 0f;
            Vector3f sz = new Vector3f(p.size).mul(s);
            Vector3f center = new Vector3f(p.center).mul(scale * boost);
            rot.transform(center);
            Vector3f t = new Vector3f(offset).add(center);
            if (p.block) {
                Vector3f half = new Vector3f(sz).mul(0.5f);
                left.transform(half);
                t.sub(half);
            }
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(interp);
            d.setTransformation(new Transformation(t, left, sz, new Quaternionf()));
        }
    }

    public void remove() {
        if (removed) {
            return;
        }
        removed = true;
        int n = 0;
        for (Part p : parts) {
            if (p.display != null) {
                n++;
                if (p.display.isValid()) {
                    p.display.remove();
                }
            }
        }
        fx.release(n);
        parts.clear();
    }
}
