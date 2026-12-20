package com.astrax.skillweapon.util;

import com.astrax.skillweapon.AstraxSkillWeapon;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Doc messages.yml, tu dong thay {prefix} va ma mau. */
public final class Messages {

    private final AstraxSkillWeapon plugin;
    private YamlConfiguration yaml = new YamlConfiguration();
    private String prefix = "";

    public Messages(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        File file = new File(plugin.getDataFolder(), "messages.yml");
        yaml = YamlConfiguration.loadConfiguration(file);
        prefix = yaml.getString("prefix", "");
    }

    public String prefix() {
        return Text.color(prefix);
    }

    /** Lay thong diep da thay the placeholder va to mau. Tham so dang key, value, ... */
    public String get(String path, Object... pairs) {
        String raw = yaml.getString(path);
        if (raw == null) {
            return Text.color("&c[thieu messages.yml: " + path + "]");
        }
        raw = raw.replace("{prefix}", prefix);
        return Text.color(Text.replace(raw, pairs));
    }

    public List<String> list(String path, Object... pairs) {
        List<String> out = new ArrayList<>();
        for (String s : yaml.getStringList(path)) {
            out.add(Text.color(Text.replace(s.replace("{prefix}", prefix), pairs)));
        }
        return out;
    }

    public void send(CommandSender to, String path, Object... pairs) {
        String msg = get(path, pairs);
        if (!msg.isEmpty()) {
            to.sendMessage(msg);
        }
    }
}
