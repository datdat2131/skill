package com.astrax.skillweapon.skill;

import com.astrax.skillweapon.util.Text;

/** Do hiem cua ky nang, doc tu config.yml muc rarities. */
public record Rarity(String id, String displayName, String color, double damageMultiplier,
                     double cooldownMultiplier, double costMultiplier) {

    public String colored() {
        return Text.color(displayName);
    }

    public static Rarity fallback(String id) {
        return new Rarity(id, "&f" + id, "&f", 1.0, 1.0, 1.0);
    }
}
