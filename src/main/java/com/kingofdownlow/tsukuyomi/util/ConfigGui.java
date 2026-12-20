package com.kingofdownlow.tsukuyomi.gui;

import com.kingofdownlow.tsukuyomi.TsukuyomiPlugin;
import com.kingofdownlow.tsukuyomi.util.SmallCaps;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

public final class ConfigGui implements Listener {

    private final TsukuyomiPlugin plugin;

    public ConfigGui(TsukuyomiPlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        GuiHolder holder = new GuiHolder();
        Inventory inv = Bukkit.createInventory(holder, 36, SmallCaps.mm("<#FF1E3C><bold>Tsukuyomi Config Menu</bold>"));
        holder.inv = inv;

        ItemStack filler = makeSimple(Material.BLACK_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < 36; i++) inv.setItem(i, filler);

        FileConfiguration cfg = plugin.getConfig();

        // Row 1: [F] Genjutsu
        inv.setItem(10, makeCustom("sharingan_moon", "<#FF5555><bold>[F] Genjutsu Cooldown</bold>",
                List.of("<gray>Current: <white>" + cfg.getInt("abilities.genjutsu.cooldown-seconds") + "s", "", "<green>Left-Click: +5s", "<red>Right-Click: -5s")));
        inv.setItem(11, makeCustom("sharingan_moon", "<#FF5555><bold>[F] Genjutsu Duration</bold>",
                List.of("<gray>Current: <white>" + cfg.getInt("abilities.genjutsu.duration-seconds") + "s", "", "<green>Left-Click: +1s", "<red>Right-Click: -1s")));
        inv.setItem(12, makeCustom("sharingan_moon", "<#FF5555><bold>[F] Genjutsu Damage</bold>",
                List.of("<gray>Current: <red>" + cfg.getDouble("abilities.genjutsu.damage-hearts") + "❤", "", "<green>Left-Click: +0.5❤", "<red>Right-Click: -0.5❤")));

        // Row 1 right: Passive
        inv.setItem(14, makeCustom("crimson_aura", "<#FFAA00><bold>Passive Hits Required</bold>",
                List.of("<gray>Current: <white>" + cfg.getInt("abilities.passive.hits-required") + " hits", "", "<green>Left-Click: +1", "<red>Right-Click: -1")));
        inv.setItem(15, makeCustom("crimson_aura", "<#FFAA00><bold>Passive Bonus Damage</bold>",
                List.of("<gray>Current: <red>" + cfg.getDouble("abilities.passive.bonus-damage-hearts") + "❤", "", "<green>Left-Click: +0.5❤", "<red>Right-Click: -0.5❤")));
        inv.setItem(16, makeCustom("crimson_aura", "<#FFAA00><bold>Passive Speed Duration</bold>",
                List.of("<gray>Current: <white>" + cfg.getInt("abilities.passive.speed-duration-seconds") + "s", "", "<green>Left-Click: +1s", "<red>Right-Click: -1s")));

        // Row 2: [Shift + F] Tsukuyomi
        inv.setItem(19, makeCustom("mangekyo_sharingan", "<#B80D22><bold>[Shift+F] Cooldown</bold>",
                List.of("<gray>Current: <white>" + cfg.getInt("abilities.tsukuyomi.cooldown-seconds") + "s", "", "<green>Left-Click: +5s", "<red>Right-Click: -5s")));
        inv.setItem(20, makeCustom("mangekyo_sharingan", "<#B80D22><bold>[Shift+F] Dome Duration</bold>",
                List.of("<gray>Current: <white>" + cfg.getInt("abilities.tsukuyomi.duration-seconds") + "s", "", "<green>Left-Click: +1s", "<red>Right-Click: -1s")));
        inv.setItem(21, makeCustom("mangekyo_sharingan", "<#B80D22><bold>[Shift+F] Strength II Time</bold>",
                List.of("<gray>Current: <white>" + cfg.getInt("abilities.tsukuyomi.strength-seconds") + "s", "", "<green>Left-Click: +1s", "<red>Right-Click: -1s")));
        inv.setItem(22, makeCustom("mangekyo_sharingan", "<#B80D22><bold>[Shift+F] Freeze Time</bold>",
                List.of("<gray>Current: <white>" + cfg.getInt("abilities.tsukuyomi.freeze-seconds") + "s", "", "<green>Left-Click: +1s", "<red>Right-Click: -1s")));
        inv.setItem(23, makeCustom("mangekyo_sharingan", "<#B80D22><bold>[Shift+F] Damage</bold>",
                List.of("<gray>Current: <red>" + cfg.getDouble("abilities.tsukuyomi.damage-hearts") + "❤", "", "<green>Left-Click: +0.5❤", "<red>Right-Click: -0.5❤")));

        // Sync Sword Lore button
        inv.setItem(25, makeCustom("tsukuyomi_sword", "<#FF1E3C><bold>Save & Sync Swords</bold>",
                List.of("<gray>Click to refresh all online", "<gray>Tsukuyomi sword lore.")));

        player.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof GuiHolder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;

        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 36) return;

