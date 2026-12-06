package com.astrax.skillweapon.weapon;

import com.astrax.skillweapon.skill.TriggerType;

/** Mot ky nang da ep vao vu khi: id, cap do va phim kich hoat. */
public record SkillBinding(String skillId, int level, TriggerType trigger) {

    public SkillBinding withLevel(int newLevel) {
        return new SkillBinding(skillId, newLevel, trigger);
    }

    public SkillBinding withTrigger(TriggerType newTrigger) {
        return new SkillBinding(skillId, level, newTrigger);
    }
}
