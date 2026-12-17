package com.astrax.skillweapon;

import com.astrax.skillweapon.api.AstraxSkillAPI;
import com.astrax.skillweapon.api.AstraxSkillAPIImpl;
import com.astrax.skillweapon.command.AswCommand;
import com.astrax.skillweapon.data.ProfileStore;
import com.astrax.skillweapon.effect.EffectManager;
import com.astrax.skillweapon.effect.FinisherManager;
import com.astrax.skillweapon.gui.MenuListener;
import com.astrax.skillweapon.listener.SkillListener;
import com.astrax.skillweapon.skill.SkillManager;
import com.astrax.skillweapon.skill.SkillRegistry;
import com.astrax.skillweapon.skill.impl.BladeStormSkill;
import com.astrax.skillweapon.skill.impl.CelestialRainSkill;
import com.astrax.skillweapon.skill.impl.CycloneSkill;
import com.astrax.skillweapon.skill.impl.DragonWrathSkill;
import com.astrax.skillweapon.skill.impl.EarthBreakerSkill;
import com.astrax.skillweapon.skill.impl.FrostPrisonSkill;
import com.astrax.skillweapon.skill.impl.MeteorFallSkill;
import com.astrax.skillweapon.skill.impl.NovaBeamSkill;
import com.astrax.skillweapon.skill.impl.PhoenixDescentSkill;
import com.astrax.skillweapon.skill.impl.SkySlashSkill;
import com.astrax.skillweapon.skill.impl.ThunderJudgmentSkill;
import com.astrax.skillweapon.skill.impl.TitanFistSkill;
import com.astrax.skillweapon.skill.impl.VoidOrbSkill;
import com.astrax.skillweapon.util.Messages;
import com.astrax.skillweapon.weapon.WeaponService;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

/** Diem vao cua plugin AstraxSkillWeapon. */
public final class AstraxSkillWeapon extends JavaPlugin {

    private com.astrax.skillweapon.weapon.EffectBooks effectBooks;

    private static AstraxSkillWeapon instance;

    private Messages messages;
    private SkillRegistry registry;
    private WeaponService weapons;
    private ProfileStore profiles;
    private EffectManager effects;
    private FinisherManager finisher;
    private com.astrax.skillweapon.skill.ComboManager combo;
    private com.astrax.skillweapon.boss.BossManager bosses;
    private SkillManager skills;
    private AstraxSkillAPIImpl api;
    private com.astrax.skillweapon.util.GuiOverrides overrides;
    private com.astrax.skillweapon.vfx.CombatVfx vfx;

    public com.astrax.skillweapon.vfx.CombatVfx vfx() {
        return vfx;
    }

    public com.astrax.skillweapon.util.GuiOverrides overrides() {
        return overrides;
    }

    public static AstraxSkillWeapon get() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        saveIfMissing("skills.yml");
        saveIfMissing("messages.yml");

        overrides = new com.astrax.skillweapon.util.GuiOverrides(this);
        messages = new Messages(this);
        messages.reload();
        registry = new SkillRegistry(this);
        weapons = new WeaponService(this);
        profiles = new ProfileStore(this);
        effects = new EffectManager(this);
        finisher = new FinisherManager(this);
        skills = new SkillManager(this);
        combo = new com.astrax.skillweapon.skill.ComboManager(this);

        registry.register(new SkySlashSkill(this));
        registry.register(new EarthBreakerSkill(this));
        registry.register(new FrostPrisonSkill(this));
        registry.register(new DragonWrathSkill(this));
        registry.register(new MeteorFallSkill(this));
        registry.register(new VoidOrbSkill(this));
        registry.register(new BladeStormSkill(this));
        registry.register(new PhoenixDescentSkill(this));
        registry.register(new CelestialRainSkill(this));
        registry.register(new ThunderJudgmentSkill(this));
        registry.register(new TitanFistSkill(this));
        registry.register(new NovaBeamSkill(this));
        registry.register(new CycloneSkill(this));
        registry.register(new com.astrax.skillweapon.skill.impl.ThunderChainSkill(this));
        registry.register(new com.astrax.skillweapon.skill.impl.TidalWaveSkill(this));
        registry.register(new com.astrax.skillweapon.skill.impl.PrismLanceSkill(this));
        registry.register(new com.astrax.skillweapon.skill.impl.PhantomDashSkill(this));
        registry.register(new com.astrax.skillweapon.skill.impl.DiscipleSummonSkill(this));
        registry.register(new com.astrax.skillweapon.skill.impl.HolyAegisSkill(this));
        registry.register(new com.astrax.skillweapon.skill.impl.AbyssMawSkill(this));
        registry.register(new com.astrax.skillweapon.skill.impl.DoomMeteorStormSkill(this));
        registry.register(new com.astrax.skillweapon.skill.impl.DreadRoarSkill(this));
        com.astrax.skillweapon.skill.divine.DivineSkills.registerAll(this);
        com.astrax.skillweapon.skill.divine.BossSkills.registerAll(this);
        registry.reload();

