package com.astrax.skillweapon.gui;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/** Nhan mot dong chat tiep theo cua quan tri vien (dung de doi ten skill trong GUI). */
public final class ChatPrompt implements Listener {

    private static final Map<UUID, Consumer<String>> WAITING = new ConcurrentHashMap<>();
    private final Plugin plugin;

    public ChatPrompt(Plugin plugin) {
        this.plugin = plugin;
    }

    public static void ask(Player p, Consumer<String> onText) {
        WAITING.put(p.getUniqueId(), onText);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent e) {
        Consumer<String> c = WAITING.remove(e.getPlayer().getUniqueId());
        if (c == null) {
            return;
        }
        e.setCancelled(true);
        String text = PlainTextComponentSerializer.plainText().serialize(e.message());
        Bukkit.getScheduler().runTask(plugin, () -> c.accept(text));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        WAITING.remove(e.getPlayer().getUniqueId());
    }
}
