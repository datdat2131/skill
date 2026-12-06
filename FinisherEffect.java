package com.astrax.skillweapon.effect;

import com.astrax.skillweapon.AstraxSkillWeapon;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Hieu ung ket lieu: nhung luoi kiem nang luong rot xuong vong quanh vi tri nan nhan, hoi tu vao tam,
 * cot sang bung len, tinh the vo vun va "linh hon" (dau nan nhan) bay len roi tan bien.
 * Chi la hieu ung hinh anh, khong gay them sat thuong.
 */
public final class FinisherEffect extends ActiveEffect {

    private static final int BLADES = 6;
    private static final int DESCEND = 12;
    private static final int CONVERGE = 18;
    private static final int SOUL_LIFE = 32;

    private final Location center;
    private final LivingEntity victim;
    private final List<Material> blocks = new ArrayList<>();
    private final Color glow;
    private final Part[] shell = new Part[BLADES];
    private final Part[] core = new Part[BLADES];

    private Model main;
    private Part beam;
    private Part crystal;
    private Part disc;
    private Model soul;
    private Part soulPart;
    private boolean burst;
    private int burstAt;

    public FinisherEffect(AstraxSkillWeapon plugin, Player killer, LivingEntity victim, Location where) {
        super(plugin, killer);
        this.center = where.clone();
        this.victim = victim;
        blocks.addAll(loadBlocks(plugin));
        this.glow = loadGlow(plugin);
        build();
        Combat.sound(plugin, center, Sound.ITEM_TRIDENT_THUNDER, 1.0f, 1.5f);
    }

    static List<Material> loadBlocks(AstraxSkillWeapon plugin) {
        List<Material> out = new ArrayList<>();
        for (String s : plugin.getConfig().getStringList("finisher.blocks")) {
            Material m = Material.matchMaterial(s);
            if (m != null && m.isBlock()) {
                out.add(m);
            }
        }
        if (out.isEmpty()) {
            out.add(Material.LIGHT_BLUE_STAINED_GLASS);
            out.add(Material.WHITE_CONCRETE);
            out.add(Material.BLUE_CONCRETE);
            out.add(Material.DIAMOND_BLOCK);
        }
        return out;
    }

    static Color loadGlow(AstraxSkillWeapon plugin) {
        try {
            String hex = plugin.getConfig().getString("finisher.glow-color", "#6FB7FF");
            return Color.fromRGB(Integer.parseInt(hex.startsWith("#") ? hex.substring(1) : hex, 16));
        } catch (Exception ex) {
            return Color.fromRGB(0x6FB7FF);
        }
    }

    /** Dau nan nhan (hoac so lau neu la quai vat) dung lam "linh hon" bay len. */
    static ItemStack headOf(LivingEntity victim) {
        if (victim instanceof Player p) {
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            meta.setOwningPlayer(p);
            head.setItemMeta(meta);
            return head;
        }
        return new ItemStack(Material.WITHER_SKELETON_SKULL);
    }

    private Material block(int i) {
        return blocks.get(Math.floorMod(i, blocks.size()));
    }

    private void build() {
        main = new Model(plugin, center);
        for (int i = 0; i < BLADES; i++) {
            shell[i] = main.block(block(0)).size(0.24f, 2.6f, 0.08f).glow(glow);
            core[i] = main.block(block(1)).size(0.1f, 2.5f, 0.05f);
        }
        beam = main.block(block(1)).size(0.01f, 18f, 0.01f).at(0, 9f, 0);
        crystal = main.block(block(3)).size(0.01f).at(0, 1.0f, 0).glow(glow);
        disc = main.block(block(0)).size(0.01f, 0.03f, 0.01f).at(0, 0.04f, 0);
        place();
        main.flush(fx().interval());
    }

    private void place() {
        double t = age;
        double desc = Math.min(1.0, t / DESCEND);
        double conv = Math.max(0.0, Math.min(1.0, (t - DESCEND) / (CONVERGE - DESCEND)));
        double h = 7.0 * (1 - desc * desc) + 1.3 - 0.4 * conv;
        double r = 2.4 * (1 - conv * conv) + 0.15;
        double spin = t * 0.14;
        for (int i = 0; i < BLADES; i++) {
            double a = Math.PI * 2 * i / BLADES + spin;
            float x = (float) (Math.cos(a) * r);
            float z = (float) (Math.sin(a) * r);
            Vector dir = new Vector(-Math.cos(a) * 0.25, -1, -Math.sin(a) * 0.25);
            Quaternionf q = Rot.upTo(dir).rotateY((float) -a);
            shell[i].at(x, (float) h, z).rot(q).show(!burst);
            core[i].at(x, (float) h, z).rot(q).show(!burst);
        }
        float discSize = (float) (4.8 * Math.min(1.0, t / 8.0));
        disc.size(discSize, 0.03f, discSize).rot(new Quaternionf().rotationY((float) (t * 0.08))).show(!burst);
        float cs = (float) (1.1 * conv);
        crystal.size(cs).rot(new Quaternionf().rotationXYZ((float) (t * 0.3), (float) (t * 0.2), 0.785f)).show(!burst);
        float bw = 0f;
        if (!burst && t >= DESCEND + 2) {
            bw = (float) (0.15 + 0.55 * conv);
        }
        beam.size(bw, 18f, bw).show(bw > 0);
    }

    private void burst() {
        burst = true;
        burstAt = age;
        Combat.sound(plugin, center, Sound.BLOCK_BEACON_DEACTIVATE, 1.4f, 1.6f);
        Combat.sound(plugin, center, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 1.5f, 0.8f);
        beam.show(false);
        crystal.show(false);
        disc.show(false);
        for (int i = 0; i < BLADES; i++) {
            shell[i].show(true);
            core[i].show(true);
        }
        main.flush(fx().interval());
        Model m = main;
        main = null;
        fx().run(new ShatterEffect(plugin, owner, m, center.toVector().add(new Vector(0, 0.6, 0)), 0.38, 22));

        soul = new Model(plugin, center.clone().add(0, 1.0, 0));
        ItemStack head = headOf(victim);
        soulPart = soul.item(head, ItemDisplay.ItemDisplayTransform.FIXED).size(0.8f);
        soul.flush(fx().interval());
    }

    @Override
    protected void tick(int dt) {
        if (!burst) {
            place();
            main.flush(dt);
            if (age >= CONVERGE) {
                burst();
            }
            return;
        }
        int s = age - burstAt;
        double p = Math.min(1.0, (double) s / SOUL_LIFE);
        float size = (float) (0.8 * (p < 0.7 ? 1.0 : Math.max(0.01, 1.0 - (p - 0.7) / 0.3)));
        soul.moveTo(center.toVector().add(new Vector(0, 1.0 + s * 0.07, 0)));
        soul.rotation(new Quaternionf().rotationY(s * 0.25f));
        soulPart.size(size);
        soul.flush(dt);
        if (p >= 1.0) {
            soul.remove();
            soul = null;
            finish();
        }
    }

    @Override
    protected void onStop() {
        if (main != null) {
            main.remove();
            main = null;
        }
        if (soul != null) {
            soul.remove();
            soul = null;
        }
    }
}