        effects.sweep();
        effects.start();
        skills.startHud();

        api = new AstraxSkillAPIImpl(this);
        getServer().getServicesManager().register(AstraxSkillAPI.class, api, this, ServicePriority.Normal);

        Bukkit.getPluginManager().registerEvents(new SkillListener(this), this);
        vfx = new com.astrax.skillweapon.vfx.CombatVfx(this);
        vfx.reload();
        Bukkit.getPluginManager().registerEvents(vfx, this);
        Bukkit.getScheduler().runTaskTimer(this, () -> vfx.prefs().saveIfDirty(), 6000L, 6000L);
        Bukkit.getPluginManager().registerEvents(new MenuListener(this), this);
        Bukkit.getPluginManager().registerEvents(new com.astrax.skillweapon.gui.ChatPrompt(this), this);
        Bukkit.getPluginManager().registerEvents(new com.astrax.skillweapon.listener.BookListener(this), this);
        effectBooks = new com.astrax.skillweapon.weapon.EffectBooks(this);
        Bukkit.getPluginManager().registerEvents(effectBooks, this);
        Bukkit.getPluginManager().registerEvents(finisher, this);
        bosses = new com.astrax.skillweapon.boss.BossManager(this);
        bosses.reload();
        bosses.start();
        Bukkit.getPluginManager().registerEvents(bosses, this);

        PluginCommand cmd = getCommand("asw");
        if (cmd != null) {
            AswCommand handler = new AswCommand(this);
            cmd.setExecutor(handler);
            cmd.setTabCompleter(handler);
        }

        long saveTicks = Math.max(30, getConfig().getInt("storage.save-interval-seconds", 300)) * 20L;
        Bukkit.getScheduler().runTaskTimer(this, () -> profiles.saveDirty(), saveTicks, saveTicks);

        getLogger().info("AstraxSkillWeapon da bat: " + registry.count() + " ky nang.");
    }

    @Override
    public void onDisable() {
        if (vfx != null) {
            vfx.shutdown();
        }
        if (bosses != null) {
            bosses.shutdown();
        }
        if (effects != null) {
            effects.stopAll();
        }
        if (profiles != null) {
            profiles.saveAll();
        }
        getServer().getServicesManager().unregisterAll(this);
        Bukkit.getScheduler().cancelTasks(this);
        instance = null;
    }

    private void saveIfMissing(String name) {
        if (!new File(getDataFolder(), name).exists()) {
            saveResource(name, false);
        }
    }

    /** Tai lai config.yml, skills.yml, messages.yml. */
    public void reloadAll() {
        reloadConfig();
        overrides.load();
        overrides.apply("config", "finisher", getConfig().getConfigurationSection("finisher"));
        if (vfx != null) {
            vfx.reload();
        }
        messages.reload();
        registry.reload();
        effects.start();
        if (bosses != null) {
            bosses.reload();
        }
    }

    public Messages messages() {
        return messages;
    }

    public SkillRegistry registry() {
        return registry;
    }

    public com.astrax.skillweapon.weapon.EffectBooks effectBooks() {
        return effectBooks;
    }

    public WeaponService weapons() {
        return weapons;
    }

    public ProfileStore profiles() {
        return profiles;
    }

    public EffectManager effects() {
        return effects;
    }

    public com.astrax.skillweapon.boss.BossManager bosses() {
        return bosses;
    }

    public com.astrax.skillweapon.skill.ComboManager combo() {
        return combo;
    }

    public FinisherManager finisher() {
        return finisher;
    }

    public SkillManager skills() {
        return skills;
    }

    public AstraxSkillAPI api() {
        return api;
    }
}
