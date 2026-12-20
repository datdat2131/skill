package com.astrax.skillweapon.command;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.gui.SkillMenu;
import com.astrax.skillweapon.skill.SkillDefinition;
import com.astrax.skillweapon.util.Messages;
import com.astrax.skillweapon.weapon.SkillBinding;
import com.astrax.skillweapon.weapon.WeaponService;
import com.astrax.skillweapon.weapon.WeaponService.Outcome;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import com.astrax.skillweapon.util.Text;
import java.util.Locale;

/** Lenh /asw va tab-complete. */
public final class AswCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBS = List.of("help", "list", "info", "menu", "give", "remove", "upgrade",
            "replace", "reload", "givebook", "quality", "fx", "fxunlock", "fxbook", "unbindbook", "books", "finisher", "boss", "bestiary", "admin", "vfx", "preview", "hub");

    private static final List<String> ADMIN_SUBS = List.of("give", "remove", "upgrade", "replace", "reload", "givebook",
            "fxunlock", "fxbook", "unbindbook", "books", "boss", "admin");

    private final AstraxSkillWeapon plugin;

    public AswCommand(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    private Messages msg() {
        return plugin.messages();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length == 0 ? (sender instanceof Player ? "hub" : "help") : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "hub", "main" -> {
                if (sender instanceof Player hp) {
                    new com.astrax.skillweapon.gui.HubMenu(plugin, hp).open();
                } else {
                    help(sender, args);
                }
            }
            case "help" -> help(sender, args);
            case "preview", "thu" -> preview(sender, args);
            case "list" -> list(sender);
            case "info" -> info(sender, args);
            case "menu" -> menu(sender);
            case "give" -> give(sender, args);
            case "remove" -> remove(sender, args);
            case "upgrade" -> upgrade(sender, args);
            case "replace" -> replace(sender, args);
            case "reload" -> reload(sender);
            case "givebook" -> givebook(sender, args);
            case "fxbook" -> fxBook(sender, args);
            case "quality", "chatluong", "hieuung" -> {
                if (!(sender instanceof Player qp)) {
                    msg().send(sender, "general.player-only");
                } else if (perm(sender, "asw.vfx")) {
                    new com.astrax.skillweapon.gui.QualityMenu(plugin, qp).open();
                }
            }
            case "fx", "collection" -> {
                if (!(sender instanceof Player fp)) {
                    msg().send(sender, "general.player-only");
                } else if (perm(sender, "asw.finisher")) {
                    new com.astrax.skillweapon.gui.FxMenu(plugin, fp).open();
                }
            }
            case "fxunlock" -> fxUnlock(sender, args);
            case "unbindbook" -> unbindBook(sender, args);
            case "books" -> books(sender);
            case "boss" -> boss(sender, args);
            case "bestiary" -> {
                if (sender instanceof Player bp) {
                    new com.astrax.skillweapon.gui.BestiaryMenu(plugin, bp).open();
                } else {
                    msg().send(sender, "general.player-only");
                }
            }
            case "admin", "gui", "editor" -> {
                if (!(sender instanceof Player ap)) {
                    msg().send(sender, "general.player-only");
                } else if (perm(sender, "asw.admin")) {
                    new com.astrax.skillweapon.gui.AdminMenu(plugin, ap).open();
                }
            }
            case "vfx" -> {
                if (!(sender instanceof Player vp)) {
                    msg().send(sender, "general.player-only");
                } else if (perm(sender, "asw.vfx")) {
                    new com.astrax.skillweapon.gui.VfxMenu(plugin, vp).open();
                }
            }
            case "finisher" -> finisher(sender, args);
            default -> msg().send(sender, "general.unknown-command");
        }
        return true;
    }

    private boolean perm(CommandSender s, String node) {
        if (s.hasPermission(node) || s.hasPermission("asw.admin")) {
            return true;
        }
        msg().send(s, "general.no-permission");
        return false;
    }

    // ------------------------------------------------------------------ thong tin

    private void help(CommandSender s, String[] args) {
        if (!perm(s, "asw.help")) {
            return;
        }
        boolean admin = args.length >= 2 && args[1].equalsIgnoreCase("admin");
        if (admin && !perm(s, "asw.admin")) {
            return;
        }
        s.sendMessage(msg().get("help.header"));
        for (String line : msg().list(admin ? "help.admin" : "help.member")) {
            s.sendMessage(line);
        }
        if (!admin && s.hasPermission("asw.admin")) {
            s.sendMessage(msg().get("help.admin-hint"));
        }
        s.sendMessage(msg().get("help.footer"));
    }

    /** /asw preview <ky nang> [cap]: xem thu hieu ung ky nang, khong gay sat thuong, khong ton hoi chieu. */
    private void preview(CommandSender s, String[] args) {
        if (!(s instanceof Player p)) {
            msg().send(s, "general.player-only");
            return;
        }
        if (!perm(s, "asw.preview")) {
            return;
        }
        if (args.length < 2) {
            s.sendMessage(Text.color("&b[Astrax] &fDùng: &b/asw preview <kỹ năng> [cấp]"));
            return;
        }
        SkillDefinition d = skill(s, args[1]);
        if (d == null) {
            return;
        }
        int lvl = d.maxLevel();
        try {
            if (args.length >= 3) {
                lvl = Integer.parseInt(args[2]);
            }
        } catch (NumberFormatException ex) {
            lvl = d.maxLevel();
        }
        plugin.skills().preview(p, d.id(), lvl);
    }

    private void list(CommandSender s) {
        if (!perm(s, "asw.list")) {
            return;
        }
        s.sendMessage(msg().get("list.header", "count", plugin.registry().count()));
        for (SkillDefinition d : plugin.registry().definitions()) {
            s.sendMessage(msg().get("list.entry", "rarity", d.rarity().colored(), "id", d.id(),
                    "name", d.displayName(), "max", d.maxLevel()));
        }
        s.sendMessage(msg().get("list.footer"));
    }

    private void info(CommandSender s, String[] args) {
        if (!perm(s, "asw.info")) {
            return;
        }
        Player target;
        if (args.length >= 2) {
            target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                msg().send(s, "general.player-not-found", "player", args[1]);
                return;
            }
        } else if (s instanceof Player p) {
            target = p;
        } else {
            msg().send(s, "general.player-only");
            return;
        }
        ItemStack item = target.getInventory().getItemInMainHand();
        if (!plugin.weapons().isWeapon(item)) {
            msg().send(s, "general.hold-weapon", "player", target.getName());
            return;
        }
        List<SkillBinding> list = plugin.weapons().read(item);
        if (list.isEmpty()) {
            msg().send(s, "info.empty");
            return;
        }
        s.sendMessage(msg().get("info.header"));
        for (SkillBinding b : list) {
            SkillDefinition d = plugin.registry().definition(b.skillId());
            String name = d == null ? b.skillId() : d.displayName();
            s.sendMessage(msg().get("info.entry", "trigger", b.trigger().display(), "name", name,
                    "level", b.level(), "max", d == null ? "?" : d.maxLevel(),
                    "rarity", d == null ? "" : d.rarity().colored()));
        }
        s.sendMessage(msg().get("info.footer"));
    }

    private void menu(CommandSender s) {
        if (!(s instanceof Player p)) {
            msg().send(s, "general.player-only");
            return;
        }
        if (!perm(s, "asw.menu")) {
            return;
        }
        if (!plugin.weapons().isWeapon(p.getInventory().getItemInMainHand())) {
            msg().send(s, "gui.no-weapon");
            return;
        }
        new SkillMenu(plugin, p).open();
    }

    private void books(CommandSender s) {
        if (!(s instanceof Player p)) {
            msg().send(s, "general.player-only");
            return;
        }
        if (!perm(s, "asw.givebook")) {
            return;
        }
        new com.astrax.skillweapon.gui.BookMenu(plugin, p).open();
    }

    /** /asw fxbook <nguoi> <FINISHER|SLASH> <kieu> [so luong] */
    private void fxBook(CommandSender s, String[] args) {
        if (!perm(s, "asw.givebook")) {
            return;
        }
        if (args.length < 4) {
            s.sendMessage(Text.color("&b[Astrax] &fDùng: &b/asw fxbook <người> <FINISHER|SLASH> <kiểu> [số lượng]"));
            return;
        }
        Player t = target(s, args[1]);
        if (t == null) {
            return;
        }
        com.astrax.skillweapon.weapon.EffectBooks.Kind kind;
        try {
            kind = com.astrax.skillweapon.weapon.EffectBooks.Kind.valueOf(args[2].toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            s.sendMessage(Text.color("&b[Astrax] &cLoại phải là FINISHER hoặc SLASH."));
            return;
        }
        if (!com.astrax.skillweapon.weapon.EffectBooks.validStyle(kind, args[3])) {
            s.sendMessage(Text.color("&b[Astrax] &cKiểu không tồn tại: &f" + args[3]));
            return;
        }
        int amount = 1;
        try {
            amount = args.length >= 5 ? Integer.parseInt(args[4]) : 1;
        } catch (NumberFormatException ex) {
            amount = 1;
        }
        give(t, plugin.effectBooks().createFxBook(kind, args[3], amount));
        s.sendMessage(Text.color("&b[Astrax] &fĐã tặng sách hiệu ứng cho &b" + t.getName() + "&f."));
    }

    /** /asw fxunlock <nguoi> <FINISHER|SLASH> <kieu|ALL> [lock] */
    private void fxUnlock(CommandSender s, String[] args) {
        if (!perm(s, "asw.admin")) {
            return;
        }
        if (args.length < 4) {
            s.sendMessage(Text.color("&b[Astrax] &fDùng: &b/asw fxunlock <người> <FINISHER|SLASH> <kiểu|ALL> [lock]"));
            return;
        }
        Player t = target(s, args[1]);
        if (t == null) {
            return;
        }
        com.astrax.skillweapon.weapon.EffectBooks.Kind kind;
        try {
            kind = com.astrax.skillweapon.weapon.EffectBooks.Kind.valueOf(args[2].toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            s.sendMessage(Text.color("&b[Astrax] &cLoại phải là FINISHER hoặc SLASH."));
            return;
        }
        boolean on = !(args.length >= 5 && args[4].equalsIgnoreCase("lock"));
        List<String> list = args[3].equalsIgnoreCase("ALL") ? com.astrax.skillweapon.weapon.EffectBooks.styles(kind)
                : List.of(args[3].toUpperCase(Locale.ROOT));
        for (String st : list) {
            if (com.astrax.skillweapon.weapon.EffectBooks.validStyle(kind, st)) {
                plugin.effectBooks().unlock(t, kind, st, on);
            }
        }
        s.sendMessage(Text.color("&b[Astrax] &fĐã " + (on ? "mở khóa" : "khóa") + " &b" + args[3] + " &fcho &b" + t.getName() + "&f."));
    }

    /** /asw unbindbook <nguoi> [so luong] */
    private void unbindBook(CommandSender s, String[] args) {
        if (!perm(s, "asw.givebook")) {
            return;
        }
        if (args.length < 2) {
            s.sendMessage(Text.color("&b[Astrax] &fDùng: &b/asw unbindbook <người> [số lượng]"));
            return;
        }
        Player t = target(s, args[1]);
        if (t == null) {
            return;
        }
        int amount = 1;
        try {
            amount = args.length >= 3 ? Integer.parseInt(args[2]) : 1;
        } catch (NumberFormatException ex) {
            amount = 1;
        }
        give(t, plugin.effectBooks().createUnbindBook(amount));
        s.sendMessage(Text.color("&b[Astrax] &fĐã tặng Sách Hủy Ép cho &b" + t.getName() + "&f."));
    }

    private static void give(Player t, org.bukkit.inventory.ItemStack book) {
        for (org.bukkit.inventory.ItemStack left : t.getInventory().addItem(book).values()) {
            t.getWorld().dropItemNaturally(t.getLocation(), left);
        }
    }

    private void givebook(CommandSender s, String[] args) {
        if (!perm(s, "asw.givebook")) {
            return;
        }
        if (args.length < 3) {
            s.sendMessage(msg().get("general.unknown-command"));
            return;
        }
        Player t = target(s, args[1]);
        SkillDefinition d = t == null ? null : skill(s, args[2]);
        if (d == null) {
            return;
        }
        int level = 1;
        int amount = 1;
        try {
            if (args.length >= 4) {
                level = Integer.parseInt(args[3]);
            }
            if (args.length >= 5) {
                amount = Integer.parseInt(args[4]);
            }
        } catch (NumberFormatException ex) {
            msg().send(s, "general.invalid-level", "level", args[args.length >= 5 ? 4 : 3]);
            return;
        }
        org.bukkit.inventory.ItemStack book = plugin.weapons().createBook(d, level, amount);
        for (org.bukkit.inventory.ItemStack left : t.getInventory().addItem(book).values()) {
            t.getWorld().dropItemNaturally(t.getLocation(), left);
        }
        msg().send(s, "book.given", "name", d.displayName(), "level", Math.min(level, d.maxLevel()),
                "player", t.getName(), "amount", book.getAmount());
        if (!t.equals(s)) {
            msg().send(t, "book.received", "name", d.displayName(), "level", Math.min(level, d.maxLevel()));
        }
    }

    /** Xem thu hieu ung ket lieu: /asw finisher [kieu] [ky nang] (dung chinh nguoi go lenh lam muc tieu). */
    private void finisher(CommandSender s, String[] args) {
        if (!(s instanceof Player p)) {
            msg().send(s, "general.player-only");
            return;
        }
        if (args.length < 2) {
            if (!perm(s, "asw.finisher")) {
                return;
            }
            if (p.hasPermission("asw.admin")) {
                new com.astrax.skillweapon.gui.FinisherMenu(plugin, p).openAdmin();
            } else {
                new com.astrax.skillweapon.gui.FxMenu(plugin, p, com.astrax.skillweapon.weapon.EffectBooks.Kind.FINISHER).open();
            }
            return;
        }
        if (!perm(s, "asw.admin")) {
            return;
        }
        String style = args.length >= 2 ? args[1] : "RANDOM";
        SkillDefinition d = args.length >= 3 ? skill(s, args[2]) : null;
        if (args.length >= 3 && d == null) {
            return;
        }
        if (d == null && args.length < 2) {
            d = plugin.registry().definitions().isEmpty() ? null : plugin.registry().definitions().iterator().next();
        }
        plugin.finisher().play(p, p, style, d);
    }

    private void boss(CommandSender s, String[] args) {
        if (!perm(s, "asw.boss")) {
            return;
        }
        String act = args.length < 2 ? "list" : args[1].toLowerCase(Locale.ROOT);
        var bm = plugin.bosses();
        switch (act) {
            case "list" -> {
                msg().send(s, "boss.list-header", "count", bm.definitions().size());
                for (var d : bm.definitions().values()) {
                    msg().send(s, "boss.list-entry", "id", d.id(), "name", d.displayName(), "hp", (int) d.health(), "tier", d.tier());
                }
            }
            case "kill" -> msg().send(s, "boss.killed-all", "count", bm.killAll());
            case "setspawn" -> {
                if (!(s instanceof Player p)) {
                    msg().send(s, "general.player-only");
                    return;
                }
                var d = args.length >= 3 ? bm.definition(args[2]) : null;
                if (d == null) {
                    msg().send(s, "boss.unknown", "boss", args.length >= 3 ? args[2] : "?");
                    return;
                }
                bm.setSpawnPoint(d, p.getLocation());
                msg().send(s, "boss.spawnpoint-set", "name", d.displayName(), "minutes", d.respawnMinutes());
            }
            case "spawn" -> {
                if (!(s instanceof Player p)) {
                    msg().send(s, "general.player-only");
                    return;
                }
                var d = args.length >= 3 ? bm.definition(args[2]) : null;
                if (d == null) {
                    msg().send(s, "boss.unknown", "boss", args.length >= 3 ? args[2] : "?");
                    return;
                }
                bm.spawn(p.getLocation(), d);
                msg().send(s, "boss.spawned", "name", d.displayName());
            }
            case "give" -> {
                if (args.length < 4) {
                    s.sendMessage(msg().get("general.unknown-command"));
                    return;
                }
                Player t = target(s, args[2]);
                var d = bm.definition(args[3]);
                if (t == null) {
                    return;
                }
                if (d == null) {
                    msg().send(s, "boss.unknown", "boss", args[3]);
                    return;
                }
                int amount = 1;
                if (args.length >= 5) {
                    try {
                        amount = Integer.parseInt(args[4]);
                    } catch (NumberFormatException ex) {
                        amount = 1;
                    }
                }
                org.bukkit.inventory.ItemStack it = bm.createSummonItem(d, amount);
                for (org.bukkit.inventory.ItemStack left : t.getInventory().addItem(it).values()) {
                    t.getWorld().dropItemNaturally(t.getLocation(), left);
                }
                msg().send(s, "boss.given", "amount", it.getAmount(), "name", d.displayName(), "player", t.getName());
            }
            default -> msg().send(s, "general.unknown-command");
        }
    }

    private void reload(CommandSender s) {
        if (!perm(s, "asw.reload")) {
            return;
        }
        try {
            plugin.reloadAll();
            msg().send(s, "general.reloaded", "count", plugin.registry().count());
        } catch (Exception ex) {
            msg().send(s, "general.reload-failed", "error", String.valueOf(ex.getMessage()));
            plugin.getLogger().warning("Reload that bai: " + ex);
        }
    }

    // ------------------------------------------------------------------ chinh sua vu khi

    private Player target(CommandSender s, String name) {
        Player t = Bukkit.getPlayerExact(name);
        if (t == null) {
            msg().send(s, "general.player-not-found", "player", name);
        }
        return t;
    }

    private SkillDefinition skill(CommandSender s, String id) {
        SkillDefinition d = plugin.registry().definition(id);
        if (d == null) {
            msg().send(s, "general.skill-not-found", "skill", id);
        }
        return d;
    }

    private void give(CommandSender s, String[] args) {
        if (!perm(s, "asw.give")) {
            return;
        }
        if (args.length < 3) {
            s.sendMessage(msg().get("general.unknown-command"));
            return;
        }
        Player t = target(s, args[1]);
        SkillDefinition d = t == null ? null : skill(s, args[2]);
        if (d == null) {
            return;
        }
        int level = 1;
        if (args.length >= 4) {
            try {
                level = Integer.parseInt(args[3]);
            } catch (NumberFormatException ex) {
                msg().send(s, "general.invalid-level", "level", args[3]);
                return;
            }
        }
        Outcome o = plugin.weapons().imbue(t, d, level);
        if (!o.ok()) {
            fail(s, t, d, o);
            return;
        }
        SkillBinding b = o.binding();
        msg().send(s, "weapon.given", "name", d.displayName(), "level", b.level(), "player", t.getName(),
                "trigger", b.trigger().display());
        if (!t.equals(s)) {
            msg().send(t, "weapon.given-target", "name", d.displayName(), "level", b.level(),
                    "trigger", b.trigger().display());
        }
    }

    private void remove(CommandSender s, String[] args) {
        if (!perm(s, "asw.remove")) {
            return;
        }
        if (args.length < 3) {
            s.sendMessage(msg().get("general.unknown-command"));
            return;
        }
        Player t = target(s, args[1]);
        SkillDefinition d = t == null ? null : skill(s, args[2]);
        if (d == null) {
            return;
        }
        Outcome o = plugin.weapons().remove(t, d.id());
        if (!o.ok()) {
            fail(s, t, d, o);
            return;
        }
        msg().send(s, "weapon.removed", "name", d.displayName(), "player", t.getName());
        if (!t.equals(s)) {
            msg().send(t, "weapon.removed-target", "name", d.displayName());
        }
    }

    private void upgrade(CommandSender s, String[] args) {
        if (!perm(s, "asw.upgrade")) {
            return;
        }
        if (args.length < 3) {
            s.sendMessage(msg().get("general.unknown-command"));
            return;
        }
        Player t = target(s, args[1]);
        SkillDefinition d = t == null ? null : skill(s, args[2]);
        if (d == null) {
            return;
        }
        Outcome o = plugin.weapons().upgrade(t, d);
        if (!o.ok()) {
            fail(s, t, d, o);
            return;
        }
        msg().send(s, "weapon.upgraded", "name", d.displayName(), "player", t.getName(), "level", o.binding().level());
        if (!t.equals(s)) {
            msg().send(t, "weapon.upgraded-target", "name", d.displayName(), "level", o.binding().level());
        }
    }

    private void replace(CommandSender s, String[] args) {
        if (!perm(s, "asw.replace")) {
            return;
        }
        if (args.length < 4) {
            s.sendMessage(msg().get("general.unknown-command"));
            return;
        }
        Player t = target(s, args[1]);
        if (t == null) {
            return;
        }
        SkillDefinition oldDef = skill(s, args[2]);
        SkillDefinition newDef = oldDef == null ? null : skill(s, args[3]);
        if (newDef == null) {
            return;
        }
        Outcome o = plugin.weapons().replace(t, oldDef.id(), newDef);
        if (!o.ok()) {
            fail(s, t, o.binding() != null && o.result() == WeaponService.Result.ALREADY_HAS ? newDef : oldDef, o);
            return;
        }
        msg().send(s, "weapon.replaced", "old", oldDef.displayName(), "new", newDef.displayName(), "player", t.getName());
        if (!t.equals(s)) {
            msg().send(t, "weapon.replaced-target", "old", oldDef.displayName(), "new", newDef.displayName());
        }
    }

    private void fail(CommandSender s, Player t, SkillDefinition d, Outcome o) {
        String name = d.displayName();
        switch (o.result()) {
            case NOT_WEAPON -> msg().send(s, "general.hold-weapon", "player", t.getName());
            case ALREADY_HAS -> msg().send(s, "weapon.already-has", "name", name);
            case MISSING -> msg().send(s, "weapon.missing", "name", name);
            case MAX_LEVEL -> msg().send(s, "weapon.max-level", "name", name, "max", d.maxLevel());
            case FULL -> msg().send(s, "weapon.full", "max", plugin.getConfig().getInt("weapons.max-skills-per-weapon", 3));
            case NO_TRIGGER -> msg().send(s, "weapon.no-trigger");
            case INCOMPATIBLE -> msg().send(s, "weapon.incompatible", "name", name,
                    "category", com.astrax.skillweapon.skill.WeaponCategory.of(
                            t.getInventory().getItemInMainHand().getType()).name());
            case DISABLED -> msg().send(s, "weapon.disabled", "name", name);
            default -> msg().send(s, "general.not-a-weapon");
        }
    }

    // ------------------------------------------------------------------ tab-complete

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String sub : SUBS) {
                if (ADMIN_SUBS.contains(sub) ? sender.hasPermission("asw.admin") : true) {
                    out.add(sub);
                }
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("help") && sender.hasPermission("asw.admin")) {
            out.add("admin");
        } else if (args.length == 2 && args[0].equalsIgnoreCase("preview")) {
            out.addAll(plugin.registry().ids());
        } else if (args.length == 2 && List.of("give", "remove", "upgrade", "replace", "info").contains(args[0].toLowerCase(Locale.ROOT))) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                out.add(p.getName());
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("boss")) {
            out.addAll(List.of("spawn", "give", "list", "kill", "setspawn"));
        } else if (args.length == 3 && args[0].equalsIgnoreCase("boss") && (args[1].equalsIgnoreCase("spawn") || args[1].equalsIgnoreCase("setspawn"))) {
            out.addAll(plugin.bosses().definitions().keySet());
        } else if (args.length == 3 && args[0].equalsIgnoreCase("boss") && args[1].equalsIgnoreCase("give")) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                out.add(p.getName());
            }
        } else if (args.length == 4 && args[0].equalsIgnoreCase("boss") && args[1].equalsIgnoreCase("give")) {
            out.addAll(plugin.bosses().definitions().keySet());
        } else if (args.length == 2 && args[0].equalsIgnoreCase("finisher")) {
            out.addAll(List.of(com.astrax.skillweapon.effect.FinisherManager.STYLES));
            out.add("RANDOM");
        } else if (args.length == 3 && args[0].equalsIgnoreCase("finisher")) {
            out.addAll(plugin.registry().ids());
        } else if (args.length == 2 && (args[0].equalsIgnoreCase("fxbook") || args[0].equalsIgnoreCase("fxunlock") || args[0].equalsIgnoreCase("unbindbook"))) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                out.add(p.getName());
            }
        } else if (args.length == 3 && (args[0].equalsIgnoreCase("fxbook") || args[0].equalsIgnoreCase("fxunlock"))) {
            out.addAll(List.of("FINISHER", "SLASH"));
        } else if (args.length == 4 && (args[0].equalsIgnoreCase("fxbook") || args[0].equalsIgnoreCase("fxunlock"))) {
            out.add("ALL");
            try {
                out.addAll(com.astrax.skillweapon.weapon.EffectBooks.styles(
                        com.astrax.skillweapon.weapon.EffectBooks.Kind.valueOf(args[2].toUpperCase(Locale.ROOT))));
            } catch (IllegalArgumentException ignored) {
                // chua nhap loai
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("givebook")) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                out.add(p.getName());
            }
        } else if (args.length == 3 && args[0].equalsIgnoreCase("givebook")) {
            out.addAll(plugin.registry().ids());
        } else if (args.length == 3 && List.of("give", "remove", "upgrade", "replace").contains(args[0].toLowerCase(Locale.ROOT))) {
            out.addAll(plugin.registry().ids());
        } else if (args.length == 4 && args[0].equalsIgnoreCase("replace")) {
            out.addAll(plugin.registry().ids());
        } else if (args.length == 4 && (args[0].equalsIgnoreCase("give") || args[0].equalsIgnoreCase("givebook"))) {
            SkillDefinition d = plugin.registry().definition(args[2]);
            int max = d == null ? 5 : d.maxLevel();
            for (int i = 1; i <= max; i++) {
                out.add(String.valueOf(i));
            }
        }
        String last = args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
        out.removeIf(x -> !x.toLowerCase(Locale.ROOT).startsWith(last));
        return out;
    }
}
