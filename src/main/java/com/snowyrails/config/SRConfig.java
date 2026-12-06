package com.snowyrails.config;

import net.minecraftforge.common.ForgeConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

/**
 * Every tunable number of the mod. Values are read through the static helpers so a
 * {@code /reload} or a config edit is picked up by the running world.
 *
 * SERVER = gameplay balance, CLIENT = pure visuals (vignette strength, camera shake).
 */
public final class SRConfig {

    public static final ForgeConfigSpec SERVER_SPEC;
    public static final Server SERVER;
    public static final ForgeConfigSpec CLIENT_SPEC;
    public static final Client CLIENT;

    static {
        Pair<Server, ForgeConfigSpec> s = new ForgeConfigSpec.Builder().configure(Server::new);
        SERVER = s.getLeft();
        SERVER_SPEC = s.getRight();
        Pair<Client, ForgeConfigSpec> c = new ForgeConfigSpec.Builder().configure(Client::new);
        CLIENT = c.getLeft();
        CLIENT_SPEC = c.getRight();
    }

    private SRConfig() {}

    // ------------------------------------------------------------------ helpers

    /**
     * ForgeConfigSpec values throw "Cannot get config value before config is loaded" until the
     * config screen is processed. Registry-time code (entity attributes, item properties) runs
     * exactly then, so every read falls back to the spec's default instead of exploding.
     */
    private static boolean resolves(ForgeConfigSpec.ConfigValue<?> v) {
        if (v == null) return false;
        try {
            return v.get() != null;
        } catch (IllegalStateException notLoadedYet) {
            return false;
        }
    }

    private static int i(ForgeConfigSpec.IntValue v) {
        if (resolves(v)) return v.get();
        Object def = v == null ? null : v.getDefault();
        return def instanceof Integer n ? n : 0;
    }

    private static double d(ForgeConfigSpec.DoubleValue v) {
        if (resolves(v)) return v.get();
        Object def = v == null ? null : v.getDefault();
        return def instanceof Number n ? n.doubleValue() : 0.0D;
    }

    private static boolean b(ForgeConfigSpec.BooleanValue v) {
        if (resolves(v)) return v.get();
        Object def = v == null ? null : v.getDefault();
        return def instanceof Boolean n ? n : false;
    }

