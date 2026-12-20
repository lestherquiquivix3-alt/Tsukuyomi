package com.kingofdownlow.tsukuyomi.ability;

import com.kingofdownlow.tsukuyomi.TsukuyomiPlugin;
import com.kingofdownlow.tsukuyomi.util.SmallCaps;
import com.kingofdownlow.tsukuyomi.world.VoidWorldManager;
import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.time.Duration;
import java.util.*;

public final class AbilityManager {

    private final TsukuyomiPlugin plugin;
    private final Map<UUID, Long> genjutsuCooldowns = new HashMap<>();
    private final Map<UUID, Long> tsukuyomiCooldowns = new HashMap<>();
    private final Map<UUID, Integer> passiveHits = new HashMap<>();
    private final Set<UUID> applyingBonusDamage = new HashSet<>();

    private final Map<UUID, GenjutsuSession> activeGenjutsuByPlayer = new HashMap<>();
    private final List<GenjutsuSession> activeGenjutsuSessions = new ArrayList<>();
    private final List<TsukuyomiDome> activeDomes = new ArrayList<>();

    public AbilityManager(TsukuyomiPlugin plugin) {
        this.plugin = plugin;
    }

    public void tick() {
        long now = System.currentTimeMillis();

        // 1. Red aura particles around Tsukuyomi holders
        if (plugin.getConfig().getBoolean("weapon.aura-particles", true)) {
            Particle.DustOptions deepRed = new Particle.DustOptions(Color.fromRGB(195, 10, 28), 1.35f);
            Particle.DustOptions darkCrimson = new Particle.DustOptions(Color.fromRGB(95, 0, 12), 1.65f);
            double angle = (now % 2000L) / 2000.0 * Math.PI * 2.0;

            for (Player p : Bukkit.getOnlinePlayers()) {
                if (!plugin.getTsukuyomiItem().isTsukuyomi(p.getInventory().getItemInMainHand())) continue;
                Location base = p.getLocation();
                for (int i = 0; i < 3; i++) {
                    double a = angle + i * (Math.PI * 2.0 / 3.0);
                    double rx = Math.cos(a) * 0.85;
                    double rz = Math.sin(a) * 0.85;
                    double ry = 0.25 + ((i + (now / 250.0)) % 1.6);
                    p.getWorld().spawnParticle(Particle.DUST, base.clone().add(rx, ry, rz), 1, 0, 0, 0, 0, i == 0 ? darkCrimson : deepRed);
                }
                if ((now / 150L) % 2 == 0) {
                    p.getWorld().spawnParticle(Particle.CRIMSON_SPORE, base.clone().add(0, 1.0, 0), 2, 0.45, 0.55, 0.45, 0.01);
                }
            }
        }

        // 2. Tick Genjutsu dimensions
        Iterator<GenjutsuSession> gIt = activeGenjutsuSessions.iterator();
        while (gIt.hasNext()) {
            GenjutsuSession session = gIt.next();
            if (now >= session.endTime) {
                endGenjutsu(session);
                gIt.remove();
                continue;
            }
            if (session.moon != null && !session.moon.isDead()) {
                float spin = (float) (((now - session.startTime) / 1000.0) * 0.35);
                session.moon.setTransformation(new Transformation(
                        new Vector3f(0f, 0f, 0f),
                        new AxisAngle4f(spin, 0f, 0f, 1f),
                        new Vector3f(26f, 26f, 1f),
                        new AxisAngle4f(0f, 0f, 0f, 1f)
                ));
            }
            Location center = plugin.getVoidWorldManager().getSlotCenter(session.slot);
            if (center.getWorld() != null) {
                center.getWorld().spawnParticle(Particle.CRIMSON_SPORE, center.clone().add(0, 4, 0), 8, 9, 4, 9, 0.02);
            }
        }

        // 3. Tick Tsukuyomi domes
        Iterator<TsukuyomiDome> dIt = activeDomes.iterator();
        while (dIt.hasNext()) {
            TsukuyomiDome dome = dIt.next();
            if (now >= dome.endTime) {
                endTsukuyomiDome(dome);
                dIt.remove();
                continue;
            }
            float spin = (float) (((now - dome.startTime) / 1000.0) * 0.55);
            if (dome.mangekyoSky != null && !dome.mangekyoSky.isDead()) {
                dome.mangekyoSky.setTransformation(new Transformation(
                        new Vector3f(0f, 0f, 0f),
                        new AxisAngle4f(spin, 0f, 0f, 1f),
                        new Vector3f(28f, 28f, 1f),
                        new AxisAngle4f(0f, 0f, 0f, 1f)
                ));
            }
            if (dome.redMoon != null && !dome.redMoon.isDead()) {
                dome.redMoon.setTransformation(new Transformation(
                        new Vector3f(0f, 0f, 0f),
                        new AxisAngle4f(-spin * 0.4f, 0f, 0f, 1f),
                        new Vector3f(18f, 18f, 1f),
                        new AxisAngle4f(0f, 0f, 0f, 1f)
                ));
            }
            Particle.DustOptions domeDust = new Particle.DustOptions(Color.fromRGB(160, 0, 20), 1.8f);
            dome.center.getWorld().spawnParticle(Particle.DUST, dome.center.clone().add(0, 2.5, 0), 10, dome.radius * 0.55, 2.5, dome.radius * 0.55, 0, domeDust);
        }
    }

