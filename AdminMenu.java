package com.astrax.skillweapon.gui;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.boss.BossDefinition;
import com.astrax.skillweapon.skill.SkillDefinition;
import com.astrax.skillweapon.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * GUI quan tri: chinh chi so ky nang (sat thuong, hoi chieu, tam, ban kinh...), chinh boss (mau, sat thuong, pha, ky nang tung pha)
 * va them / sua vat pham boss ngay trong game. Moi thay doi luu vao gui-overrides.yml va ap dung ngay.
 */
public final class AdminMenu implements InventoryHolder {

    private enum View { MAIN, SKILLS, SKILL_EDIT, BOSSES, BOSS_EDIT, PHASE, LOOT }

    private record Stat(String key, String label, Material icon, double step, double shift, double min, double max) {
    }

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();
    private static final LegacyComponentSerializer AMP = LegacyComponentSerializer.legacyAmpersand();

    private static final int[] LIST = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43};

    private static final List<Stat> SKILL_STATS = List.of(
            new Stat("cooldown", "Hồi chiêu (giây)", Material.CLOCK, 1, 10, 0.5, 600),
            new Stat("damage", "Sát thương", Material.IRON_SWORD, 5, 50, 0, 100000),
            new Stat("range", "Tầm đánh (block)", Material.ARROW, 1, 10, 1, 120),
            new Stat("radius", "Bán kính (block)", Material.TARGET, 0.5, 5, 0.5, 60),
            new Stat("duration", "Thời lượng (giây)", Material.REPEATER, 0.5, 5, 0.1, 120),
            new Stat("knockback", "Hất lùi", Material.PISTON, 0.1, 1, 0, 20));

    private static final List<Stat> BOSS_STATS = List.of(
            new Stat("health", "Máu", Material.GOLDEN_APPLE, 100, 1000, 1, 1000000),
            new Stat("damage", "Sát thương cận chiến", Material.IRON_SWORD, 1, 10, 0, 10000),
            new Stat("scale", "Kích thước", Material.SLIME_BLOCK, 0.25, 1, 0.5, 8),
            new Stat("speed", "Tốc độ", Material.SUGAR, 0.02, 0.1, 0.05, 1.0),
            new Stat("armor", "Giáp", Material.IRON_CHESTPLATE, 1, 10, 0, 30),
            new Stat("skill-damage-multiplier", "Nhân sát thương skill", Material.BLAZE_POWDER, 0.05, 0.5, 0.05, 20),
            new Stat("skill-size-multiplier", "Nhân cỡ hiệu ứng skill", Material.AMETHYST_SHARD, 0.05, 0.5, 0.5, 5),
            new Stat("cast-range", "Tầm ra chiêu", Material.SPYGLASS, 2, 10, 5, 120),
            new Stat("enrage-seconds", "Thời gian nổi điên (giây, 0 = tắt)", Material.CLOCK, 30, 300, 0, 7200),
            new Stat("respawn-minutes", "Hồi sinh (phút, 0 = tắt)", Material.RESPAWN_ANCHOR, 5, 30, 0, 10080),
            new Stat("spawn-weight", "Tỉ trọng xuất hiện", Material.COMPASS, 1, 5, 1, 1000),
            new Stat("rewards.exp", "Kinh nghiệm thưởng", Material.EXPERIENCE_BOTTLE, 100, 1000, 0, 10000000),
            new Stat("knockback-resistance", "Kháng hất lùi (0-1)", Material.SHIELD, 0.1, 0.5, 0, 1),
            new Stat("follow-range", "Tầm đuổi theo", Material.ENDER_EYE, 4, 16, 8, 128));

    private static final String[] COLORS = {"#5CAEFF", "#FF3D3D", "#FFB300", "#3DFF7A", "#B45CFF", "#FFFFFF", "#2EE6D6", "#FF6BD6", "#FF6A1A", "#9FE8FF"};
    private static final String[][] PALETTES = {
            {"LIGHT_BLUE_STAINED_GLASS", "WHITE_CONCRETE", "DIAMOND_BLOCK", "BLUE_ICE"},
            {"RED_CONCRETE", "ORANGE_STAINED_GLASS", "MAGMA_BLOCK", "YELLOW_CONCRETE"},
            {"LIGHT_BLUE_CONCRETE", "WHITE_CONCRETE", "BLUE_ICE", "PACKED_ICE"},
            {"BLACK_CONCRETE", "PURPLE_STAINED_GLASS", "OBSIDIAN", "MAGENTA_STAINED_GLASS"},
            {"GREEN_CONCRETE", "MOSS_BLOCK", "LIME_STAINED_GLASS", "OAK_LOG"},
            {"GOLD_BLOCK", "WHITE_CONCRETE", "YELLOW_STAINED_GLASS", "QUARTZ_BLOCK"},
            {"PRISMARINE", "DARK_PRISMARINE", "SEA_LANTERN", "LIGHT_BLUE_CONCRETE"},
            {"BONE_BLOCK", "BLACK_CONCRETE", "REDSTONE_BLOCK", "POLISHED_BLACKSTONE"}};

    private final AstraxSkillWeapon plugin;
    private final Player player;
    private Inventory inventory;
    private View view = View.MAIN;
    private int page;
    private String skillId = "";
    private String bossId = "";
    private String phaseKey = "";
    private boolean perLevel;
    private int testLevel = 1;
    private String lootKey = "rewards.items";
    /** Che do chon skill de them vao pha: "" = khong, "skills" = them vao danh sach, "ultimate" = dat tuyet chieu. */
    private String pick = "";

    public AdminMenu(AstraxSkillWeapon plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    // ------------------------------------------------------------------ hien thi

    public void open() {
        String title = switch (view) {
            case MAIN -> "&b&lAstrax &f» &7Quản trị";
            case SKILLS -> pick.isEmpty() ? "&b&lSkill &f» &7Chọn skill để chỉnh" : "&b&lChọn skill để thêm";
            case SKILL_EDIT -> "&b&lSkill &f» &7" + Text.strip(Text.color(skillId));
            case BOSSES -> "&c&lBoss &f» &7Danh sách";
            case BOSS_EDIT -> "&c&lBoss &f» &7" + bossId;
            case PHASE -> "&c&lPha &f» &7" + bossId + " / " + phaseKey;
            case LOOT -> "&6&lĐồ boss &f» &7" + bossId;
        };
        inventory = Bukkit.createInventory(this, view == View.MAIN ? 27 : 54, LEGACY.deserialize(Text.color(title)));
        render();
        player.openInventory(inventory);
    }

    private void go(View v) {
        view = v;
        open();
    }

    private static Component c(String s) {
        return LEGACY.deserialize(Text.color(s)).decoration(TextDecoration.ITALIC, false);
    }

    private static ItemStack item(Material m, String name, String... lore) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(c(name));
        List<Component> l = new ArrayList<>();
        for (String s : lore) {
            l.add(c(s));
        }
        meta.lore(l);
        meta.addItemFlags(ItemFlag.values());
        it.setItemMeta(meta);
        return it;
    }

    private static String fmt(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.ROOT, "%.2f", v);
    }

    private void frame() {
        for (int i = 0; i < inventory.getSize(); i++) {
            if (i < 9 || i >= inventory.getSize() - 9 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, item(i % 2 == 0 ? Material.LIGHT_BLUE_STAINED_GLASS_PANE : Material.WHITE_STAINED_GLASS_PANE, " "));
            }
        }
    }

    private void render() {
        inventory.clear();
        switch (view) {
            case MAIN -> renderMain();
            case SKILLS -> renderSkills();
            case SKILL_EDIT -> renderSkillEdit();
            case BOSSES -> renderBosses();
            case BOSS_EDIT -> renderBossEdit();
            case PHASE -> renderPhase();
            case LOOT -> renderLoot();
        }
    }

    private void renderMain() {
        for (int i = 0; i < 27; i++) {
            inventory.setItem(i, item(i % 2 == 0 ? Material.LIGHT_BLUE_STAINED_GLASS_PANE : Material.WHITE_STAINED_GLASS_PANE, " "));
        }
        inventory.setItem(10, item(Material.ENCHANTED_BOOK, "&b&lChỉnh Skill",
                "&7Sát thương, hồi chiêu, tầm, bán kính,", "&7thời lượng, hất lùi, cấp tối đa, bật/tắt.",
                "", "&7Có &f" + plugin.registry().count() + " &7skill", "&eBấm để mở"));
        inventory.setItem(12, item(Material.WITHER_SKELETON_SKULL, "&c&lChỉnh Boss",
                "&7Máu, sát thương, kích thước, pha đánh,", "&7skill từng pha, tuyệt chiêu.",
                "", "&7Có &f" + plugin.bosses().definitions().size() + " &7boss", "&eBấm để mở"));
        inventory.setItem(14, item(Material.CHEST, "&6&lĐồ Boss nhanh",
                "&7Thêm đồ rơi: cầm đồ trong túi và bấm vào nó.", "&7Chỉnh tỉ lệ rơi, số lượng, xóa, lấy thử.",
                "", "&eBấm để chọn boss"));
        inventory.setItem(20, item(Material.DIAMOND_SWORD, "&d&lHiệu ứng chém (VFX)",
                "&7Đường chém, va chạm, chí mạng, combo,", "&7nguyên tố, chất lượng.", "", "&eBấm để mở menu VFX"));
        inventory.setItem(24, item(Material.WITHER_ROSE, "&4&lHiệu ứng kết liễu",
                "&7Kiểu kết liễu, bật/tắt, thông báo,", "&7kích thước, kiểu nào được random.", "", "&eBấm để mở menu kết liễu"));
        inventory.setItem(16, item(Material.COMMAND_BLOCK, "&a&lNạp lại cấu hình",
                "&7Nạp lại config, skills.yml, bosses.yml", "&7và gui-overrides.yml."));
        inventory.setItem(22, item(Material.BARRIER, "&c&lĐóng"));
        inventory.setItem(26, item(Material.TNT, "&4Xóa mọi boss đang sống", "&7Boss đang sống: &f" + plugin.bosses().aliveCount()));
    }

    // ---- danh sach skill

    private List<SkillDefinition> allSkills() {
        List<SkillDefinition> l = new ArrayList<>(plugin.registry().definitions());
        l.sort((a, b) -> a.id().compareTo(b.id()));
        return l;
    }

    private void renderSkills() {
        frame();
        List<SkillDefinition> all = allSkills();
        int pages = Math.max(1, (all.size() + LIST.length - 1) / LIST.length);
        page = Math.max(0, Math.min(page, pages - 1));
        for (int i = 0; i < LIST.length; i++) {
            int idx = page * LIST.length + i;
            if (idx >= all.size()) {
                break;
            }
            SkillDefinition d = all.get(idx);
            ItemStack it = item(d.icon(), d.displayName(),
                    "&8" + d.id() + (d.bossOnly() ? " &d[Boss]" : "") + (d.secret() ? " &5[Bí mật]" : ""),
                    "&7Độ hiếm: " + d.rarity().color() + d.rarity().id(),
                    "&7Sát thương: &f" + fmt(d.damage(1)) + "  &7Hồi chiêu: &f" + fmt(d.cooldown(1)) + "s",
                    "&7Tầm: &f" + fmt(d.range(1)) + "  &7Bán kính: &f" + fmt(d.radius(1)),
                    pick.isEmpty() ? "&eBấm để chỉnh" : "&eBấm để chọn");
            inventory.setItem(LIST[i], it);
        }
        inventory.setItem(4, item(Material.BOOK, "&b&lSkill &7(trang " + (page + 1) + "/" + pages + ")"));
        if (page > 0) {
            inventory.setItem(45, item(Material.ARROW, "&e« Trang trước"));
        }
        if (page < pages - 1) {
            inventory.setItem(53, item(Material.ARROW, "&eTrang sau »"));
        }
        inventory.setItem(49, item(Material.OAK_DOOR, "&7Quay lại"));
        if (pick.isEmpty()) {
            inventory.setItem(47, item(Material.WRITABLE_BOOK, "&a+ Tạo skill tự làm", "&7Chọn một skill mẫu để nhân bản", "&7rồi chỉnh chỉ số / màu / khối riêng."));
        } else if (pick.equals("clone") || pick.equals("newphase")) {
            inventory.setItem(47, item(Material.WRITABLE_BOOK, "&aChọn skill MẪU để nhân bản", "&7Bấm vào skill muốn dùng làm gốc"));
        }
    }

    // ---- sua mot skill

    private SkillDefinition skill() {
        return plugin.registry().definition(skillId);
    }

    private void renderSkillEdit() {
        frame();
        SkillDefinition d = skill();
        if (d == null) {
            go(View.SKILLS);
            return;
        }
        ConfigurationSection s = d.section();
        boolean custom = plugin.overrides().isCustom(skillId);
        inventory.setItem(4, item(d.icon(), d.displayName(), "&8" + d.id() + (custom ? " &d[Tự làm]" : ""),
                "&7Độ hiếm: " + d.rarity().color() + d.rarity().id()));
        int[] slots = {10, 11, 12, 13, 14, 15};
        for (int i = 0; i < SKILL_STATS.size(); i++) {
            Stat st = SKILL_STATS.get(i);
            double base = s.getDouble(st.key(), 0);
            double per = s.getDouble(st.key() + "-per-level", 0);
            inventory.setItem(slots[i], item(st.icon(), "&b" + st.label(),
                    "&7Gốc (cấp 1): &f" + fmt(base) + (perLevel ? "" : " &a◄ đang chỉnh"),
                    "&7Mỗi cấp thêm: &f" + fmt(per) + (perLevel ? " &a◄ đang chỉnh" : ""),
                    "",
                    "&eChuột trái &7+" + fmt(st.step()) + "   &eChuột phải &7-" + fmt(st.step()),
                    "&eShift+trái &7+" + fmt(st.shift()) + "   &eShift+phải &7-" + fmt(st.shift())));
        }
        inventory.setItem(16, item(Material.EXPERIENCE_BOTTLE, "&bCấp tối đa",
                "&7Hiện tại: &f" + d.maxLevel(), "&eTrái +1   Phải -1"));
        inventory.setItem(19, item(Material.SLIME_BALL, "&bCỡ hiệu ứng", "&7Hiện tại: &f" + fmt(s.getDouble("visual.scale", 1.0)),
                "&eTrái +0.1   Phải -0.1", "&eShift: ±0.5"));
        inventory.setItem(20, item(Material.GLOWSTONE_DUST, "&bMàu phát sáng", "&7Hiện tại: &f" + s.getString("visual.glow-color", "#5CAEFF"),
                "&eTrái: màu kế   Phải: màu trước"));
        inventory.setItem(21, item(Material.WHITE_DYE, "&bMàu phụ", "&7Hiện tại: &f" + s.getString("visual.accent-color", "#FFFFFF"),
                "&eTrái: màu kế   Phải: màu trước"));
        StringBuilder blk = new StringBuilder();
        for (Material m : d.blocks()) {
            blk.append(m.name()).append(' ');
        }
        inventory.setItem(22, item(Material.BRICKS, "&bBộ khối 3D", "&7" + blk.toString().trim(), "&eTrái: bộ kế   Phải: bộ trước"));
        inventory.setItem(23, item(Material.NETHER_STAR, "&bĐộ hiếm", "&7Hiện tại: " + d.rarity().color() + d.rarity().id(),
                "&7Ảnh hưởng hệ số sát thương/hồi chiêu", "&eTrái: kế   Phải: trước"));
        if (s.contains("strikes")) {
            inventory.setItem(24, item(Material.FIRE_CHARGE, "&bSố đòn đánh", "&7Gốc: &f" + fmt(s.getDouble("strikes", 1)),
                    "&7Mỗi cấp: &f" + fmt(s.getDouble("strikes-per-level", 0)), "&eTrái +1   Phải -1"));
        }
        List<String> lines = new ArrayList<>();
        for (int lv = 1; lv <= d.maxLevel(); lv++) {
            lines.add("&7Cấp &f" + lv + "&7: ST &c" + fmt(d.damage(lv)) + " &7HC &e" + fmt(d.cooldown(lv)) + "s &7Tầm &f" + fmt(d.range(lv))
                    + " &7BK &f" + fmt(d.radius(lv)));
        }
        inventory.setItem(25, item(Material.MAP, "&bBảng chỉ số theo cấp", lines.toArray(new String[0])));
        inventory.setItem(28, item(d.enabled() ? Material.LIME_DYE : Material.GRAY_DYE,
                d.enabled() ? "&aĐang bật" : "&cĐang tắt", "&eBấm để " + (d.enabled() ? "tắt" : "bật")));
        inventory.setItem(29, item(d.bossOnly() ? Material.WITHER_SKELETON_SKULL : Material.IRON_SWORD,
                d.bossOnly() ? "&cChỉ dành cho Boss" : "&aNgười chơi dùng được", "&7Skill boss-only không ép được vào vũ khí.", "&eBấm để đổi"));
        inventory.setItem(30, item(perLevel ? Material.EXPERIENCE_BOTTLE : Material.PAPER,
                perLevel ? "&dChế độ: &fMỗi cấp thêm" : "&dChế độ: &fGiá trị gốc",
                "&7Đổi giữa chỉnh giá trị gốc (cấp 1)", "&7và mức tăng thêm cho mỗi cấp.", "&eBấm để đổi"));
        inventory.setItem(31, item(Material.NAME_TAG, "&bĐổi tên hiển thị", "&7Gõ tên mới vào chat (hỗ trợ &&mã màu)", "&eBấm để đổi"));
        inventory.setItem(32, item(Material.BLAZE_ROD, "&6Thử skill &7(cấp " + testLevel + ")",
                "&eTrái: ra chiêu ngay tại chỗ bạn", "&ePhải: đổi cấp thử"));
        inventory.setItem(33, item(Material.WRITABLE_BOOK, "&aNhân bản thành skill tự làm",
                "&7Tạo bản sao riêng để chỉnh thoải mái,", "&7rồi gán cho boss hoặc vũ khí.", "&eBấm để nhân bản"));
        if (custom) {
            inventory.setItem(34, item(Material.TNT, "&4Xóa skill tự làm", "&7Xóa hẳn skill này", "&eShift+bấm để xác nhận"));
        } else {
            inventory.setItem(34, item(Material.TNT, "&cKhôi phục mặc định",
                    "&7Xóa mọi chỉnh sửa GUI của skill này", plugin.overrides().has("skills", skillId) ? "&aCó chỉnh sửa" : "&8Chưa chỉnh gì"));
        }
        inventory.setItem(49, item(Material.OAK_DOOR, "&7Quay lại"));
    }

    // ---- danh sach boss

    private List<BossDefinition> bossList() {
        return new ArrayList<>(plugin.bosses().definitions().values());
    }

    private void renderBosses() {
        frame();
        List<BossDefinition> all = bossList();
        int pages = Math.max(1, (all.size() + LIST.length - 1) / LIST.length);
        page = Math.max(0, Math.min(page, pages - 1));
        for (int i = 0; i < LIST.length; i++) {
            int idx = page * LIST.length + i;
            if (idx >= all.size()) {
                break;
            }
            BossDefinition d = all.get(idx);
            inventory.setItem(LIST[i], item(d.summonItem(), d.displayName(),
                    "&8" + d.id() + " &7| " + d.tier(),
                    "&7Máu: &f" + (int) d.health() + "  &7Sát thương: &f" + fmt(d.damage()),
                    "&7Đồ rơi: &f" + d.itemDrops().size() + " &7món",
                    "",
                    "&eTrái: chỉnh boss   &ePhải: đồ rơi",
                    "&eShift+trái: lấy vật phẩm triệu hồi",
                    "&eShift+phải: triệu hồi tại chỗ bạn"));
        }
        inventory.setItem(4, item(Material.WITHER_SKELETON_SKULL, "&c&lBoss &7(trang " + (page + 1) + "/" + pages + ")"));
        if (page > 0) {
            inventory.setItem(45, item(Material.ARROW, "&e« Trang trước"));
        }
        if (page < pages - 1) {
            inventory.setItem(53, item(Material.ARROW, "&eTrang sau »"));
        }
        inventory.setItem(49, item(Material.OAK_DOOR, "&7Quay lại"));
    }

    // ---- sua mot boss

    private BossDefinition boss() {
        return plugin.bosses().definition(bossId);
    }

    private List<String> phaseKeys() {
        ConfigurationSection s = plugin.bosses().section(bossId);
        ConfigurationSection ph = s == null ? null : s.getConfigurationSection("phases");
        return ph == null ? new ArrayList<>() : new ArrayList<>(ph.getKeys(false));
    }

    private void renderBossEdit() {
        frame();
        BossDefinition d = boss();
        ConfigurationSection s = plugin.bosses().section(bossId);
        if (d == null || s == null) {
            go(View.BOSSES);
            return;
        }
        inventory.setItem(4, item(d.summonItem(), d.displayName(), "&8" + d.id() + " &7| " + d.tier()));
        int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25};
        for (int i = 0; i < BOSS_STATS.size(); i++) {
            Stat st = BOSS_STATS.get(i);
            inventory.setItem(slots[i], item(st.icon(), "&b" + st.label(), "&7Hiện tại: &f" + fmt(s.getDouble(st.key(), 0)), "",
                    "&eTrái +" + fmt(st.step()) + "   Phải -" + fmt(st.step()),
                    "&eShift: ±" + fmt(st.shift())));
        }
        List<String> keys = phaseKeys();
        inventory.setItem(27, item(Material.PAPER, "&dPha đánh", "&7Hàng trên: chỉnh nhịp ra chiêu của pha.",
                "&7Hàng dưới: sửa danh sách skill của pha."));
        for (int i = 0; i < Math.min(7, keys.size()); i++) {
            String k = keys.get(i);
            String base = "phases." + k + ".";
            List<String> sk = s.getStringList(base + "skills");
            inventory.setItem(28 + i, item(Material.CLOCK, "&dPha &f" + k + " &7(≤ " + fmt(s.getDouble(base + "hp", 100)) + "% máu)",
                    "&7Nhịp ra chiêu: &f" + s.getInt(base + "interval", 100) + " tick &8(thấp = nhanh)",
                    "&7Ra chiêu nối: &f" + fmt(s.getDouble(base + "combo-chance", 0) * 100) + "%",
                    "&7Cộng cấp skill: &f+" + s.getInt(base + "level-bonus", 0),
                    "&7Tuyệt chiêu: &f" + s.getString(base + "ultimate", "không") + " &7mỗi &f" + s.getInt(base + "ultimate-interval", 0) + "s",
                    "&7Số skill: &f" + sk.size(),
                    "",
                    "&eTrái +5   Phải -5   &7(Shift: ±20) tick",
                    "&eChuột giữa: &7đổi tỉ lệ nối chiêu (+5%)",
                    "&eQ (thả): &7đổi cộng cấp 0→3"));
            inventory.setItem(37 + i, item(Material.ENCHANTED_BOOK, "&bSkill pha &f" + k, "&7" + sk.size() + " skill", "&eBấm để sửa danh sách"));
        }
        inventory.setItem(45, item(Material.OAK_DOOR, "&7Quay lại"));
        inventory.setItem(47, item(Material.NETHER_STAR, "&bTriệu hồi tại chỗ bạn"));
        inventory.setItem(48, item(d.summonItem(), "&bLấy vật phẩm triệu hồi"));
        inventory.setItem(49, item(Material.CHEST, "&6Đồ rơi của boss", "&7Thêm / sửa / xóa đồ rơi", "&eBấm để mở"));
        inventory.setItem(46, item(s.getBoolean("auto-spawn", true) ? Material.LIME_DYE : Material.GRAY_DYE,
                s.getBoolean("auto-spawn", true) ? "&aTự xuất hiện: bật" : "&cTự xuất hiện: tắt", "&eBấm để đổi"));
        inventory.setItem(50, item(Material.DRAGON_BREATH, "&dMàu thanh máu", "&7Hiện tại: &f" + s.getString("bossbar.color", "BLUE"), "&eTrái: màu kế   Phải: màu trước"));
        inventory.setItem(51, item(Material.TNT, "&cKhôi phục mặc định", "&7Xóa mọi chỉnh sửa GUI của boss này",
                plugin.overrides().has("bosses", bossId) ? "&aCó chỉnh sửa" : "&8Chưa chỉnh gì"));
    }

    // ---- skill cua mot pha

    private List<String> phaseSkills() {
        ConfigurationSection s = plugin.bosses().section(bossId);
        return s == null ? new ArrayList<>() : new ArrayList<>(s.getStringList("phases." + phaseKey + ".skills"));
    }

    private void renderPhase() {
        frame();
        ConfigurationSection s = plugin.bosses().section(bossId);
        if (s == null) {
            go(View.BOSSES);
            return;
        }
        List<String> list = phaseSkills();
        for (int i = 0; i < Math.min(LIST.length, list.size()); i++) {
            String raw = list.get(i);
            String id = raw.split(":")[0].trim().toLowerCase(Locale.ROOT);
            int lv = levelOf(raw);
            SkillDefinition d = plugin.registry().definition(id);
            inventory.setItem(LIST[i], item(d == null ? Material.BARRIER : d.icon(), d == null ? "&c" + id : d.displayName(),
                    "&8" + id, "&7Cấp: &f" + lv, "",
                    "&eTrái +1   Phải -1", "&eShift+phải: xóa"));
        }
        String ult = s.getString("phases." + phaseKey + ".ultimate", "");
        inventory.setItem(4, item(Material.CLOCK, "&dPha &f" + phaseKey, "&7" + list.size() + " skill"));
        inventory.setItem(45, item(Material.OAK_DOOR, "&7Quay lại"));
        inventory.setItem(48, item(Material.DRAGON_HEAD, "&cTuyệt chiêu: &f" + (ult.isEmpty() ? "không" : ult),
                "&eTrái: chọn tuyệt chiêu (cấp 5)", "&ePhải: xóa tuyệt chiêu"));
        inventory.setItem(50, item(Material.EMERALD, "&aThêm skill", "&eBấm để chọn skill (cấp 3)"));
        inventory.setItem(52, item(Material.WRITABLE_BOOK, "&d+ Tạo skill tự làm cho pha", "&7Nhân bản một skill mẫu thành skill riêng", "&7của boss rồi chỉnh chỉ số / màu / khối."));
    }

    private static int levelOf(String raw) {
        String[] p = raw.split(":");
        if (p.length > 1) {
            try {
                return Integer.parseInt(p[1].trim());
            } catch (NumberFormatException ignored) {
                return 1;
            }
        }
        return 1;
    }

    // ---- do roi

    private List<String> loot() {
        ConfigurationSection s = plugin.bosses().section(bossId);
        return s == null ? new ArrayList<>() : new ArrayList<>(s.getStringList(lootKey));
    }

    private void renderLoot() {
        inventory.clear();
        List<String> raw = loot();
        for (int i = 0; i < Math.min(45, raw.size()); i++) {
            List<BossDefinition.ItemDrop> one = new ArrayList<>();
            BossDefinition.parseItems(List.of(raw.get(i)), one);
            if (one.isEmpty()) {
                inventory.setItem(i, item(Material.BARRIER, "&cDòng lỗi", "&8" + raw.get(i), "&eShift+phải: xóa"));
                continue;
            }
            BossDefinition.ItemDrop d = one.get(0);
            ItemStack it = new ItemStack(d.material(), d.amount());
            ItemMeta m = it.getItemMeta();
            m.displayName(c(d.name().isBlank() ? "&f" + d.material().name() : d.name()));
            List<Component> lore = new ArrayList<>();
            for (String l : d.lore()) {
                lore.add(c(l));
            }
            lore.add(c(""));
            lore.add(c("&7Tỉ lệ rơi: &e" + fmt(d.chance()) + "%   &7Số lượng: &f" + d.amount()));
            lore.add(c("&eTrái +5%   Phải -5%   &7(Shift ±1%)"));
            lore.add(c("&eQ: &7số lượng +1   &eChuột giữa: &7lấy thử"));
            lore.add(c("&cShift+phải: xóa"));
            m.lore(lore);
            m.setEnchantmentGlintOverride(d.glow());
            it.setItemMeta(m);
            inventory.setItem(i, it);
        }
        for (int i = 45; i < 54; i++) {
            inventory.setItem(i, item(Material.GRAY_STAINED_GLASS_PANE, " "));
        }
        inventory.setItem(45, item(Material.OAK_DOOR, "&7Quay lại"));
        inventory.setItem(47, item(Material.HOPPER, "&bĐang sửa: &f" + (lootKey.startsWith("rewards") ? "Đồ rơi thường" : "Đồ lần hạ đầu tiên"),
                "&eBấm để đổi danh sách"));
        inventory.setItem(49, item(Material.PAPER, "&aThêm đồ mới",
                "&7Bấm vào &fmón đồ trong túi của bạn &7ở nửa dưới", "&7để thêm (giữ tên, mô tả, hiệu ứng sáng)."));
        inventory.setItem(51, item(Material.CHEST, "&6Thêm món đang cầm", "&7Thêm vật phẩm ở tay chính vào danh sách"));
    }

    // ------------------------------------------------------------------ xu ly bam

    public void click(InventoryClickEvent e) {
        ClickType ct = e.getClick();
        boolean top = e.getClickedInventory() != null && e.getClickedInventory() == e.getView().getTopInventory();
        if (!top) {
            if (view == View.LOOT && e.getCurrentItem() != null && e.getCurrentItem().getType() != Material.AIR) {
                addLoot(e.getCurrentItem());
            }
            return;
        }
        int slot = e.getSlot();
        switch (view) {
            case MAIN -> clickMain(slot);
            case SKILLS -> clickSkills(slot);
            case SKILL_EDIT -> clickSkillEdit(slot, ct);
            case BOSSES -> clickBosses(slot, ct);
            case BOSS_EDIT -> clickBossEdit(slot, ct);
            case PHASE -> clickPhase(slot, ct);
            case LOOT -> clickLoot(slot, ct);
        }
    }

    private int listIndex(int slot) {
        for (int i = 0; i < LIST.length; i++) {
            if (LIST[i] == slot) {
                return i;
            }
        }
        return -1;
    }

    private void clickMain(int slot) {
        switch (slot) {
            case 10 -> {
                pick = "";
                page = 0;
                go(View.SKILLS);
            }
            case 12, 14 -> {
                page = 0;
                go(View.BOSSES);
            }
            case 16 -> {
                plugin.reloadAll();
                player.sendMessage(Text.color("&b[Astrax] &fĐã nạp lại cấu hình."));
                render();
            }
            case 20 -> new VfxMenu(plugin, player).open();
            case 22 -> player.closeInventory();
            case 24 -> new FinisherMenu(plugin, player).openAdmin();
            case 26 -> {
                int n = plugin.bosses().killAll();
                player.sendMessage(Text.color("&b[Astrax] &fĐã xóa &e" + n + " &fboss."));
                render();
            }
            default -> {
            }
        }
    }

    private void clickSkills(int slot) {
        if (slot == 49) {
            if (pick.isEmpty()) {
                go(View.MAIN);
            } else if (pick.equals("clone")) {
                pick = "";
                render();
            } else {
                pick = "";
                go(View.PHASE);
            }
            return;
        }
        if (slot == 45 && page > 0) {
            page--;
            render();
            return;
        }
        if (slot == 53) {
            page++;
            render();
            return;
        }
        if (slot == 47 && pick.isEmpty()) {
            pick = "clone";
            page = 0;
            render();
            return;
        }
        int i = listIndex(slot);
        if (i < 0) {
            return;
        }
        List<SkillDefinition> all = allSkills();
        int idx = page * LIST.length + i;
        if (idx >= all.size()) {
            return;
        }
        SkillDefinition d = all.get(idx);
        if (pick.equals("clone")) {
            pick = "";
            skillId = cloneSkill(d, false);
            perLevel = false;
            testLevel = 1;
            player.sendMessage(Text.color("&b[Astrax] &fĐã tạo skill tự làm: &e" + skillId));
            go(View.SKILL_EDIT);
            return;
        }
        if (pick.equals("newphase")) {
            String newId = cloneSkill(d, true);
            List<String> list = phaseSkills();
            list.add(newId + ":3");
            plugin.overrides().set("bosses", bossId, "phases." + phaseKey + ".skills", list);
            plugin.bosses().reloadDefinitions();
            pick = "";
            skillId = newId;
            perLevel = false;
            testLevel = 1;
            player.sendMessage(Text.color("&b[Astrax] &fĐã tạo skill tự làm &e" + newId + " &fvà thêm vào pha. Chỉnh chỉ số ở màn hình này."));
            go(View.SKILL_EDIT);
            return;
        }
        if (pick.isEmpty()) {
            skillId = d.id();
            perLevel = false;
            testLevel = 1;
            go(View.SKILL_EDIT);
            return;
        }
        String base = "phases." + phaseKey + ".";
        if (pick.equals("skills")) {
            List<String> list = phaseSkills();
            list.add(d.id() + ":3");
            plugin.overrides().set("bosses", bossId, base + "skills", list);
        } else {
            plugin.overrides().set("bosses", bossId, base + "ultimate", d.id() + ":5");
            if (plugin.bosses().section(bossId).getInt(base + "ultimate-interval", 0) <= 0) {
                plugin.overrides().set("bosses", bossId, base + "ultimate-interval", 40);
            }
        }
        plugin.bosses().reloadDefinitions();
        pick = "";
        go(View.PHASE);
    }

    private void setSkill(String path, Object value) {
        plugin.overrides().set("skills", skillId, path, value);
        plugin.registry().reload();
        render();
    }

    private static int cycleIndex(int cur, int size, boolean back) {
        return Math.floorMod(cur + (back ? -1 : 1), size);
    }

    /** Nhan ban mot skill thanh skill tu lam moi; tra ve id moi. */
    private String cloneSkill(SkillDefinition src, boolean bossOnly) {
        ConfigurationSection ss = src.section();
        String real = ss.getString("based-on", src.id());
        String id;
        int n = 1;
        do {
            id = real + "_" + n++;
        } while (plugin.registry().skill(id) != null || plugin.overrides().isCustom(id));
        java.util.Map<String, Object> vals = new java.util.LinkedHashMap<>();
        for (String key : ss.getKeys(true)) {
            if (!ss.isConfigurationSection(key)) {
                vals.put(key, ss.get(key));
            }
        }
        vals.put("based-on", real);
        vals.put("boss-only", bossOnly);
        vals.put("secret", false);
        vals.put("display-name", ss.getString("display-name", src.id()) + " &d(tự làm)");
        plugin.overrides().createCustom(id, vals);
        plugin.registry().reload();
        return id;
    }

    private void clickSkillEdit(int slot, ClickType ct) {
        SkillDefinition d = skill();
        if (d == null) {
            return;
        }
        if (slot == 49) {
            go(View.SKILLS);
            return;
        }
        int[] slots = {10, 11, 12, 13, 14, 15};
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == slot) {
                Stat st = SKILL_STATS.get(i);
                double delta = delta(st, ct);
                if (delta == 0) {
                    return;
                }
                String key = perLevel ? st.key() + "-per-level" : st.key();
                double cur = d.section().getDouble(key, 0);
                double nv = Math.round((cur + delta) * 100.0) / 100.0;
                if (!perLevel) {
                    nv = Math.max(st.min(), Math.min(st.max(), nv));
                }
                setSkill(key, nv);
                return;
            }
        }
        ConfigurationSection sec = d.section();
        boolean back = ct.isRightClick();
        switch (slot) {
            case 16 -> {
                int cap = plugin.getConfig().getInt("weapons.max-level-cap", 10);
                setSkill("max-level", Math.max(1, Math.min(cap, sec.getInt("max-level", 5) + (back ? -1 : 1))));
            }
            case 19 -> {
                double amount = ct.isShiftClick() ? 0.5 : 0.1;
                double nv = Math.round((sec.getDouble("visual.scale", 1.0) + (back ? -amount : amount)) * 100.0) / 100.0;
                setSkill("visual.scale", Math.max(0.1, Math.min(6.0, nv)));
            }
            case 20, 21 -> {
                String key = slot == 20 ? "visual.glow-color" : "visual.accent-color";
                String cur = sec.getString(key, "#FFFFFF");
                int idx = -1;
                for (int i = 0; i < COLORS.length; i++) {
                    if (COLORS[i].equalsIgnoreCase(cur)) {
                        idx = i;
                    }
                }
                setSkill(key, COLORS[cycleIndex(idx, COLORS.length, back)]);
            }
            case 22 -> {
                int idx = -1;
                String first = d.blocks().get(0).name();
                for (int i = 0; i < PALETTES.length; i++) {
                    if (PALETTES[i][0].equals(first)) {
                        idx = i;
                    }
                }
                setSkill("visual.blocks", new ArrayList<>(List.of(PALETTES[cycleIndex(idx, PALETTES.length, back)])));
            }
            case 23 -> {
                ConfigurationSection rs = plugin.getConfig().getConfigurationSection("rarities");
                if (rs == null) {
                    return;
                }
                List<String> keys = new ArrayList<>(rs.getKeys(false));
                int idx = -1;
                for (int i = 0; i < keys.size(); i++) {
                    if (keys.get(i).equalsIgnoreCase(d.rarity().id())) {
                        idx = i;
                    }
                }
                setSkill("rarity", keys.get(cycleIndex(idx, keys.size(), back)));
            }
            case 24 -> {
                if (!sec.contains("strikes")) {
                    return;
                }
                String key = perLevel ? "strikes-per-level" : "strikes";
                double nv = sec.getDouble(key, 0) + (back ? -1 : 1);
                setSkill(key, perLevel ? nv : Math.max(1, nv));
            }
            case 28 -> setSkill("enabled", !d.enabled());
            case 29 -> setSkill("boss-only", !d.bossOnly());
            case 30 -> {
                perLevel = !perLevel;
                render();
            }
            case 31 -> {
                player.closeInventory();
                player.sendMessage(Text.color("&b[Astrax] &fGõ tên mới của skill vào chat (hỗ trợ &&-mã màu), hoặc gõ &ehuy &fđể bỏ qua."));
                final String id = skillId;
                ChatPrompt.ask(player, text -> {
                    if (!text.equalsIgnoreCase("huy") && !text.isBlank()) {
                        plugin.overrides().set("skills", id, "display-name", text.trim());
                        plugin.registry().reload();
                        player.sendMessage(Text.color("&b[Astrax] &fĐã đổi tên: " + text.trim()));
                    }
                    new AdminMenu(plugin, player).openSkillEdit(id);
                });
            }
            case 32 -> {
                if (ct.isRightClick()) {
                    testLevel = testLevel >= d.maxLevel() ? 1 : testLevel + 1;
                    render();
                } else {
                    final int lv = testLevel;
                    final SkillDefinition def = d;
                    player.closeInventory();
                    Bukkit.getScheduler().runTaskLater(plugin, () -> plugin.skills().castMob(player, def, lv, 1.0, 1.0), 2L);
                }
            }
            case 33 -> {
                skillId = cloneSkill(d, false);
                player.sendMessage(Text.color("&b[Astrax] &fĐã tạo skill tự làm: &e" + skillId));
                go(View.SKILL_EDIT);
            }
            case 34 -> {
                if (plugin.overrides().isCustom(skillId)) {
                    if (!ct.isShiftClick()) {
                        return;
                    }
                    plugin.overrides().deleteCustom(skillId);
                    plugin.registry().reload();
                    go(View.SKILLS);
                } else {
                    plugin.overrides().clear("skills", skillId);
                    plugin.registry().reload();
                    render();
                }
            }
            default -> {
            }
        }
    }

    /** Mo thang man hinh sua mot skill (dung sau khi nhap chat). */
    public void openSkillEdit(String id) {
        skillId = id;
        view = View.SKILL_EDIT;
        open();
    }

    private static double delta(Stat st, ClickType ct) {
        double amount = ct.isShiftClick() ? st.shift() : st.step();
        if (ct.isLeftClick()) {
            return amount;
        }
        if (ct.isRightClick()) {
            return -amount;
        }
        return 0;
    }

    private void clickBosses(int slot, ClickType ct) {
        if (slot == 49) {
            go(View.MAIN);
            return;
        }
        if (slot == 45 && page > 0) {
            page--;
            render();
            return;
        }
        if (slot == 53) {
            page++;
            render();
            return;
        }
        int i = listIndex(slot);
        List<BossDefinition> all = bossList();
        int idx = page * LIST.length + i;
        if (i < 0 || idx >= all.size()) {
            return;
        }
        BossDefinition d = all.get(idx);
        bossId = d.id();
        if (ct == ClickType.SHIFT_LEFT) {
            giveSummon(d);
        } else if (ct == ClickType.SHIFT_RIGHT) {
            plugin.bosses().spawn(player.getLocation(), d);
            player.sendMessage(Text.color("&b[Astrax] &fĐã triệu hồi " + d.displayName()));
        } else if (ct.isRightClick()) {
            lootKey = "rewards.items";
            go(View.LOOT);
        } else {
            go(View.BOSS_EDIT);
        }
    }

    private void giveSummon(BossDefinition d) {
        for (ItemStack left : player.getInventory().addItem(plugin.bosses().createSummonItem(d, 1)).values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), left);
        }
        player.sendMessage(Text.color("&b[Astrax] &fĐã nhận vật phẩm triệu hồi " + d.displayName()));
    }

    private void clickBossEdit(int slot, ClickType ct) {
        BossDefinition d = boss();
        ConfigurationSection s = plugin.bosses().section(bossId);
        if (d == null || s == null) {
            return;
        }
        int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25};
        for (int i = 0; i < BOSS_STATS.size(); i++) {
            if (slots[i] == slot) {
                Stat st = BOSS_STATS.get(i);
                double delta = delta(st, ct);
                if (delta == 0) {
                    return;
                }
                double nv = Math.round((s.getDouble(st.key(), 0) + delta) * 100.0) / 100.0;
                nv = Math.max(st.min(), Math.min(st.max(), nv));
                boolean whole = st.step() >= 1 && st.shift() >= 1 && st.step() == Math.rint(st.step());
                plugin.overrides().set("bosses", bossId, st.key(), whole ? (Object) (int) nv : (Object) nv);
                plugin.bosses().reloadDefinitions();
                render();
                return;
            }
        }
        List<String> keys = phaseKeys();
        if (slot >= 28 && slot <= 34 && slot - 28 < keys.size()) {
            String base = "phases." + keys.get(slot - 28) + ".";
            if (ct.isLeftClick() || ct.isRightClick()) {
                int step = ct.isShiftClick() ? 20 : 5;
                int nv = Math.max(10, s.getInt(base + "interval", 100) + (ct.isRightClick() ? -step : step));
                plugin.overrides().set("bosses", bossId, base + "interval", nv);
            } else if (ct == ClickType.MIDDLE) {
                double cur = s.getDouble(base + "combo-chance", 0);
                double nv = cur >= 0.99 ? 0 : Math.round((cur + 0.05) * 100.0) / 100.0;
                plugin.overrides().set("bosses", bossId, base + "combo-chance", nv);
            } else if (ct == ClickType.DROP || ct == ClickType.CONTROL_DROP) {
                int cur = s.getInt(base + "level-bonus", 0);
                plugin.overrides().set("bosses", bossId, base + "level-bonus", cur >= 3 ? 0 : cur + 1);
            } else {
                return;
            }
            plugin.bosses().reloadDefinitions();
            render();
            return;
        }
        if (slot >= 37 && slot <= 43 && slot - 37 < keys.size()) {
            phaseKey = keys.get(slot - 37);
            go(View.PHASE);
            return;
        }
        switch (slot) {
            case 45 -> go(View.BOSSES);
            case 46 -> {
                plugin.overrides().set("bosses", bossId, "auto-spawn", !s.getBoolean("auto-spawn", true));
                plugin.bosses().reloadDefinitions();
                render();
            }
            case 50 -> {
                org.bukkit.boss.BarColor[] cols = org.bukkit.boss.BarColor.values();
                int idx = 0;
                for (int i = 0; i < cols.length; i++) {
                    if (cols[i].name().equalsIgnoreCase(s.getString("bossbar.color", "BLUE"))) {
                        idx = i;
                    }
                }
                plugin.overrides().set("bosses", bossId, "bossbar.color", cols[cycleIndex(idx, cols.length, ct.isRightClick())].name());
                plugin.bosses().reloadDefinitions();
                render();
            }
            case 47 -> {
                plugin.bosses().spawn(player.getLocation(), d);
                player.sendMessage(Text.color("&b[Astrax] &fĐã triệu hồi " + d.displayName()));
            }
            case 48 -> giveSummon(d);
            case 49 -> {
                lootKey = "rewards.items";
                go(View.LOOT);
            }
            case 51 -> {
                plugin.overrides().clear("bosses", bossId);
                plugin.bosses().reloadDefinitions();
                render();
            }
            default -> {
            }
        }
    }

    private void clickPhase(int slot, ClickType ct) {
        String base = "phases." + phaseKey + ".";
        if (slot == 45) {
            go(View.BOSS_EDIT);
            return;
        }
        if (slot == 48) {
            if (ct.isRightClick()) {
                plugin.overrides().set("bosses", bossId, base + "ultimate", "");
                plugin.bosses().reloadDefinitions();
                render();
            } else {
                pick = "ultimate";
                page = 0;
                go(View.SKILLS);
            }
            return;
        }
        if (slot == 52) {
            if (phaseSkills().size() >= LIST.length) {
                return;
            }
            pick = "newphase";
            page = 0;
            go(View.SKILLS);
            return;
        }
        if (slot == 50) {
            if (phaseSkills().size() >= LIST.length) {
                return;
            }
            pick = "skills";
            page = 0;
            go(View.SKILLS);
            return;
        }
        int i = listIndex(slot);
        List<String> list = phaseSkills();
        if (i < 0 || i >= list.size()) {
            return;
        }
        String raw = list.get(i);
        String id = raw.split(":")[0].trim();
        int lv = levelOf(raw);
        if (ct == ClickType.SHIFT_RIGHT) {
            list.remove(i);
        } else if (ct.isRightClick()) {
            list.set(i, id + ":" + Math.max(1, lv - 1));
        } else if (ct.isLeftClick()) {
            list.set(i, id + ":" + Math.min(10, lv + 1));
        } else {
            return;
        }
        plugin.overrides().set("bosses", bossId, base + "skills", list);
        plugin.bosses().reloadDefinitions();
        render();
    }

    private void clickLoot(int slot, ClickType ct) {
        if (slot == 45) {
            go(View.BOSS_EDIT);
            return;
        }
        if (slot == 47) {
            lootKey = lootKey.startsWith("rewards") ? "first-kill.items" : "rewards.items";
            render();
            return;
        }
        if (slot == 51) {
            ItemStack hand = player.getInventory().getItemInMainHand();
            if (hand.getType() != Material.AIR) {
                addLoot(hand);
            }
            return;
        }
        if (slot >= 45) {
            return;
        }
        List<String> raw = loot();
        if (slot >= raw.size()) {
            return;
        }
        String line = raw.get(slot);
        String[] p = line.split("\\|", -1);
        if (ct == ClickType.SHIFT_RIGHT) {
            raw.remove(slot);
        } else if (ct == ClickType.MIDDLE) {
            List<BossDefinition.ItemDrop> one = new ArrayList<>();
            BossDefinition.parseItems(List.of(line), one);
            if (!one.isEmpty() && boss() != null) {
                ItemStack it = inventory.getItem(slot);
                if (it != null) {
                    ItemStack give = it.clone();
                    ItemMeta m = give.getItemMeta();
                    List<Component> lore = m.lore();
                    if (lore != null && lore.size() > 5) {
                        m.lore(new ArrayList<>(lore.subList(0, lore.size() - 5)));
                    }
                    give.setItemMeta(m);
                    for (ItemStack left : player.getInventory().addItem(give).values()) {
                        player.getWorld().dropItemNaturally(player.getLocation(), left);
                    }
                }
            }
            return;
        } else if (ct == ClickType.DROP || ct == ClickType.CONTROL_DROP) {
            if (p.length > 1) {
                try {
                    int a = Integer.parseInt(p[1].trim());
                    p[1] = String.valueOf(a >= 64 ? 1 : a + 1);
                } catch (NumberFormatException ignored) {
                    return;
                }
            }
            raw.set(slot, String.join("|", p));
        } else if (ct.isLeftClick() || ct.isRightClick()) {
            double step = ct.isShiftClick() ? 1 : 5;
            double cur = 100;
            if (p.length > 2) {
                try {
                    cur = Double.parseDouble(p[2].trim());
                } catch (NumberFormatException ignored) {
                    cur = 100;
                }
            }
            double nv = Math.max(0.1, Math.min(100, cur + (ct.isRightClick() ? -step : step)));
            String[] q = p.length > 2 ? p : java.util.Arrays.copyOf(p, 3);
            if (p.length <= 2) {
                q[1] = q[1] == null ? "1" : q[1];
            }
            q[2] = fmt(Math.round(nv * 100.0) / 100.0);
            raw.set(slot, String.join("|", q));
        } else {
            return;
        }
        save(raw);
    }

    private void save(List<String> raw) {
        plugin.overrides().set("bosses", bossId, lootKey, raw);
        plugin.bosses().reloadDefinitions();
        render();
    }

    private static String clean(String s) {
        return s.replace('|', '/').replace(";;", ";");
    }

    /** Them mot vat pham (giu ten, mo ta, hieu ung sang) vao danh sach do roi voi ti le 10%. */
    private void addLoot(ItemStack stack) {
        List<String> raw = loot();
        if (raw.size() >= 45) {
            player.sendMessage(Text.color("&c[Astrax] Danh sách đã đầy (45 món)."));
            return;
        }
        ItemMeta m = stack.getItemMeta();
        String name = "";
        String lore = "";
        boolean glow = false;
        if (m != null) {
            if (m.hasDisplayName() && m.displayName() != null) {
                name = clean(AMP.serialize(m.displayName()));
            }
            List<Component> l = m.lore();
            if (l != null && !l.isEmpty()) {
                List<String> parts = new ArrayList<>();
                for (Component comp : l) {
                    parts.add(clean(AMP.serialize(comp)));
                }
                lore = String.join(";;", parts);
            }
            glow = (m.hasEnchantmentGlintOverride() && Boolean.TRUE.equals(m.getEnchantmentGlintOverride())) || m.hasEnchants();
        }
        raw.add(stack.getType().name() + "|" + Math.max(1, Math.min(64, stack.getAmount())) + "|10|" + name + "|" + lore + "|" + glow);
        player.sendMessage(Text.color("&b[Astrax] &fĐã thêm &e" + stack.getType().name() + " &fvào đồ rơi (tỉ lệ 10%)."));
        save(raw);
    }
}
