package com.kingofdownlow.tsukuyomi.world;

import org.bukkit.*;
import org.bukkit.entity.Display;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.Random;

public final class VoidWorldManager {

    public static final String GENJUTSU_WORLD_NAME = "tsukuyomi_genjutsu";
    private static final int ARENA_Y = 64;
    private static final int ARENA_RADIUS = 15;
    private static final int WALL_HEIGHT = 12;

    private World genjutsuWorld;
    private int nextSlot = 0;

    public World getOrCreateGenjutsuWorld() {
        if (genjutsuWorld != null) return genjutsuWorld;

        World existing = Bukkit.getWorld(GENJUTSU_WORLD_NAME);
        if (existing != null) {
            configureWorld(existing);
            this.genjutsuWorld = existing;
            return existing;
        }

        WorldCreator creator = new WorldCreator(GENJUTSU_WORLD_NAME)
                .environment(World.Environment.NETHER)
                .generateStructures(false)
                .generator(new EmptyVoidGenerator());

        World created = creator.createWorld();
        if (created != null) {
            configureWorld(created);
        }
        this.genjutsuWorld = created;
        return created;
    }

    private void configureWorld(World w) {
        w.setTime(18000L);
        w.setGameRule(GameRules.ADVANCE_TIME, false);
        w.setGameRule(GameRules.ADVANCE_WEATHER, false);
        w.setGameRule(GameRules.SPAWN_MOBS, false);
        w.setGameRule(GameRules.MOB_GRIEFING, false);
        w.setGameRule(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, 0);
        w.setPVP(true);
    }

    public int allocateSlot() {
        return nextSlot++;
    }

    public Location getSlotCenter(int slot) {
        return new Location(getOrCreateGenjutsuWorld(), slot * 500.0 + 0.5, ARENA_Y + 1.0, 0.5);
    }

    public ItemDisplay buildArenaAndMoon(int slot) {
        World world = getOrCreateGenjutsuWorld();
        int cx = slot * 500;
        int cz = 0;

        for (int dx = -ARENA_RADIUS; dx <= ARENA_RADIUS; dx++) {
            for (int dz = -ARENA_RADIUS; dz <= ARENA_RADIUS; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist <= ARENA_RADIUS + 0.5) {
                    Material floorMat;
                    if (dist >= ARENA_RADIUS - 0.8) {
                        floorMat = Material.RED_NETHER_BRICKS;
                    } else if ((Math.abs(dx) + Math.abs(dz)) % 5 == 0) {
                        floorMat = Material.CRYING_OBSIDIAN;
                    } else if (dist <= 3.5) {
                        floorMat = Material.RED_CONCRETE;
                    } else {
                        floorMat = Material.BLACKSTONE;
                    }
                    world.getBlockAt(cx + dx, ARENA_Y, cz + dz).setType(floorMat, false);

                    // Invisible barrier walls & roof so players see the blood-red sky & Sharingan Moon clearly
                    if (dist >= ARENA_RADIUS - 0.8) {
                        for (int y = 1; y <= WALL_HEIGHT; y++) {
                            Material wallMat = (y <= 2) ? Material.RED_STAINED_GLASS : Material.BARRIER;
                            world.getBlockAt(cx + dx, ARENA_Y + y, cz + dz).setType(wallMat, false);
                        }
                    } else {
                        for (int y = 1; y < WALL_HEIGHT; y++) {
                            world.getBlockAt(cx + dx, ARENA_Y + y, cz + dz).setType(Material.AIR, false);
                        }
                        world.getBlockAt(cx + dx, ARENA_Y + WALL_HEIGHT, cz + dz).setType(Material.BARRIER, false);
                    }
                }
            }
        }

        // Giant Red Sharingan Moon overhead in the crimson night sky
        Location moonLoc = new Location(world, cx + 0.5, ARENA_Y + 34.0, cz - 14.0);
        ItemDisplay moon = (ItemDisplay) world.spawnEntity(moonLoc, EntityType.ITEM_DISPLAY);
        moon.setItemStack(createModelItem("sharingan_moon"));
        moon.setBillboard(Display.Billboard.CENTER);
        moon.setBrightness(new Display.Brightness(15, 15));
        moon.setViewRange(3.0f);
        moon.setTransformation(new Transformation(
                new Vector3f(0f, 0f, 0f),
                new AxisAngle4f(0f, 0f, 0f, 1f),
                new Vector3f(26f, 26f, 1f),
                new AxisAngle4f(0f, 0f, 0f, 1f)
        ));
        return moon;
    }

    public void clearArena(int slot, ItemDisplay moon) {
        if (moon != null && !moon.isDead()) {
            moon.remove();
        }
        World world = getOrCreateGenjutsuWorld();
        if (world == null) return;
        int cx = slot * 500;
        int cz = 0;
        for (int dx = -ARENA_RADIUS; dx <= ARENA_RADIUS; dx++) {
            for (int dz = -ARENA_RADIUS; dz <= ARENA_RADIUS; dz++) {
                if (Math.hypot(dx, dz) <= ARENA_RADIUS + 0.5) {
                    for (int y = 0; y <= WALL_HEIGHT; y++) {
                        world.getBlockAt(cx + dx, ARENA_Y + y, cz + dz).setType(Material.AIR, false);
                    }
                }
            }
        }
    }

    public static ItemStack createModelItem(String modelName) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setItemModel(new NamespacedKey("tsukuyomi", modelName));
            item.setItemMeta(meta);
        }
        return item;
    }

    private static final class EmptyVoidGenerator extends ChunkGenerator {
        @Override
        public void generateNoise(org.bukkit.generator.WorldInfo worldInfo, Random random, int chunkX, int chunkZ, ChunkData chunkData) {
            // Void world
        }
    }
}