    // =========================================================================
    // [F] GENJUTSU
    // =========================================================================
    public void activateGenjutsu(Player caster) {
        FileConfiguration cfg = plugin.getConfig();
        if (!caster.hasPermission(cfg.getString("permissions.use", "tsukuyomi.use"))) {
            caster.sendMessage(SmallCaps.mm("<red>You do not have permission to use Tsukuyomi abilities."));
            return;
        }
        if (activeGenjutsuByPlayer.containsKey(caster.getUniqueId())) {
            caster.sendActionBar(SmallCaps.mm("<red>You are already inside a Genjutsu!"));
            return;
        }

        long now = System.currentTimeMillis();
        long cdMillis = cfg.getInt("abilities.genjutsu.cooldown-seconds", 60) * 1000L;
        long cdEnd = genjutsuCooldowns.getOrDefault(caster.getUniqueId(), 0L);
        if (now < cdEnd) {
            long left = (cdEnd - now + 999) / 1000;
            caster.sendActionBar(SmallCaps.mm("<#FF5555>[F] Genjutsu <gray>on cooldown: <white>" + left + "s"));
            return;
        }

        double radius = cfg.getDouble("abilities.genjutsu.radius", 12.0);
        Player target = findTarget(caster, radius);
        if (target == null) {
            caster.sendActionBar(SmallCaps.mm("<red>No opponent found within " + (int) radius + " blocks!"));
            return;
        }
        if (activeGenjutsuByPlayer.containsKey(target.getUniqueId())) {
            caster.sendActionBar(SmallCaps.mm("<red>That opponent is already trapped in a Genjutsu!"));
            return;
        }

        genjutsuCooldowns.put(caster.getUniqueId(), now + cdMillis);

        int durationSec = cfg.getInt("abilities.genjutsu.duration-seconds", 15);
        double damageHp = cfg.getDouble("abilities.genjutsu.damage-hearts", 2.0) * 2.0;

        VoidWorldManager vwm = plugin.getVoidWorldManager();
        int slot = vwm.allocateSlot();
        ItemDisplay moon = vwm.buildArenaAndMoon(slot);
        Location center = vwm.getSlotCenter(slot);

        Location casterReturn = caster.getLocation().clone();
        Location targetReturn = target.getLocation().clone();

        Location casterSpawn = center.clone().add(0, 0, 7);
        casterSpawn.setYaw(180f);
        casterSpawn.setPitch(0f);

        Location targetSpawn = center.clone().add(0, 0, -7);
        targetSpawn.setYaw(0f);
        targetSpawn.setPitch(0f);

        GenjutsuSession session = new GenjutsuSession(
                slot, caster.getUniqueId(), target.getUniqueId(),
                casterReturn, targetReturn, moon, now, now + durationSec * 1000L
        );
        activeGenjutsuSessions.add(session);
        activeGenjutsuByPlayer.put(caster.getUniqueId(), session);
        activeGenjutsuByPlayer.put(target.getUniqueId(), session);

        caster.teleport(casterSpawn);
        target.teleport(targetSpawn);

        if (damageHp > 0) {
            applyingBonusDamage.add(caster.getUniqueId());
            try {
                target.damage(damageHp, caster);
            } finally {
                applyingBonusDamage.remove(caster.getUniqueId());
            }
        }

        target.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, 60, 0, false, false));
        caster.getWorld().playSound(center, Sound.ENTITY_ENDERMAN_STARE, 1.4f, 0.6f);
        caster.getWorld().playSound(center, Sound.BLOCK_END_PORTAL_SPAWN, 1.0f, 0.7f);

        Title title = Title.title(
                SmallCaps.mm("<#FF1E3C><bold>Genjutsu</bold>"),
                SmallCaps.mm("<gray>Welcome to the Sharingan Dimension"),
                Title.Times.times(Duration.ofMillis(200), Duration.ofMillis(1400), Duration.ofMillis(400))
        );
        caster.showTitle(title);
        target.showTitle(title);
        target.sendMessage(SmallCaps.mm("<#FF2A42><bold>Genjutsu:</bold> <gray>Abilities, Gapples, Buckets & Building disabled. <white>Health Potions ONLY!"));
    }

    private void endGenjutsu(GenjutsuSession session) {
        activeGenjutsuByPlayer.remove(session.casterId);
        activeGenjutsuByPlayer.remove(session.targetId);

        Player caster = Bukkit.getPlayer(session.casterId);
        if (caster != null && caster.isOnline() && caster.getWorld().getName().equals(VoidWorldManager.GENJUTSU_WORLD_NAME)) {
            caster.teleport(session.casterReturn);
            caster.sendActionBar(SmallCaps.mm("<gray>Genjutsu has ended."));
        }
        Player target = Bukkit.getPlayer(session.targetId);
        if (target != null && target.isOnline() && target.getWorld().getName().equals(VoidWorldManager.GENJUTSU_WORLD_NAME)) {
            target.teleport(session.targetReturn);
            target.sendActionBar(SmallCaps.mm("<gray>You escaped the Genjutsu."));
        }
        plugin.getVoidWorldManager().clearArena(session.slot, session.moon);
    }

    // =========================================================================
    // [SHIFT + F] TSUKUYOMI
    // =========================================================================
    public void activateTsukuyomi(Player caster) {
        FileConfiguration cfg = plugin.getConfig();
        if (!caster.hasPermission(cfg.getString("permissions.use", "tsukuyomi.use"))) {
            caster.sendMessage(SmallCaps.mm("<red>You do not have permission to use Tsukuyomi abilities."));
            return;
        }

        long now = System.currentTimeMillis();
        long cdMillis = cfg.getInt("abilities.tsukuyomi.cooldown-seconds", 90) * 1000L;
        long cdEnd = tsukuyomiCooldowns.getOrDefault(caster.getUniqueId(), 0L);
        if (now < cdEnd) {
            long left = (cdEnd - now + 999) / 1000;
            caster.sendActionBar(SmallCaps.mm("<#B80D22>[Shift + F] Tsukuyomi <gray>on cooldown: <white>" + left + "s"));
            return;
        }

        tsukuyomiCooldowns.put(caster.getUniqueId(), now + cdMillis);

        int durationSec = cfg.getInt("abilities.tsukuyomi.duration-seconds", 12);
        int strengthSec = cfg.getInt("abilities.tsukuyomi.strength-seconds", 8);
        int freezeSec = cfg.getInt("abilities.tsukuyomi.freeze-seconds", 4);
        double damageHp = cfg.getDouble("abilities.tsukuyomi.damage-hearts", 3.0) * 2.0;
        int radius = Math.max(5, (int) Math.round(cfg.getDouble("abilities.tsukuyomi.radius", 12.0)));
        int height = Math.max(6, cfg.getInt("abilities.tsukuyomi.dome-height", 12));

        // Grant Strength II for ONLY 8 seconds (configurable)
        caster.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, strengthSec * 20, 1, false, true));

        Location center = caster.getLocation().getBlock().getLocation().add(0.5, 0, 0.5);
        World world = center.getWorld();

        // Build sealed dark red illusion dome with roof & save original blocks
        Map<Location, BlockData> savedBlocks = new LinkedHashMap<>();
        int cx = center.getBlockX();
        int cy = center.getBlockY();
        int cz = center.getBlockZ();

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist > radius + 0.5) continue;

                boolean isWall = dist >= radius - 0.9;
                for (int dy = 0; dy <= height; dy++) {
                    boolean isRoof = (dy == height);
                    if (!isWall && !isRoof) continue;

                    Block b = world.getBlockAt(cx + dx, cy + dy, cz + dz);
                    if (b.getType() == Material.BEDROCK) continue;

                    Location bLoc = b.getLocation();
                    savedBlocks.put(bLoc, b.getBlockData().clone());

                    if (isRoof) {
                        b.setType(((Math.abs(dx) + Math.abs(dz)) % 3 == 0) ? Material.RED_STAINED_GLASS : Material.RED_NETHER_BRICKS, false);
                    } else if (dy % 3 == 0) {
                        b.setType(Material.RED_NETHER_BRICKS, false);
                    } else {
                        b.setType(Material.RED_STAINED_GLASS, false);
                    }
                }
            }
        }

        // Giant Red Moon + Mangekyo Sharingan overhead in the sky
        Location moonLoc = center.clone().add(0, height + 10.0, 0);
        ItemDisplay redMoon = (ItemDisplay) world.spawnEntity(moonLoc, EntityType.ITEM_DISPLAY);
        redMoon.setItemStack(VoidWorldManager.createModelItem("sharingan_moon"));
        redMoon.setBillboard(Display.Billboard.CENTER);
        redMoon.setBrightness(new Display.Brightness(15, 15));
        redMoon.setViewRange(3.0f);
        redMoon.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(18f, 18f, 1f), new AxisAngle4f()));

        Location mangekyoLoc = center.clone().add(0, height + 3.5, 0);
        ItemDisplay mangekyoSky = (ItemDisplay) world.spawnEntity(mangekyoLoc, EntityType.ITEM_DISPLAY);
        mangekyoSky.setItemStack(VoidWorldManager.createModelItem("mangekyo_sharingan"));
        mangekyoSky.setBillboard(Display.Billboard.CENTER);
        mangekyoSky.setBrightness(new Display.Brightness(15, 15));
        mangekyoSky.setViewRange(3.0f);
        mangekyoSky.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(28f, 28f, 1f), new AxisAngle4f()));

        Set<UUID> trappedOpponents = new HashSet<>();
        boolean ignoreCreative = cfg.getBoolean("rules.ignore-creative", false);

        for (Player p : world.getPlayers()) {
            if (p.getUniqueId().equals(caster.getUniqueId())) continue;
            if (ignoreCreative && p.getGameMode() == GameMode.CREATIVE) continue;
            if (p.getLocation().distanceSquared(center) <= (double) radius * radius) {
                trappedOpponents.add(p.getUniqueId());
                if (damageHp > 0) {
                    applyingBonusDamage.add(caster.getUniqueId());
                    try {
                        p.damage(damageHp, caster);
                    } finally {
                        applyingBonusDamage.remove(caster.getUniqueId());
                    }
                }
                p.setFreezeTicks(freezeSec * 20);
                p.showTitle(Title.title(
                        SmallCaps.mm("<#B80D22><bold>Tsukuyomi</bold>"),
                        SmallCaps.mm("<gray>Frozen in the Crimson Illusion! <white>(Gapples & Health Pots allowed)"),
                        Title.Times.times(Duration.ofMillis(200), Duration.ofMillis(1400), Duration.ofMillis(400))
                ));
            }
        }

        caster.showTitle(Title.title(
                SmallCaps.mm("<#FF1E3C><bold>Tsukuyomi</bold>"),
                SmallCaps.mm("<red>Strength II <white>(" + strengthSec + "s)"),
                Title.Times.times(Duration.ofMillis(200), Duration.ofMillis(1200), Duration.ofMillis(400))
        ));
        world.playSound(center, Sound.ENTITY_WITHER_SPAWN, 1.0f, 0.55f);

        activeDomes.add(new TsukuyomiDome(
                caster.getUniqueId(), center, radius, height,
                savedBlocks, trappedOpponents, redMoon, mangekyoSky,
                now, now + freezeSec * 1000L, now + durationSec * 1000L
        ));
    }

    private void endTsukuyomiDome(TsukuyomiDome dome) {
        if (dome.redMoon != null && !dome.redMoon.isDead()) dome.redMoon.remove();
        if (dome.mangekyoSky != null && !dome.mangekyoSky.isDead()) dome.mangekyoSky.remove();
        for (Map.Entry<Location, BlockData> entry : dome.savedBlocks.entrySet()) {
            entry.getKey().getBlock().setBlockData(entry.getValue(), false);
        }
    }

    // =========================================================================
    // PASSIVE: SPEED V (3s) + 10-HIT BONUS DAMAGE (2 HEARTS)
    // =========================================================================
    public void handlePassiveHit(Player attacker, Player victim) {
        if (applyingBonusDamage.contains(attacker.getUniqueId())) return;
        FileConfiguration cfg = plugin.getConfig();
        if (!attacker.hasPermission(cfg.getString("permissions.use", "tsukuyomi.use"))) return;
        if (cfg.getBoolean("rules.ignore-creative", false) && victim.getGameMode() == GameMode.CREATIVE) return;

        int speedLevel = Math.max(1, cfg.getInt("abilities.passive.speed-level", 5));
        int speedDur = Math.max(1, cfg.getInt("abilities.passive.speed-duration-seconds", 3));
        attacker.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, speedDur * 20, speedLevel - 1, false, true));

        int hitsReq = Math.max(1, cfg.getInt("abilities.passive.hits-required", 10));
        int count = passiveHits.getOrDefault(attacker.getUniqueId(), 0) + 1;

        if (count >= hitsReq) {
            passiveHits.put(attacker.getUniqueId(), 0);
            double bonusHp = cfg.getDouble("abilities.passive.bonus-damage-hearts", 2.0) * 2.0;

            applyingBonusDamage.add(attacker.getUniqueId());
            try {
                victim.damage(bonusHp, attacker);
            } finally {
                applyingBonusDamage.remove(attacker.getUniqueId());
            }

            Location vLoc = victim.getLocation().add(0, 1.0, 0);
            victim.getWorld().spawnParticle(Particle.DUST, vLoc, 22, 0.45, 0.5, 0.45, 0, new Particle.DustOptions(Color.fromRGB(235, 15, 35), 1.8f));
            victim.getWorld().playSound(vLoc, Sound.ENTITY_PLAYER_ATTACK_CRIT, 1.2f, 0.7f);
            attacker.sendActionBar(SmallCaps.mm("<#FFAA00><bold>Crimson Blur!</bold> <red>+" + (bonusHp / 2.0) + "❤ Bonus Damage"));
        } else {
            passiveHits.put(attacker.getUniqueId(), count);
            attacker.sendActionBar(SmallCaps.mm("<#FF4455>Crimson Blur <gray>(" + count + "/" + hitsReq + ")"));
        }
    }

    // =========================================================================
    // CHECKS & HELPERS
    // =========================================================================
    private Player findTarget(Player caster, double radius) {
        Location eye = caster.getEyeLocation();
        Vector dir = eye.getDirection();
        boolean ignoreCreative = plugin.getConfig().getBoolean("rules.ignore-creative", false);

        RayTraceResult ray = caster.getWorld().rayTraceEntities(
                eye, dir, radius, 1.4,
                e -> e instanceof Player p
                        && !p.getUniqueId().equals(caster.getUniqueId())
                        && (!ignoreCreative || p.getGameMode() != GameMode.CREATIVE)
        );
        if (ray != null && ray.getHitEntity() instanceof Player hit) {
            return hit;
        }

        Player nearest = null;
        double bestSq = radius * radius;
        for (Player p : caster.getWorld().getPlayers()) {
            if (p.getUniqueId().equals(caster.getUniqueId())) continue;
            if (ignoreCreative && p.getGameMode() == GameMode.CREATIVE) continue;
            double dSq = p.getLocation().distanceSquared(caster.getLocation());
            if (dSq <= bestSq) {
                bestSq = dSq;
                nearest = p;
            }
        }
        return nearest;
    }

    public boolean isInGenjutsu(UUID uuid) {
        return activeGenjutsuByPlayer.containsKey(uuid);
    }

    public boolean isGenjutsuOpponent(UUID uuid) {
        GenjutsuSession session = activeGenjutsuByPlayer.get(uuid);
        return session != null && session.targetId.equals(uuid);
    }

    public boolean isFrozenByTsukuyomi(UUID uuid) {
        long now = System.currentTimeMillis();
        for (TsukuyomiDome dome : activeDomes) {
            if (now < dome.freezeEndTime && dome.trappedOpponents.contains(uuid)) {
                return true;
            }
        }
        return false;
    }

    public boolean canMoveInDome(Player player, Location to) {
        UUID id = player.getUniqueId();
        for (TsukuyomiDome dome : activeDomes) {
            if (!dome.center.getWorld().equals(to.getWorld())) continue;
            double dx = to.getX() - dome.center.getX();
            double dz = to.getZ() - dome.center.getZ();
            double horizDist = Math.hypot(dx, dz);
            boolean insideHoriz = horizDist <= dome.radius - 0.35
                    && to.getY() >= dome.center.getY() - 1.0
                    && to.getY() <= dome.center.getY() + dome.height - 0.5;

            if (dome.trappedOpponents.contains(id)) {
                if (!insideHoriz) return false;
            } else if (!dome.casterId.equals(id)) {
                boolean wasInside = Math.hypot(player.getLocation().getX() - dome.center.getX(),
                        player.getLocation().getZ() - dome.center.getZ()) <= dome.radius;
                if (!wasInside && horizDist <= dome.radius + 0.6
                        && to.getY() >= dome.center.getY() - 1.0
                        && to.getY() <= dome.center.getY() + dome.height + 0.5) {
                    return false;
                }
            }
        }
        return true;
    }

    public boolean isDomeBlock(Block block) {
        Location loc = block.getLocation();
        for (TsukuyomiDome dome : activeDomes) {
            if (dome.savedBlocks.containsKey(loc)) return true;
        }
        return false;
    }

    public boolean isHealthPotion(ItemStack item) {
        if (item == null) return false;
        Material type = item.getType();
        if (type != Material.POTION && type != Material.SPLASH_POTION && type != Material.LINGERING_POTION) {
            return false;
        }
        if (!(item.getItemMeta() instanceof PotionMeta meta)) return false;

        PotionType base = meta.getBasePotionType();
        boolean isBaseHeal = (base == PotionType.HEALING || base == PotionType.STRONG_HEALING);
        if (base != null && !isBaseHeal && base != PotionType.WATER) {
            return false;
        }
        if (meta.hasCustomEffects()) {
            for (PotionEffect eff : meta.getCustomEffects()) {
                if (!eff.getType().equals(PotionEffectType.INSTANT_HEALTH)) {
                    return false;
                }
            }
            return true;
        }
        return isBaseHeal;
    }

    public void handlePlayerExit(UUID uuid) {
        passiveHits.remove(uuid);
        GenjutsuSession session = activeGenjutsuByPlayer.get(uuid);
        if (session != null) {
            activeGenjutsuSessions.remove(session);
            endGenjutsu(session);
        }
    }

    public void shutdown() {
        for (GenjutsuSession session : new ArrayList<>(activeGenjutsuSessions)) {
            endGenjutsu(session);
        }
        activeGenjutsuSessions.clear();
        activeGenjutsuByPlayer.clear();

        for (TsukuyomiDome dome : activeDomes) {
            endTsukuyomiDome(dome);
        }
        activeDomes.clear();
    }

    private static final class GenjutsuSession {
        final int slot;
        final UUID casterId;
        final UUID targetId;
        final Location casterReturn;
        final Location targetReturn;
        final ItemDisplay moon;
        final long startTime;
        final long endTime;

        GenjutsuSession(int slot, UUID casterId, UUID targetId, Location casterReturn, Location targetReturn,
                        ItemDisplay moon, long startTime, long endTime) {
            this.slot = slot;
            this.casterId = casterId;
            this.targetId = targetId;
            this.casterReturn = casterReturn;
            this.targetReturn = targetReturn;
            this.moon = moon;
            this.startTime = startTime;
            this.endTime = endTime;
        }
    }

    private static final class TsukuyomiDome {
        final UUID casterId;
        final Location center;
        final int radius;
        final int height;
        final Map<Location, BlockData> savedBlocks;
        final Set<UUID> trappedOpponents;
        final ItemDisplay redMoon;
        final ItemDisplay mangekyoSky;
        final long startTime;
        final long freezeEndTime;
        final long endTime;

        TsukuyomiDome(UUID casterId, Location center, int radius, int height, Map<Location, BlockData> savedBlocks,
                      Set<UUID> trappedOpponents, ItemDisplay redMoon, ItemDisplay mangekyoSky,
                      long startTime, long freezeEndTime, long endTime) {
            this.casterId = casterId;
            this.center = center;
            this.radius = radius;
            this.height = height;
            this.savedBlocks = savedBlocks;
            this.trappedOpponents = trappedOpponents;
            this.redMoon = redMoon;
            this.mangekyoSky = mangekyoSky;
            this.startTime = startTime;
            this.freezeEndTime = freezeEndTime;
            this.endTime = endTime;
        }
    }
}