        boolean inc = event.isLeftClick();
        boolean dec = event.isRightClick();
        if (!inc && !dec) return;

        int dir = inc ? 1 : -1;
        FileConfiguration cfg = plugin.getConfig();
        boolean changed = true;

        switch (slot) {
            case 10 -> adjustInt(cfg, "abilities.genjutsu.cooldown-seconds", dir * 5, 1);
            case 11 -> adjustInt(cfg, "abilities.genjutsu.duration-seconds", dir, 1);
            case 12 -> adjustDouble(cfg, "abilities.genjutsu.damage-hearts", dir * 0.5, 0.0);
            case 14 -> adjustInt(cfg, "abilities.passive.hits-required", dir, 1);
            case 15 -> adjustDouble(cfg, "abilities.passive.bonus-damage-hearts", dir * 0.5, 0.0);
            case 16 -> adjustInt(cfg, "abilities.passive.speed-duration-seconds", dir, 1);
            case 19 -> adjustInt(cfg, "abilities.tsukuyomi.cooldown-seconds", dir * 5, 1);
            case 20 -> adjustInt(cfg, "abilities.tsukuyomi.duration-seconds", dir, 1);
            case 21 -> adjustInt(cfg, "abilities.tsukuyomi.strength-seconds", dir, 1);
            case 22 -> adjustInt(cfg, "abilities.tsukuyomi.freeze-seconds", dir, 0);
            case 23 -> adjustDouble(cfg, "abilities.tsukuyomi.damage-hearts", dir * 0.5, 0.0);
            case 25 -> {
                plugin.saveConfig();
                plugin.syncAllOnlineSwords();
                player.sendMessage(SmallCaps.mm("<green>Saved config & updated all online Tsukuyomi swords!"));
                player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.2f);
                return;
            }
            default -> changed = false;
        }

        if (changed) {
            plugin.saveConfig();
            plugin.syncAllOnlineSwords();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, inc ? 1.2f : 0.9f);
            open(player);
        }
    }

    private void adjustInt(FileConfiguration cfg, String path, int delta, int min) {
        cfg.set(path, Math.max(min, cfg.getInt(path) + delta));
    }

    private void adjustDouble(FileConfiguration cfg, String path, double delta, double min) {
        double next = Math.max(min, Math.round((cfg.getDouble(path) + delta) * 10.0) / 10.0);
        cfg.set(path, next);
    }

    private ItemStack makeSimple(Material mat, String name, List<String> loreLines) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(SmallCaps.mm("<!italic>" + name));
            meta.lore(loreLines.stream().map(s -> SmallCaps.mm("<!italic>" + s)).toList());
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack makeCustom(String model, String name, List<String> loreLines) {
        ItemStack item = makeSimple(Material.PAPER, name, loreLines);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setItemModel(new NamespacedKey("tsukuyomi", model));
            item.setItemMeta(meta);
        }
        return item;
    }

    private static final class GuiHolder implements InventoryHolder {
        Inventory inv;
        @Override
        public Inventory getInventory() {
            return inv;
        }
    }
}
