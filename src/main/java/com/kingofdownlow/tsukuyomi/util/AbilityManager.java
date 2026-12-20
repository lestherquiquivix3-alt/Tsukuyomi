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
    private final Set<UUID> applyingPassiveDamage = new HashSet<>();

    private final Map<UUID, GenjutsuSession> activeGenjutsuByPlayer = new HashMap<>();
    private final List<GenjutsuSession> activeGenjutsuSessions = new ArrayList<>();
    private final List<TsukuyomiDome> activeDomes = new ArrayList<>();

    public AbilityManager(TsukuyomiPlugin plugin) {
        this.plugin = plugin;
    }

    public void tick() {
        long now = System.currentTimeMillis();

        // 1. Red Aura around Tsukuyomi holders
        if (plugin.getConfig().getBoolean("weapon.aura-particles", true)) {
            Particle.DustOptions deepRed = new Particle.DustOptions(Color.fromRGB(190, 10, 28), 1.35f);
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
                endGenjutsu(session, false);
                gIt.remove();
                continue;
            }
            // Rotate Sharingan moon slowly & spawn crimson night spores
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
                        new Vector3f(30f, 30f, 1f),
                        new AxisAngle4f(0f, 0f, 0f, 1f)
                ));
            }
            if (dome.redMoon != null && !dome.redMoon.isDead()) {
                dome.redMoon.setTransformation(new Transformation(
                        new Vector3f(0f, 0f, 0f),
                        new AxisAngle4f(-spin * 0.5f, 0f, 0f, 1f),
                        new Vector3f(20f, 20f, 1f),
                        new AxisAngle4f(0f, 0f, 0f, 1f)
                ));
            }

            Particle.DustOptions domeDust = new Particle.DustOptions(Color.fromRGB(160, 0, 20), 1.8f);
            dome.center.getWorld().spawnParticle(Particle.DUST, dome.center.clone().add(0, 2.5, 0), 10, dome.radius * 0.6, 2.5, dome.radius * 0.6, 0, domeDust);
        }
    }

    // =========================================================================
    // [F] GENJUTSU
    // =========================================================================
    public void activateGenjutsu(Player caster) {
        FileConfiguration cfg = plugin.getConfig();
        String usePerm = cfg.getString("permissions.use", "tsukuyomi.use");
        if (!caster.hasPermission(usePerm)) {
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
            applyingPassiveDamage.add(caster.getUniqueId());
            try {
                target.damage(damageHp, caster);
            } finally {
                applyingPassiveDamage.remove(caster.getUniqueId());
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
        target.sendMessage(SmallCaps
