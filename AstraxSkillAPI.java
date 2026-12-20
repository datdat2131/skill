package com.astrax.skillweapon.api;

import com.astrax.skillweapon.skill.Skill;
import com.astrax.skillweapon.skill.SkillDefinition;
import com.astrax.skillweapon.skill.TriggerType;
import com.astrax.skillweapon.weapon.SkillBinding;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.util.Collection;
import java.util.List;

/**
 * API tich hop AstraxSkillWeapon cho plugin vu khi khac.
 *
 * <pre>{@code
 * AstraxSkillAPI api = AstraxSkillAPI.get();
 * if (api != null) {
 *     ItemStack sword = api.imbue(myItem, "sky_slash", 3);
 * }
 * }</pre>
 *
 * Co the lay qua {@link #get()} hoac ServicesManager. Them {@code depend: [AstraxSkillWeapon]} (hoac softdepend)
 * vao plugin.yml cua ban.
 */
public interface AstraxSkillAPI {

    /** Lay API; tra ve null neu AstraxSkillWeapon chua bat. */
    static AstraxSkillAPI get() {
        RegisteredServiceProvider<AstraxSkillAPI> rsp = Bukkit.getServicesManager().getRegistration(AstraxSkillAPI.class);
        return rsp == null ? null : rsp.getProvider();
    }

    // ------------------------------------------------------------ ky nang

    /** Dang ky ky nang tuy chinh. {@code config} dung cung khoa nhu mot muc trong skills.yml. */
    boolean registerSkill(Skill skill, ConfigurationSection config);

    boolean unregisterSkill(String skillId);

    Collection<String> getSkillIds();

    /** Cau hinh cua ky nang, hoac null neu khong ton tai. */
    SkillDefinition getSkill(String skillId);

    // ------------------------------------------------------------ vu khi

    boolean isWeapon(ItemStack item);

    List<SkillBinding> getSkills(ItemStack item);

    boolean hasSkill(ItemStack item, String skillId);

    /** Cap cua ky nang tren vu khi, 0 neu khong co. */
    int getLevel(ItemStack item, String skillId);

    /**
     * Ep ky nang vao ban sao cua vu khi.
     *
     * @return vu khi moi, hoac null neu khong ep duoc (khong phai vu khi, da co, het cho, khong tuong thich...)
     */
    ItemStack imbue(ItemStack item, String skillId, int level);

    /** Thao ky nang khoi ban sao cua vu khi; tra ve null neu vu khi khong co ky nang do. */
    ItemStack removeSkill(ItemStack item, String skillId);

    /** Nang cap ky nang len 1 cap tren ban sao cua vu khi; tra ve null neu khong nang cap duoc. */
    ItemStack upgrade(ItemStack item, String skillId);

    /** Dat lai cap do ky nang tren ban sao cua vu khi (trong gioi han cap toi da). */
    ItemStack setLevel(ItemStack item, String skillId, int level);

    // ------------------------------------------------------------ kich hoat va hoi chieu

    /**
     * Kich hoat ky nang truc tiep (khong can vu khi).
     *
     * @param useCooldown true de ap dung hoi chieu
     * @return true neu ky nang da chay
     */
    boolean cast(Player player, String skillId, int level, boolean useCooldown);

    /** Kich hoat ky nang nhu khi nguoi choi bam phim tren vu khi dang cam. */
    boolean trigger(Player player, TriggerType trigger);

    long getCooldownMillis(Player player, String skillId);

    void setCooldown(Player player, String skillId, long millis);

    void resetCooldown(Player player, String skillId);

    /** So lan nguoi choi da dung ky nang. */
    int getCastCount(Player player, String skillId);
}
