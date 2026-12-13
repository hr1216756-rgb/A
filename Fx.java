package com.exterleo.breathe;

import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.core.Direction;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Efek Breathe memakai particle asli addon (leo_br:*). */
public final class Fx {
    private Fx() {}

    private static void spawn(ClientLevel level, String name, double x, double y, double z, double vx, double vy, double vz) {
        SimpleParticleType t = Breathe.particle(name);
        if (t != null) level.addParticle(t, x, y, z, vx, vy, vz);
    }

    public static void tick(ClientLevel level, LocalPlayer p) {
        if (Env.underwater) return;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        BlockPos o = p.blockPosition();
        long t = level.getGameTime();
        leaves(level, r, o);
        if (Env.snowstorm && Env.outdoors) snow(level, r, p);
        if (Env.sandstorm && Env.outdoors) sand(level, r, p, t);
        if (t % 3 == 0) foam(level, r, t);
        if (Env.raining && Env.outdoors && !Env.cold) rain(level, r, p);
        if (Env.outdoors && Env.bright && !Env.raining) sun(level, r, p, t);
        if (Env.outdoors && !Env.bright && !Env.raining) {
            aurora(level, r, p, t);
            meteor(level, r, p);
            fireflies(level, r, p);
        }
        if (Env.outdoors && Env.bright && !Env.raining) {
            butterflies(level, r, p);
            birds(level, r, p);
            if (!Env.shore.isEmpty()) dragonflies(level, r);
        }
        footprints(level, p);
        if (t % 20 == 0) portals(level, p);
        if (Env.raining && t % 5 == 0) glass(level, r, p);
    }

