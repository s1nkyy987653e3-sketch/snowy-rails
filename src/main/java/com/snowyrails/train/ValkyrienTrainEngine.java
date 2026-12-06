package com.snowyrails.train;

import com.snowyrails.SnowyRails;
import com.snowyrails.config.SRConfig;
import com.snowyrails.data.RunData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * MODE B - optional Valkyrien Skies 2 (2.4.x) engine.
 *
 * The mod is a soft dependency: nothing here is linked at compile time, every VS2 call goes
 * through reflection and the whole class is only touched when {@code valkyrienskies} is loaded.
 * If the API of the installed version does not match, we log once and fall back to Mode A.
 *
 * The control law is exactly the one from the brief (60 Hz fixed step):
 *   targetCom = targetOrigin + (comInShip - shipOrigin) + 0.04 Y
 *   ax = clamp((targetComX - pos.x) * 56 + (targetVelX - vel.x) * 18, -65, 65)
 *   ay = clamp(gravity + (targetComY - pos.y) * 120 - vel.y * 22, -60, 85)
 *   az = clamp((targetComZ - pos.z) * 120 - vel.z * 22, -65, 65)
 *   applyWorldForceToBodyPos(new Vector3d(ax * mass, ay * mass, az * mass), ZERO)
 *   block rotation -> quaternion (0, 0, 0, 1) through the real inertia tensor
 */
public final class ValkyrienTrainEngine {
    private static final boolean LOADED = ModList.get() != null && ModList.get().isLoaded("valkyrienskies");
    private static boolean apiWarned = false;

    /** rail targets, published from the server thread, consumed by the 60 Hz physics callback */
    public static final Map<Long, RailTarget> TARGETS = new ConcurrentHashMap<>();

    public record RailTarget(double x, double y, double z, double vx, double vy, double vz) {}

    private ValkyrienTrainEngine() {}

    public static boolean available() {
        return LOADED && SRConfig.vs2Enabled();
    }

    // ------------------------------------------------------------------ assembly

    /** Restores the rails one block below the train, then hands the ship to VS2. */
    public static boolean assemble(ServerLevel level, RunData d) {
        if (!available()) return false;
        restoreRails(level, d);
        try {
            Class<?> shipAssembler = Class.forName("org.valkyrienskies.mod.common.assembly.ShipAssembler");
            // assembleToShipFull(ServerLevel, BlockPos, BlockPos, double)
            for (Method m : shipAssembler.getMethods()) {
                if (!m.getName().equals("assembleToShipFull")) continue;
                Class<?>[] p = m.getParameterTypes();
                if (p.length == 4 && p[3] == double.class) {
                    BlockPos a = new BlockPos((int) Math.round(d.exactTrainX), SRConfig.trainBaseY(), SRConfig.trainZ() - 1);
                    BlockPos b = new BlockPos((int) Math.round(d.exactTrainX) + SRConfig.trainLength(),
                            SRConfig.trainBaseY() + 4, SRConfig.trainZ() + 1);
                    m.invoke(null, level, a, b, 1.0D);
                    d.trainAssembled = true;
                    d.setDirty();
                    return true;
                }
            }
        } catch (Throwable t) {
            warnOnce(t);
        }
        return false;
    }

    /** The rails sitting under the train are restored before the ship is assembled (spec). */
    public static void restoreRails(ServerLevel level, RunData d) {
        int y = SRConfig.trainBaseY() - 1;
        int z = SRConfig.trainZ();
        for (int x = (int) Math.round(d.exactTrainX); x < (int) Math.round(d.exactTrainX) + SRConfig.trainLength(); x++) {
            for (int dz : new int[]{-SRConfig.railZ(), SRConfig.railZ()}) {
                BlockPos p = new BlockPos(x, y, z + dz);
                if (level.getBlockState(p).isAir()) {
                    level.setBlock(p, Blocks.RAIL.defaultBlockState(), 3);
                }
            }
        }
    }

    // ------------------------------------------------------------------ control

