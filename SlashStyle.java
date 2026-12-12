package com.astrax.skillweapon.vfx;

import org.bukkit.Material;

import java.util.Locale;

/** Cac kieu duong chem. 4 kieu cuoi co bang mau rieng (khong phu thuoc nguyen to). */
public enum SlashStyle {
    CRESCENT("Crescent Slash", "Nguyệt Trảm", Material.IRON_SWORD, false),
    CROSS("Cross Slash", "Thập Tự Trảm", Material.NETHERITE_SWORD, false),
    PHANTOM_ARC("Phantom Arc", "Huyễn Ảnh Cung", Material.PHANTOM_MEMBRANE, false),
    DIVINE_IMPACT("Divine Impact", "Thần Phạt Kích", Material.BEACON, false),
    ELEMENTAL("Elemental Slash", "Nguyên Tố Trảm", Material.BLAZE_POWDER, false),
    THIEN_HA_TRAM("Thiên Hà Trảm", "Sao & bụi sáng chạy theo đường chém", Material.AMETHYST_SHARD, true),
    HUYET_NGUYET_TRAM("Huyết Nguyệt Trảm", "Lưỡi liềm đỏ thẫm, bóng trăng máu", Material.REDSTONE, true),
    KHONG_GIAN_LIET_TRAM("Không Gian Liệt Trảm", "Không gian nứt vỡ thành nhiều mảnh", Material.ENDER_EYE, true),
    LONG_HON_KIEM_ANH("Long Hồn Kiếm Ảnh", "Rồng vàng bay dọc đường chém, để lại dư ảnh", Material.DRAGON_HEAD, true),
    THIEN_LOI_PHA_KHONG("Thiên Lôi Phá Không", "Đường kiếm uốn như tia sét, nứt ánh sáng dọc quỹ đạo", Material.LIGHTNING_ROD, true),
    BACH_HO_NGUYET_TRAM("Bạch Hổ Nguyệt Trảm", "Trăng khuyết bạc, bóng hổ trắng lao vụt qua", Material.WHITE_WOOL, true),
    HON_MANG_DIET_TRAM("Hỗn Mang Diệt Trảm", "Không gian xoáy quanh lưỡi kiếm rồi bùng thành vệt chém khổng lồ", Material.CRYING_OBSIDIAN, true);

    private final String title;
    private final String subtitle;
    private final Material icon;
    private final boolean fixedPalette;

    SlashStyle(String title, String subtitle, Material icon, boolean fixedPalette) {
        this.title = title;
        this.subtitle = subtitle;
        this.icon = icon;
        this.fixedPalette = fixedPalette;
    }

    public String title() {
        return title;
    }

    public String subtitle() {
        return subtitle;
    }

    public Material icon() {
        return icon;
    }

    /** Kieu nay dung bang mau rieng trong vfx.yml (styles.*) thay vi mau nguyen to. */
    public boolean fixedPalette() {
        return fixedPalette;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static SlashStyle parse(String s) {
        if (s == null) {
            return null;
        }
        try {
            return valueOf(s.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
