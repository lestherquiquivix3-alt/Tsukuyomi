package com.kingofdownlow.tsukuyomi.listener;

import com.kingofdownlow.tsukuyomi.TsukuyomiPlugin;
import com.kingofdownlow.tsukuyomi.ability.AbilityManager;
import com.kingofdownlow.tsukuyomi.util.SmallCaps;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;

public final class TsukuyomiListener implements Listener {

    private final TsukuyomiPlugin plugin;

    public TsukuyomiListener(TsukuyomiPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSwapHand(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        AbilityManager am = plugin.getAbilityManager();

        // Opponents trapped in Genjutsu cannot use [F] or [Shift+F] abilities
        if (am.isGenjutsuOpponent(player.getUniqueId())) {
            event.setCancelled(true);
            player.sendActionBar(SmallCaps.mm("<red>Genjutsu: Abilities are sealed!"));
            return;
        }

        if (plugin.getTsukuyomiItem().isTsukuyomi(player.getInventory().getItemInMainHand())) {
            event.setCancelled(true);
            if (player.isSneaking()) {
                am.activateTsukuyomi(player);
            } else {
                am.activateGenjutsu(player);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player attacker && event.getEntity() instanceof Player victim) {
            if (plugin.getTsukuyomiItem().isTsukuyomi(attacker.getInventory().getItemInMainHand())) {
                plugin.getAbilityManager().handlePassiveHit(attacker, victim);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent event) {
        Player player = event.getPlayer();
        AbilityManager am = plugin.getAbilityManager();
        if (!am.isGenjutsuOpponent(player.getUniqueId())) return;
        if (!plugin.getConfig().getBoolean("abilities.genjutsu.block-non-health-consumables", true)) return;

        if (!am.isHealthPotion(event.getItem())) {
            event.setCancelled(true);
            player.sendActionBar(SmallCaps.mm("<red>Genjutsu: Health Potions ONLY!"));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Player player = event.getPlayer();
        AbilityManager am = plugin.getAbilityManager();
        if (!am.isGenjutsuOpponent(player.getUniqueId())) return;

        ItemStack item = event.getItem();
        if (item == null || item.getType() == Material.AIR) return;

        Material type = item.getType();
        if (type == Material.SPLASH_POTION || type == Material.LINGERING_POTION) {
            if (!am.isHealthPotion(item)) {
                event.setCancelled(true);
                player.sendActionBar(SmallCaps.mm("<red>Genjutsu: Health Potions ONLY!"));
            }
        } else if (type == Material.ENDER_PEARL || type == Material.CHORUS_FRUIT
                || type == Material.WIND_CHARGE || type == Material.GOLDEN_APPLE
                || type == Material.ENCHANTED_GOLDEN_APPLE || type == Material.MILK_BUCKET) {
            event.setCancelled(true);
            player.sendActionBar(SmallCaps.mm("<red>Genjutsu: Only Health Potions are allowed!"));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        if (plugin.getAbilityManager().isGenjutsuOpponent(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
            event.getPlayer().sendActionBar(SmallCaps.mm("<red>Genjutsu: You cannot use buckets!"));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        if (plugin.getAbilityManager().isGenjutsuOpponent(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
            event.getPlayer().sendActionBar(SmallCaps.mm("<red>Genjutsu: You cannot use buckets!"));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        if (plugin.getAbilityManager().isGenjutsuOpponent(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
            event.getPlayer().sendActionBar(SmallCaps.mm("<red>Genjutsu: You cannot place blocks!"));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        AbilityManager am = plugin.getAbilityManager();
        if (am.isGenjutsuOpponent(event.getPlayer().getUniqueId()) || am.isDomeBlock(event.getBlock())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Location from = event.getFrom();
        Location to = event.getTo();
        if (from.getX() == to.getX() && from.getY() == to.getY() && from.getZ() == to.getZ()) return;

        Player player = event.getPlayer();
        AbilityManager am = plugin.getAbilityManager();

        if (am.isFrozenByTsukuyomi(player.getUniqueId())) {
            to.setX(from.getX());
            to.setZ(from.getZ());
            if (to.getY() > from.getY()) to.setY(from.getY());
            return;
        }

        if (!am.canMoveInDome(player, to)) {
            to.setX(from.getX());
            to.setY(from.getY());
            to.setZ(from.getZ());
            player.sendActionBar(SmallCaps.mm("<#B80D22>The Tsukuyomi barrier blocks your path!"));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (event.getCause() == PlayerTeleportEvent.TeleportCause.PLUGIN) return;
        Player player = event.getPlayer();
        AbilityManager am = plugin.getAbilityManager();

        if (am.isFrozenByTsukuyomi(player.getUniqueId())
                || am.isInGenjutsu(player.getUniqueId())
                || !am.canMoveInDome(player, event.getTo())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        plugin.getAbilityManager().handlePlayerExit(event.getEntity().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.getAbilityManager().handlePlayerExit(event.getPlayer().getUniqueId());
    }
}
