package com.astrax.skillweapon.skill;

import org.bukkit.Material;

import java.util.Locale;

/** Phan loai vu khi dung de gioi han ky nang theo loai. */
public enum WeaponCategory {
    SWORD, AXE, BOW, CROSSBOW, TRIDENT, MACE, OTHER;

    public static WeaponCategory of(Material m) {
        if (m == null) {
            return OTHER;
        }
        String n = m.name();
        if (n.endsWith("_SWORD")) {
            return SWORD;
        }
        if (n.endsWith("_AXE")) {
            return AXE;
        }
        return switch (n) {
            case "BOW" -> BOW;
            case "CROSSBOW" -> CROSSBOW;
            case "TRIDENT" -> TRIDENT;
            case "MACE" -> MACE;
            default -> OTHER;
        };
    }

    public static WeaponCategory parse(String s) {
        try {
            return valueOf(s.trim().toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            return null;
        }
    }
}