    private static void leaves(ClientLevel level, ThreadLocalRandom r, BlockPos o) {
        int tries = Env.raining ? 6 : 3;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0; i < tries; i++) {
            if (r.nextDouble() > Env.windPower * 6.0) continue;
            m.set(o.getX() + r.nextInt(-14, 15), o.getY() + r.nextInt(-4, 10), o.getZ() + r.nextInt(-14, 15));
            BlockState s = level.getBlockState(m);
            if (!s.is(BlockTags.LEAVES)) continue;
            if (!level.getBlockState(m.below()).isAir()) continue;
            spawn(level, "wind_leaf", m.getX() + r.nextDouble(), m.getY() - 0.05, m.getZ() + r.nextDouble(),
                Env.windX * Env.windPower * 2.0, -0.01, Env.windZ * Env.windPower * 2.0);
        }
    }

    private static void snow(ClientLevel level, ThreadLocalRandom r, LocalPlayer p) {
        int n = Env.thundering ? 18 : 10;
        for (int i = 0; i < n; i++) {
            double x = p.getX() + r.nextDouble(-16, 16);
            double y = p.getY() + r.nextDouble(0, 9);
            double z = p.getZ() + r.nextDouble(-16, 16);
            String name = r.nextInt(4) == 0 ? "wind_storm_streak" : "wind_storm_flake";
            spawn(level, name, x, y, z, Env.windX * 0.35, -0.08, Env.windZ * 0.35);
        }
    }

    private static void sand(ClientLevel level, ThreadLocalRandom r, LocalPlayer p, long t) {
        double ramp = 0.6 + 0.4 * Math.sin(t * 0.01);
        int n = (int) (16 * ramp);
        for (int i = 0; i < n; i++) {
            double x = p.getX() - Env.windX * 14 + r.nextDouble(-10, 10);
            double y = p.getY() + r.nextDouble(-1, 5);
            double z = p.getZ() - Env.windZ * 14 + r.nextDouble(-10, 10);
            spawn(level, "wind_sand_grains", x, y, z, Env.windX * 0.5, 0.0, Env.windZ * 0.5);
            if (i % 4 == 0) spawn(level, "wind_dust_haze", x, y, z, Env.windX * 0.3, 0.0, Env.windZ * 0.3);
        }
    }

    private static void foam(ClientLevel level, ThreadLocalRandom r, long t) {
        for (int[] s : Env.shore) {
            double phase = Math.sin(t * 0.08 + (s[0] + s[2]) * 0.15);
            if (phase < 0.55) continue;
            double x = s[0] + 0.5 + s[3] * 0.4 + r.nextDouble(-0.25, 0.25);
            double y = s[1] + 0.9;
            double z = s[2] + 0.5 + s[4] * 0.4 + r.nextDouble(-0.25, 0.25);
            spawn(level, r.nextBoolean() ? "waves_foam_line" : "waves_foam_seg", x, y, z, s[3] * 0.03, 0.0, s[4] * 0.03);
            if (phase > 0.9) spawn(level, "waves_spray", x, y, z, s[3] * 0.04, 0.12, s[4] * 0.04);
        }
    }

    private static void rain(ClientLevel level, ThreadLocalRandom r, LocalPlayer p) {
        for (int i = 0; i < 8; i++) {
            int x = (int) Math.floor(p.getX()) + r.nextInt(-14, 15);
            int z = (int) Math.floor(p.getZ()) + r.nextInt(-14, 15);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            if (Math.abs(y - p.getY()) > 12) continue;
            spawn(level, "rain_splash", x + r.nextDouble(), y + 0.05, z + r.nextDouble(), 0.0, 0.0, 0.0);
        }
    }

    /** Arah matahari diperkirakan dari waktu dunia (asumsi jam standar). */
    private static void sun(ClientLevel level, ThreadLocalRandom r, LocalPlayer p, long t) {
        double th = 2 * Math.PI * ((t % 24000L) / 24000.0);
        double dx = Math.cos(th), dy = Math.sin(th);
        if (dy < 0.08) return;
        if (t % 8 == 0) spawn(level, "sounds_sun_glare", p.getX() + dx * 26, p.getY() + dy * 26, p.getZ(), 0.0, 0.0, 0.0);
        if (t % 6 == 0) {
            for (int i = 0; i < 2; i++) {
                spawn(level, "sounds_sun_ray", p.getX() + r.nextDouble(-12, 12), p.getY() + r.nextDouble(2, 10),
                    p.getZ() + r.nextDouble(-12, 12), -dx * 0.01, -dy * 0.01, 0.0);
            }
        }
    }

    /** Tirai aurora: malam hari, kira-kira separuh malam (acak per hari), mengikuti jadwal addon asli. */
    private static void aurora(ClientLevel level, ThreadLocalRandom r, LocalPlayer p, long t) {
        long day = t / 24000L;
        if (Math.floorMod(Long.hashCode(day * 2654435761L), 2) != 0) return;
        if (t % 25 != 0) return;
        for (int i = 0; i < 3; i++) {
            double a = r.nextDouble(0, Math.PI * 2);
            spawn(level, "sky_aurora", p.getX() + Math.cos(a) * 20, p.getY() + 18 + r.nextDouble(0, 8),
                p.getZ() + Math.sin(a) * 20, Math.cos(a + 1.57) * 0.01, 0.0, Math.sin(a + 1.57) * 0.01);
        }
    }

    // ---------- jejak kaki ----------
    private static double lastX = Double.NaN, lastZ = Double.NaN;
    private static boolean leftFoot = true;

    private static boolean softGround(BlockState s) {
        return s.is(BlockTags.SAND) || s.is(Blocks.DIRT) || s.is(Blocks.COARSE_DIRT) || s.is(Blocks.GRAVEL)
            || s.is(Blocks.CLAY) || s.is(Blocks.MUD) || s.is(Blocks.DIRT_PATH) || s.is(Blocks.FARMLAND);
    }

    private static void footprints(ClientLevel level, LocalPlayer p) {
        double x = p.getX(), z = p.getZ();
        if (Double.isNaN(lastX)) { lastX = x; lastZ = z; return; }
        double dx = x - lastX, dz = z - lastZ;
        double d = Math.sqrt(dx * dx + dz * dz);
        if (d > 6) { lastX = x; lastZ = z; return; }
        if (d < 0.85 || !p.onGround() || Env.underwater) return;
        BlockPos below = p.blockPosition().below();
        BlockState s = level.getBlockState(below);
        lastX = x; lastZ = z;
        if (!softGround(s)) return;
        double nx = dx / d, nz = dz / d;
        double side = leftFoot ? 0.13 : -0.13;
        leftFoot = !leftFoot;
        float yaw = (float) Math.atan2(-nx, -nz);
        spawn(level, leftFoot ? "waves_footprint" : "waves_footprint_r",
            x + nz * side, below.getY() + 1.02, z - nx * side, yaw, 0.0, 0.0);
    }

    // ---------- makhluk ----------
    private static void butterflies(ClientLevel level, ThreadLocalRandom r, LocalPlayer p) {
        if (r.nextInt(40) != 0) return;
        int x = (int) Math.floor(p.getX()) + r.nextInt(-12, 13);
        int z = (int) Math.floor(p.getZ()) + r.nextInt(-12, 13);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        if (Math.abs(y - p.getY()) > 8) return;
        if (!level.getBlockState(new BlockPos(x, y - 1, z)).is(Blocks.GRASS_BLOCK)) return;
        String[] kinds = { "sounds_butterfly", "sounds_butterfly_1", "sounds_butterfly_2" };
        spawn(level, kinds[r.nextInt(3)], x + 0.5, y + 1.0 + r.nextDouble(0, 1), z + 0.5,
            r.nextDouble(-0.02, 0.02), 0.0, r.nextDouble(-0.02, 0.02));
    }

    private static void birds(ClientLevel level, ThreadLocalRandom r, LocalPlayer p) {
        if (r.nextInt(120) != 0) return;
        double a = r.nextDouble(0, Math.PI * 2);
        double h = r.nextDouble(0, Math.PI * 2);
        spawn(level, r.nextBoolean() ? "sounds_far_bird" : "sounds_bird",
            p.getX() + Math.cos(a) * 22, p.getY() + 14 + r.nextDouble(0, 8), p.getZ() + Math.sin(a) * 22,
            Math.cos(h) * 0.18, 0.0, Math.sin(h) * 0.18);
    }

    private static void fireflies(ClientLevel level, ThreadLocalRandom r, LocalPlayer p) {
        if (!(Env.forest || Env.swamp || Env.jungle) || r.nextInt(6) != 0) return;
        spawn(level, "sounds_firefly", p.getX() + r.nextDouble(-10, 10), p.getY() + r.nextDouble(0, 3),
            p.getZ() + r.nextDouble(-10, 10), 0.0, 0.0, 0.0);
    }

    private static void dragonflies(ClientLevel level, ThreadLocalRandom r) {
        if (r.nextInt(50) != 0) return;
        int[] s = Env.shore.get(r.nextInt(Env.shore.size()));
        spawn(level, "water_dragonfly", s[0] + 0.5, s[1] + 1.2 + r.nextDouble(0, 0.8), s[2] + 0.5,
            r.nextDouble(-0.03, 0.03), 0.0, r.nextDouble(-0.03, 0.03));
    }

    private static void meteor(ClientLevel level, ThreadLocalRandom r, LocalPlayer p) {
        if (r.nextInt(900) != 0) return;
        double a = r.nextDouble(0, Math.PI * 2);
        spawn(level, "sky_meteor", p.getX() + Math.cos(a) * 20, p.getY() + 20, p.getZ() + Math.sin(a) * 20,
            Math.cos(a + 1.2) * 0.6, -0.3, Math.sin(a + 1.2) * 0.6);
    }

    // ---------- portal berputar ----------
    private static void portals(ClientLevel level, LocalPlayer p) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        Set<Long> done = new HashSet<>();
        BlockPos o = p.blockPosition();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 80; i++) {
            m.set(o.getX() + r.nextInt(-14, 15), o.getY() + r.nextInt(-6, 9), o.getZ() + r.nextInt(-14, 15));
            BlockState s = level.getBlockState(m);
            if (!s.is(Blocks.NETHER_PORTAL)) continue;
            boolean axisX = s.getValue(BlockStateProperties.HORIZONTAL_AXIS) == Direction.Axis.X;
            int bx = m.getX(), by = m.getY(), bz = m.getZ();
            int dx = axisX ? 1 : 0, dz = axisX ? 0 : 1;
            int y0 = by, y1 = by;
            BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
            while (level.getBlockState(q.set(bx, y0 - 1, bz)).is(Blocks.NETHER_PORTAL)) y0--;
            while (level.getBlockState(q.set(bx, y1 + 1, bz)).is(Blocks.NETHER_PORTAL)) y1++;
            int a0 = 0, a1 = 0;
            while (level.getBlockState(q.set(bx + dx * (a0 - 1), by, bz + dz * (a0 - 1))).is(Blocks.NETHER_PORTAL)) a0--;
            while (level.getBlockState(q.set(bx + dx * (a1 + 1), by, bz + dz * (a1 + 1))).is(Blocks.NETHER_PORTAL)) a1++;
            long key = (((long) (bx + dx * a0)) * 31 + (y0)) * 31 + (bz + dz * a0);
            if (!done.add(key)) continue;
            int w = a1 - a0 + 1, h = y1 - y0 + 1;
            double cx = bx + dx * (a0 + a1) / 2.0 + 0.5;
            double cz = bz + dz * (a0 + a1) / 2.0 + 0.5;
            double cy = (y0 + y1) / 2.0 + 0.5;
            float yaw = axisX ? 0f : 1.5707964f;
            spawn(level, "portals_swirl", cx, cy, cz, yaw, Math.max(w, h) / 2.0 + 0.2, 0.0);
        }
    }

    // ---------- hujan di kaca ----------
    private static void glass(ClientLevel level, ThreadLocalRandom r, LocalPlayer p) {
        BlockPos o = p.blockPosition();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos a = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos b = new BlockPos.MutableBlockPos();
        int[][] dirs = { {1, 0}, {0, 1} };
        for (int i = 0; i < 24; i++) {
            m.set(o.getX() + r.nextInt(-8, 9), o.getY() + r.nextInt(-2, 5), o.getZ() + r.nextInt(-8, 9));
            BlockState s = level.getBlockState(m);
            String path = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
            boolean pane = path.endsWith("glass_pane");
            if (!pane && !path.endsWith("glass")) continue;
            for (int[] d : dirs) {
                for (int sg = -1; sg <= 1; sg += 2) {
                    a.set(m.getX() + d[0] * sg, m.getY(), m.getZ() + d[1] * sg);
                    b.set(m.getX() - d[0] * sg, m.getY(), m.getZ() - d[1] * sg);
                    if (!level.getBlockState(a).isAir() || !level.getBlockState(b).isAir()) continue;
                    if (!level.canSeeSky(a) || level.canSeeSky(b)) continue;
                    double off = pane ? 0.07 : 0.52;
                    float yaw = d[0] != 0 ? 1.5707964f : 0f;
                    spawn(level, "rain_glass_streak", m.getX() + 0.5 + d[0] * sg * off, m.getY() + r.nextDouble(0.2, 0.9),
                        m.getZ() + 0.5 + d[1] * sg * off, yaw, 0.0, 0.0);
                    return;
                }
            }
        }
    }
}
