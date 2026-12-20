package com.astrax.skillweapon.vfx;

import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.Sound;

import java.util.List;

/**
 * Bang mau + mo hinh cua mot nguyen to (hoac cua mot kieu chem co bang mau rieng).
 * blocks: [0] khoi chinh (kinh), [1] loi sang, [2] vien dam, [3] bui / manh vun.
 * motif: hoat anh rieng (EMBER, SHARD, BOLT, STREAK, ROCK, ORBIT, STAR hoac rong).
 * itemModel: khoa item_model cua resource pack (texture tuy chinh); rong = chi dung khoi.
 */
public record VfxElement(String id, String name, Material icon, Color glow, Color accent, List<Material> blocks,
                         String motif, Sound sound, String itemModel) {

    public Material block(int i) {
        return blocks.get(Math.floorMod(i, blocks.size()));
    }
}
