package com.astrax.skillweapon.skill;

import java.util.Locale;

/** Cac phim kich hoat ky nang. */
public enum TriggerType {
    RIGHT_CLICK("Chuot phai"),
    SHIFT_RIGHT_CLICK("Shift + Chuot phai"),
    SWAP_HAND("Phim F (doi tay)"),
    DROP_KEY("Phim Q (vut do)"),
    SHIFT_LEFT_CLICK("Shift + Chuot trai");

    private final String display;

    TriggerType(String display) {
        this.display = display;
    }

    public String display() {
        return display;
    }

    public static TriggerType parse(String s) {
        if (s == null) {
            return null;
        }
        try {
            return valueOf(s.trim().toUpperCase(Locale.ROOT).replace(' ', '_').replace('+', '_'));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
