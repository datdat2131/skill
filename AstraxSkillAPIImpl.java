package com.astrax.skillweapon.api;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.data.PlayerProfile;
import com.astrax.skillweapon.skill.Skill;
import com.astrax.skillweapon.skill.SkillDefinition;
import com.astrax.skillweapon.skill.TriggerType;
import com.astrax.skillweapon.weapon.SkillBinding;
import com.astrax.skillweapon.weapon.WeaponService;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/** Cai dat API, dang ky qua ServicesManager. */
public final class AstraxSkillAPIImpl implements AstraxSkillAPI {

    private final AstraxSkillWeapon plugin;

    public AstraxSkillAPIImpl(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean registerSkill(Skill skill, ConfigurationSection config) {
        if (skill == null || config == null || skill.id() == null || skill.id().isBlank()) {
            return false;
        }
        plugin.registry().registerExternal(skill, config);
        return true;
    }

    @Override
    public boolean unregisterSkill(String skillId) {
        return plugin.registry().unregister(skillId);
    }

    @Override
    public Collection<String> getSkillIds() {
        return plugin.registry().ids();
    }

    @Override
    public SkillDefinition getSkill(String skillId) {
        return plugin.registry().definition(skillId);
    }

    @Override
    public boolean isWeapon(ItemStack item) {
        return plugin.weapons().isWeapon(item);
    }

    @Override
    public List<SkillBinding> getSkills(ItemStack item) {
        return plugin.weapons().read(item);
    }

    @Override
    public boolean hasSkill(ItemStack item, String skillId) {
        return plugin.weapons().find(item, skillId) != null;
    }

    @Override
    public int getLevel(ItemStack item, String skillId) {
        SkillBinding b = plugin.weapons().find(item, skillId);
        return b == null ? 0 : b.level();
    }

    @Override
    public ItemStack imbue(ItemStack item, String skillId, int level) {
        SkillDefinition def = plugin.registry().definition(skillId);
        if (item == null || def == null) {
            return null;
        }
        ItemStack copy = item.clone();
        return plugin.weapons().imbue(copy, def, level).ok() ? copy : null;
    }

    @Override
    public ItemStack removeSkill(ItemStack item, String skillId) {
        if (item == null) {
            return null;
        }
        ItemStack copy = item.clone();
        return plugin.weapons().remove(copy, skillId).ok() ? copy : null;
    }

    @Override
    public ItemStack upgrade(ItemStack item, String skillId) {
        SkillDefinition def = plugin.registry().definition(skillId);
        if (item == null || def == null) {
            return null;
        }
        ItemStack copy = item.clone();
        return plugin.weapons().upgrade(copy, def).ok() ? copy : null;
    }

    @Override
    public ItemStack setLevel(ItemStack item, String skillId, int level) {
        SkillDefinition def = plugin.registry().definition(skillId);
        if (item == null || def == null) {
            return null;
        }
        ItemStack copy = item.clone();
        WeaponService ws = plugin.weapons();
        List<SkillBinding> list = ws.read(copy);
        boolean found = false;
        List<SkillBinding> out = new ArrayList<>();
        for (SkillBinding b : list) {
            if (b.skillId().equals(skillId.toLowerCase(Locale.ROOT))) {
                out.add(b.withLevel(Math.max(1, Math.min(level, def.maxLevel()))));
                found = true;
            } else {
                out.add(b);
            }
        }
        if (!found) {
            return null;
        }
        ws.write(copy, out);
        return copy;
    }

    @Override
    public boolean cast(Player player, String skillId, int level, boolean useCooldown) {
        return plugin.skills().cast(player, skillId, level, null, useCooldown);
    }

    @Override
    public boolean trigger(Player player, TriggerType trigger) {
        return plugin.skills().handleTrigger(player, player.getInventory().getItemInMainHand(), trigger);
    }

    @Override
    public long getCooldownMillis(Player player, String skillId) {
        return plugin.profiles().get(player.getUniqueId()).remainingMillis(skillId.toLowerCase(Locale.ROOT));
    }

    @Override
    public void setCooldown(Player player, String skillId, long millis) {
        PlayerProfile p = plugin.profiles().get(player.getUniqueId());
        if (millis <= 0) {
            p.clearCooldown(skillId.toLowerCase(Locale.ROOT));
        } else {
            p.startCooldown(skillId.toLowerCase(Locale.ROOT), millis);
        }
    }

    @Override
    public void resetCooldown(Player player, String skillId) {
        plugin.profiles().get(player.getUniqueId()).clearCooldown(skillId.toLowerCase(Locale.ROOT));
    }

    @Override
    public int getCastCount(Player player, String skillId) {
        return plugin.profiles().get(player.getUniqueId()).casts(skillId.toLowerCase(Locale.ROOT));
    }
}