    public static final class Server {
        // ---- section: train
        public final ForgeConfigSpec.DoubleValue maxSpeedBps;
        public final ForgeConfigSpec.DoubleValue accelBps2;
        public final ForgeConfigSpec.IntValue stopHoldTicks;
        public final ForgeConfigSpec.DoubleValue lerpFactor;
        public final ForgeConfigSpec.DoubleValue snapDistance;
        public final ForgeConfigSpec.IntValue entityRadius;
        public final ForgeConfigSpec.IntValue carriages;
        public final ForgeConfigSpec.IntValue trainLength;
        public final ForgeConfigSpec.IntValue trainStartX;
        public final ForgeConfigSpec.IntValue trainZ;
        public final ForgeConfigSpec.IntValue trainBaseY;
        public final ForgeConfigSpec.IntValue fuelTicksPerCoal;
        public final ForgeConfigSpec.DoubleValue idleFuelMultiplier;
        public final ForgeConfigSpec.DoubleValue wearPerSecondMoving;
        public final ForgeConfigSpec.DoubleValue wearPerSecondIdle;
        public final ForgeConfigSpec.DoubleValue vandalWearPerHit;
        public final ForgeConfigSpec.DoubleValue ironRepairPercent;
        public final ForgeConfigSpec.IntValue restartHoldTicks;
        public final ForgeConfigSpec.IntValue hiddenDeathTicks;
        public final ForgeConfigSpec.BooleanValue vs2Enabled;
        // ---- section: world
        public final ForgeConfigSpec.IntValue plainY;
        public final ForgeConfigSpec.IntValue railZ;
        public final ForgeConfigSpec.IntValue floorY;
        public final ForgeConfigSpec.IntValue lampSpacing;
        public final ForgeConfigSpec.IntValue stationSpacingMin;
        public final ForgeConfigSpec.IntValue stationSpacingMax;
        public final ForgeConfigSpec.IntValue trainAheadOfPlayer;
        // ---- section: cold
        public final ForgeConfigSpec.IntValue baseColdTicks;
        public final ForgeConfigSpec.IntValue tier1ColdTicks;
        public final ForgeConfigSpec.IntValue tier2ColdTicks;
        public final ForgeConfigSpec.IntValue tier3ColdTicks;
        public final ForgeConfigSpec.DoubleValue warmRegenMultiplier;
        public final ForgeConfigSpec.IntValue coldDamageIntervalTicks;
        public final ForgeConfigSpec.DoubleValue coldDamageAmount;
        // ---- section: cargo
        public final ForgeConfigSpec.IntValue cargoMaxHp;
        public final ForgeConfigSpec.IntValue cargoHitDamage;
        // ---- section: stations + raiders
        public final ForgeConfigSpec.IntValue stationsPerTier;
        public final ForgeConfigSpec.IntValue raiderSpawnDistance;
        public final ForgeConfigSpec.DoubleValue pistolDamage;
        public final ForgeConfigSpec.DoubleValue rifleDamage;
        public final ForgeConfigSpec.IntValue pistolCooldownTicks;
        public final ForgeConfigSpec.IntValue rifleCooldownTicks;
        public final ForgeConfigSpec.IntValue ammoStackSize;
        public final ForgeConfigSpec.IntValue meleeWeaponDamage;
        // ---- section: warm zones
        public final ForgeConfigSpec.IntValue heatSourceRadius;
        // ---- section: yeti
        public final ForgeConfigSpec.DoubleValue yetiHealth;
        public final ForgeConfigSpec.DoubleValue yetiSlamDamage;
        public final ForgeConfigSpec.DoubleValue yetiSlamRadius;
        public final ForgeConfigSpec.DoubleValue yetiBoulderDamage;
        public final ForgeConfigSpec.IntValue yetiStopFieldRadius;
        // ---- section: cutscene
        public final ForgeConfigSpec.IntValue deathCutsceneTicks;
        public final ForgeConfigSpec.IntValue winCutsceneTicks;

