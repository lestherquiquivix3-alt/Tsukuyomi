package com.kingofdownlow.tsukuyomi.util;

import com.kingofdownlow.tsukuyomi.TsukuyomiPlugin;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public final class TsukuyomiItem {

    private final TsukuyomiPlugin plugin;
    private final NamespacedKey weaponKey;
    private final NamespacedKey damageKey;
    private final NamespacedKey speedKey;
    private final NamespacedKey modelKey;

    public TsukuyomiItem(TsukuyomiPlugin plugin) {
        this.plugin = plugin;
        this.weaponKey = new NamespacedKey(plugin, "tsukuyomi_weapon");
        this.damageKey = new NamespacedKey(plugin, "tsukuyomi_damage");
        this.speedKey = new NamespacedKey(plugin, "tsukuyomi_speed");
        this.modelKey = new NamespacedKey("tsukuyomi", "tsukuyomi_sword");
    }

    public ItemStack createSword() {
        ItemStack sword = new ItemStack(Material.NETHERITE_SWORD);
        updateSwordMeta(sword);
        return sword;
    }

    public void updateSwordMeta(ItemStack item) {
        if (item == null || item.getType().isAir()) return;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;

        FileConfiguration cfg = plugin.getConfig();
        int fCd = cfg.getInt("abilities.genjutsu.cooldown-seconds", 60);
        int fDur = cfg.getInt("abilities.genjutsu.duration-seconds", 15);
        double fDmg = cfg.getDouble("abilities.genjutsu.damage-hearts", 2.0);

        int sfCd = cfg.getInt("abilities.tsukuyomi.cooldown-seconds", 90);
        int sfDur = cfg.getInt("abilities.tsukuyomi.duration-seconds", 12);
        int sfStr = cfg.getInt("abilities.tsukuyomi.strength-seconds", 8);
        int sfFreeze = cfg.getInt("abilities.tsukuyomi.freeze-seconds", 4);
        double sfDmg = cfg.getDouble("abilities.tsukuyomi.damage-hearts", 3.0);

        int pHits = cfg.getInt("abilities.passive.hits-required", 10);
        double pDmg = cfg.getDouble("abilities.passive.bonus-damage-hearts", 2.0);
        int pSpd = cfg.getInt("abilities.passive.speed-level", 5);
        int pSpdDur = cfg.getInt("abilities.passive.speed-duration-seconds", 3);

        double baseDmg = cfg.getDouble("weapon.base-damage", 9.0);
        double atkSpd = cfg.getDouble("weapon.attack-speed", -2.4);
        boolean unbreakable = cfg.getBoolean("weapon.unbreakable", true);

        meta.displayName(SmallCaps.mm("<!italic><gradient:#8B0000:#FF1E3C:#8B0000><bold>Tsukuyomi</bold></gradient>"));
        meta.setItemModel(modelKey);
        meta.setUnbreakable(unbreakable);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_UNBREAKABLE);

        meta.removeAttributeModifier(Attribute.ATTACK_DAMAGE);
        meta.removeAttributeModifier(Attribute.ATTACK_SPEED);
        meta.addAttributeModifier(
                Attribute.ATTACK_DAMAGE,
                new AttributeModifier(damageKey, baseDmg - 1.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND)
        );
        meta.addAttributeModifier(
                Attribute.ATTACK_SPEED,
                new AttributeModifier(speedKey, atkSpd, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND)
        );

        meta.getPersistentDataContainer().set(weaponKey, PersistentDataType.BYTE, (byte) 1);

        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(SmallCaps.mm("<!italic><#FF2A42><bold>Abilities</bold>"));
        lore.add(SmallCaps.mm("<!italic><#FF5555>[F] Genjutsu <dark_gray>• <gray>Cooldown: <white>" + fCd + "s <dark_gray>| <gray>Lasts: <white>" + fDur + "s"));
        lore.add(SmallCaps.mm("<!italic><gray>  Traps your target in a crimson Sharingan"));
        lore.add(SmallCaps.mm("<!italic><gray>  dimension dealing <red>" + fmt(fDmg) + "❤<gray>. Opponents cannot use"));
        lore.add(SmallCaps.mm("<!italic><gray>  abilities, gapples, buckets, or place blocks."));
        lore.add(SmallCaps.mm("<!italic><gray>  <#FF7777>Only Health Potions are allowed."));
        lore.add(Component.empty());
        lore.add(SmallCaps.mm("<!italic><#B80D22>[Shift + F] Tsukuyomi <dark_gray>• <gray>Cooldown: <white>" + sfCd + "s <dark_gray>| <gray>Lasts: <white>" + sfDur + "s"));
        lore.add(SmallCaps.mm("<!italic><gray>  Summons a giant Red Moon & Mangekyo Sharingan"));
        lore.add(SmallCaps.mm("<!italic><gray>  in the sky inside a sealed dark red dome."));
        lore.add(SmallCaps.mm("<!italic><gray>  Deals <red>" + fmt(sfDmg) + "❤<gray>, freezes foes <white>" + sfFreeze + "s<gray>, grants <red>Strength II <white>(" + sfStr + "s)<gray>."));
        lore.add(Component.empty());
        lore.add(SmallCaps.mm("<!italic><#FFAA00><bold>Passive</bold> <dark_gray>• <#FF4455>Crimson Blur"));
        lore.add(SmallCaps.mm("<!italic><gray>  Hits grant <aqua>Speed " + roman(pSpd) + " <white>(" + pSpdDur + "s)<gray>."));
        lore.add(SmallCaps.mm("<!italic><gray>  Every <white>" + pHits + " hits <gray>deals <red>+" + fmt(pDmg) + "❤ <gray>bonus damage."));
        lore.add(Component.empty());
        lore.add(SmallCaps.mm("<!italic><dark_gray>Made by <#FF2A42>KingOfDownLow"));

        meta.lore(lore);
        item.setItemMeta(meta);
    }

    public boolean isTsukuyomi(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(weaponKey, PersistentDataType.BYTE);
    }

    private String fmt(double val) {
        if (val == Math.floor(val)) return String.valueOf((int) val);
        return String.valueOf(val);
    }

    private String roman(int level) {
        return switch (level) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> String.valueOf(level);
        };
    }
}
