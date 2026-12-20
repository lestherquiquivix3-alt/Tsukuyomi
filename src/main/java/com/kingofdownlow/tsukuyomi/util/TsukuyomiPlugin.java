package com.kingofdownlow.tsukuyomi;

import com.kingofdownlow.tsukuyomi.ability.AbilityManager;
import com.kingofdownlow.tsukuyomi.command.TsukuyomiCommand;
import com.kingofdownlow.tsukuyomi.gui.ConfigGui;
import com.kingofdownlow.tsukuyomi.listener.TsukuyomiListener;
import com.kingofdownlow.tsukuyomi.util.TsukuyomiItem;
import com.kingofdownlow.tsukuyomi.world.VoidWorldManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

public final class TsukuyomiPlugin extends JavaPlugin {

    private TsukuyomiItem tsukuyomiItem;
    private VoidWorldManager voidWorldManager;
    private AbilityManager abilityManager;
    private ConfigGui configGui;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getConfig().options().copyDefaults(true);
        saveConfig();

        this.tsukuyomiItem = new TsukuyomiItem(this);
        this.voidWorldManager = new VoidWorldManager();
        this.voidWorldManager.getOrCreateGenjutsuWorld();
        this.abilityManager = new AbilityManager(this);
        this.configGui = new ConfigGui(this);

        Bukkit.getPluginManager().registerEvents(new TsukuyomiListener(this), this);
        Bukkit.getPluginManager().registerEvents(this.configGui, this);

        TsukuyomiCommand cmd = new TsukuyomiCommand(this);
        if (getCommand("tsukuyomi") != null) {
            getCommand("tsukuyomi").setExecutor(cmd);
            getCommand("tsukuyomi").setTabCompleter(cmd);
        }

        Bukkit.getScheduler().runTaskTimer(this, () -> abilityManager.tick(), 1L, 1L);
    }

    @Override
    public void onDisable() {
        if (abilityManager != null) {
            abilityManager.shutdown();
        }
    }

    public void syncAllOnlineSwords() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            for (ItemStack item : p.getInventory().getContents()) {
                if (tsukuyomiItem.isTsukuyomi(item)) {
                    tsukuyomiItem.updateSwordMeta(item);
                }
            }
        }
    }

    public TsukuyomiItem getTsukuyomiItem() { return tsukuyomiItem; }
    public VoidWorldManager getVoidWorldManager() { return voidWorldManager; }
    public AbilityManager getAbilityManager() { return abilityManager; }
    public ConfigGui getConfigGui() { return configGui; }
}