        Server(ForgeConfigSpec.Builder b) {
            b.comment("Train physics and assembly").push("train");
            maxSpeedBps = b.comment("Maximum train speed in blocks per second.").defineInRange("maxSpeedBps", 12.0D, 0.1D, 64.0D);
            accelBps2 = b.comment("Throttle acceleration / brake deceleration, blocks per second squared.").defineInRange("accelBps2", 0.5D, 0.01D, 8.0D);
            stopHoldTicks = b.comment("Ticks the train must stand still before it disassembles into real blocks.").defineInRange("stopHoldTicks", 8, 1, 200);
            lerpFactor = b.comment("Client side error correction factor per tick (0..1).").defineInRange("lerpFactor", 0.14D, 0.01D, 1.0D);
            snapDistance = b.comment("Client snaps to the server position when the error is bigger than this (blocks).").defineInRange("snapDistance", 8.0D, 1.0D, 64.0D);
            entityRadius = b.comment("level.increaseMaxEntityRadius value used while the contraption exists.").defineInRange("entityRadius", 34, 8, 128);
            carriages = b.comment("Number of carriages (4 in the design).").defineInRange("carriages", 4, 1, 8);
            trainLength = b.comment("Total contraption length in blocks (58 = 4 carriages + couplers).").defineInRange("trainLength", 58, 8, 256);
            trainStartX = b.comment("World X where the assembled train waits at the start.").defineInRange("trainStartX", 40, -30000000, 30000000);
            trainZ = b.comment("World Z of the centre rail / train axis.").defineInRange("trainZ", 0, -30000000, 30000000);
            trainBaseY = b.comment("World Y of the train floor (the block the player stands on).").defineInRange("trainBaseY", 66, -64, 300);
            fuelTicksPerCoal = b.comment("Ticks one piece of coal burns (90 s = 1800).").defineInRange("fuelTicksPerCoal", 1800, 20, 200000);
            idleFuelMultiplier = b.comment("Fuel burn multiplier while running but standing still.").defineInRange("idleFuelMultiplier", 0.35D, 0.0D, 1.0D);
            wearPerSecondMoving = b.comment("Wear percent per second of movement (100 % in 720 s).").defineInRange("wearPerSecondMoving", 100.0D / 720.0D, 0.0D, 100.0D);
            wearPerSecondIdle = b.comment("Extra wear percent per second while idling (0.25 x of moving).").defineInRange("wearPerSecondIdle", 100.0D / 720.0D * 0.25D, 0.0D, 100.0D);
            vandalWearPerHit = b.comment("Wear percent added per vandal hit on the engine.").defineInRange("vandalWearPerHit", 2.0D, 0.0D, 100.0D);
            ironRepairPercent = b.comment("Wear percent removed by one iron ingot.").defineInRange("ironRepairPercent", 25.0D, 0.0D, 100.0D);
            restartHoldTicks = b.comment("Hold right click on the engine for this long to restart (4 s).").defineInRange("restartHoldTicks", 80, 10, 400);
            hiddenDeathTicks = b.comment("HIDDEN timer: death when the engine stays off this long (600 = 30 s). Never shown to the player.").defineInRange("hiddenDeathTicks", 600, 100, 20000);
            vs2Enabled = b.comment("Use the optional Valkyrien Skies 2 engine when that mod is loaded.").define("vs2Enabled", true);
            b.pop();

            b.comment("Flat snow plain generation").push("world");
            plainY = b.comment("Snow plain surface Y.").defineInRange("plainY", 63, 0, 200);
            railZ = b.comment("Rails sit at z = +-railZ, sleepers at z = 0.").defineInRange("railZ", 1, 1, 4);
            floorY = b.comment("Train floor Y (plainY + 3).").defineInRange("floorY", 66, 0, 250);
            lampSpacing = b.comment("Every N blocks a lamp post appears along the track.").defineInRange("lampSpacing", 24, 4, 512);
            stationSpacingMin = b.comment("Minimum station spacing along X.").defineInRange("stationSpacingMin", 600, 100, 20000);
            stationSpacingMax = b.comment("Maximum station spacing along X.").defineInRange("stationSpacingMax", 800, 100, 20000);
            trainAheadOfPlayer = b.comment("At world start the train is placed this far +X of the player.").defineInRange("trainAheadOfPlayer", 0, -64, 64);
            b.pop();

            b.comment("Cold, clothing, freezing").push("cold");
            baseColdTicks = b.comment("Seconds you survive outside with no clothes (10 s = 200 ticks).").defineInRange("baseColdTicks", 200, 20, 100000);
            tier1ColdTicks = b.comment("T1 full set: seconds outside (30 s).").defineInRange("tier1ColdTicks", 600, 20, 100000);
            tier2ColdTicks = b.comment("T2 full set: seconds outside (60 s).").defineInRange("tier2ColdTicks", 1200, 20, 100000);
            tier3ColdTicks = b.comment("T3 full set: seconds outside (300 s).").defineInRange("tier3ColdTicks", 6000, 20, 400000);
            warmRegenMultiplier = b.comment("Warmth regenerates this much faster than it drains.").defineInRange("warmRegenMultiplier", 4.0D, 1.0D, 20.0D);
            coldDamageIntervalTicks = b.comment("At zero warmth: 1 HP every N ticks.").defineInRange("coldDamageIntervalTicks", 40, 5, 400);
            coldDamageAmount = b.comment("Damage per freezing tick.").defineInRange("coldDamageAmount", 1.0D, 0.0D, 20.0D);
            b.pop();

            b.comment("The cargo: heart of warmth AURORA").push("cargo");
            cargoMaxHp = b.comment("Cargo hit points.").defineInRange("cargoMaxHp", 100, 1, 10000);
            cargoHitDamage = b.comment("HP removed per vandal hit on the cargo.").defineInRange("cargoHitDamage", 8, 0, 1000);
            b.pop();

            b.comment("Warm zones: what counts as shelter near the track").push("warmth");
            heatSourceRadius = b.comment("Distance in blocks at which a campfire, lantern or stove keeps you warm.").defineInRange("heatSourceRadius", 4, 1, 16);
            b.pop();

            b.comment("Stations, gating, raiders, weapons").push("combat");
            stationsPerTier = b.comment("Stations of one level before the plan advances (4).").defineInRange("stationsPerTier", 4, 1, 32);
            raiderSpawnDistance = b.comment("Raiders spawn when the player gets this close to a station (60).").defineInRange("raiderSpawnDistance", 60, 8, 256);
            pistolDamage = b.defineInRange("pistolDamage", 6.0D, 0.0D, 100.0D);
            rifleDamage = b.defineInRange("rifleDamage", 12.0D, 0.0D, 100.0D);
            pistolCooldownTicks = b.comment("4 shots per second.").defineInRange("pistolCooldownTicks", 5, 1, 200);
            rifleCooldownTicks = b.comment("1 shot per second.").defineInRange("rifleCooldownTicks", 20, 1, 400);
            meleeWeaponDamage = b.comment("Pipe wrench / axe melee damage against raiders.").defineInRange("meleeWeaponDamage", 5, 0, 100);
            // documented only: item stack sizes are baked into the item properties at registry time
            ammoStackSize = b.comment("Ammo stack size (16). Informational: item properties are built before the config loads.")
                    .defineInRange("ammoStackSize", 16, 1, 64);
            b.pop();

            b.comment("Yeti boss").push("yeti");
            yetiHealth = b.defineInRange("yetiHealth", 300.0D, 1.0D, 10000.0D);
            yetiSlamDamage = b.defineInRange("yetiSlamDamage", 10.0D, 0.0D, 200.0D);
            yetiSlamRadius = b.defineInRange("yetiSlamRadius", 3.0D, 1.0D, 16.0D);
            yetiBoulderDamage = b.defineInRange("yetiBoulderDamage", 8.0D, 0.0D, 200.0D);
            yetiStopFieldRadius = b.comment("While alive the yeti slows/stops the train inside this radius (40).").defineInRange("yetiStopFieldRadius", 40, 4, 256);
            b.pop();

            b.comment("Cutscenes").push("cutscene");
            deathCutsceneTicks = b.comment("Death cutscene length, 15-20 s.").defineInRange("deathCutsceneTicks", 340, 20, 4000);
            winCutsceneTicks = b.comment("Victory cutscene length.").defineInRange("winCutsceneTicks", 400, 20, 4000);
            b.pop();
        }
    }

