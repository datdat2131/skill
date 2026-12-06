package com.astrax.skillweapon.skill;

/**
 * Hop dong cua mot ky nang. Plugin khac co the tu viet ky nang va dang ky qua
 * {@link com.astrax.skillweapon.api.AstraxSkillAPI#registerSkill(Skill, org.bukkit.configuration.ConfigurationSection)}.
 */
public interface Skill {

    /** Id duy nhat, chu thuong, khong dau cach (khop voi khoa trong skills.yml). */
    String id();

    /**
     * Thuc thi ky nang. Tra ve true neu da kich hoat thanh cong (se bat hoi chieu),
     * false neu bi huy (khong tinh hoi chieu).
     */
    boolean cast(CastContext ctx);
}