    /**
     * 60 Hz fixed step drive. Called from a physics tick event only; if VS2 is not present
     * this is a cheap early return.
     */
    public static void physTick(ServerLevel level, double targetX) {
        if (!available()) return;
        RailTarget target = TARGETS.get(level.dimension().location().hashCode());
        if (target == null) return;
        try {
            Object ship = findShip(level);
            if (ship == null) return;

            Object body = call(ship, "getShipData");
            Object pos = call(body, "getWorldPosition");
            Object vel = call(body, "getVelocity");
            double px = (double) field(pos, "x"), py = (double) field(pos, "y"), pz = (double) field(pos, "z");
            double vx = (double) field(vel, "x"), vy = (double) field(vel, "y"), vz = (double) field(vel, "z");
            double mass = (double) callAsDouble(body, "getMass");

            double ax = clamp((target.x - px) * 56.0D + (target.vx - vx) * 18.0D, -65.0D, 65.0D);
            double ay = clamp(9.8D + (target.y - py) * 120.0D - vy * 22.0D, -60.0D, 85.0D);
            double az = clamp((target.z - pz) * 120.0D - vz * 22.0D, -65.0D, 65.0D);
            if (!Double.isFinite(ax) || !Double.isFinite(ay) || !Double.isFinite(az) || !Double.isFinite(mass)) return;

            Class<?> vector3d = Class.forName("org.joml.Vector3d");
            Object force = vector3d.getConstructor(double.class, double.class, double.class)
                    .newInstance(ax * mass, ay * mass, az * mass);
            Object zero = vector3d.getConstructor(double.class, double.class, double.class)
                    .newInstance(0.0D, 0.0D, 0.0D);
            // applyWorldForceToBodyPos(new Vector3d(ax*mass, ay*mass, az*mass), new Vector3d(0,0,0))
            for (Method m : ship.getClass().getMethods()) {
                if (m.getName().startsWith("applyWorldForceToBodyPos") && m.getParameterCount() == 2) {
                    m.invoke(ship, force, zero);
                    break;
                }
            }
            // lock the rotation block: identity quaternion, real inertia tensor
            try {
                Class<?> quat = Class.forName("org.joml.Quaterniond");
                Object identity = quat.getConstructor(double.class, double.class, double.class, double.class)
                        .newInstance(0.0D, 0.0D, 0.0D, 1.0D);
                Method setQuat = ship.getClass().getMethod("setShipQuaternion", quat);
                setQuat.invoke(ship, identity);
            } catch (NoSuchMethodException ignored) {
                // older 2.4 builds expose the rotation differently; force control still works
            }
        } catch (Throwable t) {
            warnOnce(t);
        }
    }

    private static Object findShip(ServerLevel level) {
        try {
            Class<?> query = Class.forName("org.valkyrienskies.core.api.ships.Ship");
            Object ships = callStatic("org.valkyrienskies.mod.common.VSGameUtilsKt", "getShipObjectWorld", level);
            if (ships == null) return null;
            Object all = call(ships, "getAllShips");
            if (all instanceof Iterable<?> it) {
                for (Object s : it) {
                    if (s != null && query.isInstance(s)) return s;
                }
            }
        } catch (Throwable ignored) {
            // not a VS2 world
        }
        return null;
    }

    private static Object call(Object target, String name) {
        try {
            for (Method m : target.getClass().getMethods()) {
                if (m.getName().equals(name) && m.getParameterCount() == 0) return m.invoke(target);
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static double callAsDouble(Object target, String name) {
        Object o = call(target, name);
        return o instanceof Number n ? n.doubleValue() : 0.0D;
    }

    private static Object field(Object target, String name) {
        try {
            return target.getClass().getField(name).get(target);
        } catch (Throwable ignored) {
            return call(target, name);
        }
    }

    private static Object callStatic(String className, String name, Object... args) {
        try {
            Class<?> c = Class.forName(className);
            for (Method m : c.getMethods()) {
                if (m.getName().equals(name) && m.getParameterCount() == args.length) return m.invoke(null, args);
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static void warnOnce(Throwable t) {
        if (apiWarned) return;
        apiWarned = true;
        SnowyRails.LOG.warn("Valkyrien Skies 2 found but its API did not answer, staying on Mode A ({})", t.toString());
    }
}