    public static final class Client {
        public final ForgeConfigSpec.DoubleValue vignetteStrength;
        public final ForgeConfigSpec.BooleanValue snowOutside;
        public final ForgeConfigSpec.BooleanValue letterboxEnabled;
        public final ForgeConfigSpec.BooleanValue hudEnabled;
        public final ForgeConfigSpec.DoubleValue cameraShake;

        Client(ForgeConfigSpec.Builder b) {
            b.comment("Visuals only").push("visuals");
            vignetteStrength = b.comment("Frost vignette opacity multiplier.").defineInRange("vignetteStrength", 1.0D, 0.0D, 2.0D);
            snowOutside = b.comment("Render extra snow particles around the camera outside the train.").define("snowOutside", true);
            letterboxEnabled = b.comment("Show cinematic letterbox bars during cutscenes.").define("letterboxEnabled", true);
            hudEnabled = b.comment("Show the cold indicator HUD.").define("hudEnabled", true);
            cameraShake = b.comment("Camera shake while the train is moving.").defineInRange("cameraShake", 0.6D, 0.0D, 2.0D);
            b.pop();
        }
    }

    // ------------------------------------------------------------------ accessors

    public static double maxSpeed() { return d(SERVER.maxSpeedBps); }
    public static double accel() { return d(SERVER.accelBps2); }
    public static int stopHoldTicks() { return i(SERVER.stopHoldTicks); }
    public static double lerpFactor() { return d(SERVER.lerpFactor); }
    public static double snapDistance() { return d(SERVER.snapDistance); }
    public static int entityRadius() { return i(SERVER.entityRadius); }
    public static int carriages() { return i(SERVER.carriages); }
    public static int trainLength() { return i(SERVER.trainLength); }
    public static int trainStartX() { return i(SERVER.trainStartX); }
    public static int trainZ() { return i(SERVER.trainZ); }
    public static int trainBaseY() { return i(SERVER.trainBaseY); }
    public static int fuelTicksPerCoal() { return i(SERVER.fuelTicksPerCoal); }
    public static double idleFuelMultiplier() { return d(SERVER.idleFuelMultiplier); }
    public static double wearPerSecondMoving() { return d(SERVER.wearPerSecondMoving); }
    public static double wearPerSecondIdle() { return d(SERVER.wearPerSecondIdle); }
    public static double vandalWearPerHit() { return d(SERVER.vandalWearPerHit); }
    public static double ironRepairPercent() { return d(SERVER.ironRepairPercent); }
    public static int restartHoldTicks() { return i(SERVER.restartHoldTicks); }
    public static int hiddenDeathTicks() { return i(SERVER.hiddenDeathTicks); }
    public static boolean vs2Enabled() { return b(SERVER.vs2Enabled); }
    public static int plainY() { return i(SERVER.plainY); }
    public static int railZ() { return i(SERVER.railZ); }
    public static int floorY() { return i(SERVER.floorY); }
    public static int lampSpacing() { return i(SERVER.lampSpacing); }
    public static int stationSpacingMin() { return i(SERVER.stationSpacingMin); }
    public static int stationSpacingMax() { return i(SERVER.stationSpacingMax); }
    public static int trainAheadOfPlayer() { return i(SERVER.trainAheadOfPlayer); }
    public static int baseColdTicks() { return i(SERVER.baseColdTicks); }
    public static int tier1ColdTicks() { return i(SERVER.tier1ColdTicks); }
    public static int tier2ColdTicks() { return i(SERVER.tier2ColdTicks); }
    public static int tier3ColdTicks() { return i(SERVER.tier3ColdTicks); }
    public static double warmRegenMultiplier() { return d(SERVER.warmRegenMultiplier); }
    public static int coldDamageIntervalTicks() { return i(SERVER.coldDamageIntervalTicks); }
    public static double coldDamageAmount() { return d(SERVER.coldDamageAmount); }
    public static int cargoMaxHp() { return i(SERVER.cargoMaxHp); }
    public static int cargoHitDamage() { return i(SERVER.cargoHitDamage); }
    public static int stationsPerTier() { return i(SERVER.stationsPerTier); }
    public static int raiderSpawnDistance() { return i(SERVER.raiderSpawnDistance); }
    public static double pistolDamage() { return d(SERVER.pistolDamage); }
    public static double rifleDamage() { return d(SERVER.rifleDamage); }
    public static int pistolCooldownTicks() { return i(SERVER.pistolCooldownTicks); }
    public static int rifleCooldownTicks() { return i(SERVER.rifleCooldownTicks); }
    public static int ammoStackSize() { return i(SERVER.ammoStackSize); }
    public static int meleeWeaponDamage() { return i(SERVER.meleeWeaponDamage); }
    public static int heatSourceRadius() { return i(SERVER.heatSourceRadius); }
    public static double yetiHealth() { return d(SERVER.yetiHealth); }
    public static double yetiSlamDamage() { return d(SERVER.yetiSlamDamage); }
    public static double yetiSlamRadius() { return d(SERVER.yetiSlamRadius); }
    public static double yetiBoulderDamage() { return d(SERVER.yetiBoulderDamage); }
    public static int yetiStopFieldRadius() { return i(SERVER.yetiStopFieldRadius); }
    public static int deathCutsceneTicks() { return i(SERVER.deathCutsceneTicks); }
    public static int winCutsceneTicks() { return i(SERVER.winCutsceneTicks); }
    public static double vignetteStrength() { return d(CLIENT.vignetteStrength); }
    public static boolean snowOutside() { return b(CLIENT.snowOutside); }
    public static boolean letterbox() { return b(CLIENT.letterboxEnabled); }
    public static boolean hudEnabled() { return b(CLIENT.hudEnabled); }
    public static double cameraShake() { return d(CLIENT.cameraShake); }
}
