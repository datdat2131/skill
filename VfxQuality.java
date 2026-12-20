package com.astrax.skillweapon.vfx;

import java.util.Locale;

/** Cap chat luong hieu ung chem: quyet dinh so khoi hien thi va so chi tiet phu. */
public enum VfxQuality {
    LOW("Thấp", 7, 0, false, 16),
    MEDIUM("Trung bình", 10, 4, true, 28),
    HIGH("Cao", 14, 9, true, 44),
    ULTRA("Cực cao", 20, 16, true, 72);

    private final String label;
    private final int segments;
    private final int extras;
    private final boolean core;
    private final int defaultCap;

    VfxQuality(String label, int segments, int extras, boolean core, int defaultCap) {
        this.label = label;
        this.segments = segments;
        this.extras = extras;
        this.core = core;
        this.defaultCap = defaultCap;
    }

    public String label() {
        return label;
    }

    /** So doan ghep thanh mot duong cong. */
    public int segments() {
        return segments;
    }

    /** So chi tiet phu (sao, bui, tia...). */
    public int extras() {
        return extras;
    }

    /** Co lop loi sang ben trong duong kiem khong. */
    public boolean core() {
        return core;
    }

    public int defaultCap() {
        return defaultCap;
    }

    public VfxQuality lower() {
        return ordinal() == 0 ? this : values()[ordinal() - 1];
    }

    public VfxQuality next() {
        return values()[(ordinal() + 1) % values().length];
    }

    public static VfxQuality parse(String s, VfxQuality def) {
        if (s == null) {
            return def;
        }
        try {
            return valueOf(s.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return def;
        }
    }

    public static VfxQuality min(VfxQuality a, VfxQuality b) {
        return a.ordinal() <= b.ordinal() ? a : b;
    }
}
