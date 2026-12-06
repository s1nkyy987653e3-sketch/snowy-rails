package com.snowyrails.worldgen;

import com.snowyrails.config.SRConfig;
import com.snowyrails.data.RunData;
import com.snowyrails.registry.SRItems;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * Server thread furnishing pass. The async generator only builds geometry; this pass
 * walks a station once (when a player is near) and fills the chests according to the
 * loot table of the station level, with the guaranteed sets:
 *
 *  - L1: coal, food, 1-3 iron, 2x full T1 on the FIRST station, T2 on L1 #3,
 *  - L2: lots of iron, food, coal, the FIRST gun + ammo, T3 on L2 #3,
 *  - L3: top loot, ammo, medkits.
 */
public final class StructurePopulator {
    /** how many blocks one station may write per server tick */
    private static final int BUDGET = 4000;


    private StructurePopulator() {}

    public static void tick(ServerLevel level, RunData d) {
        if (d.stationPlan.length == 0) return;
        if (level.getGameTime() % 20L != 0L) return;
        int px = (int) d.exactTrainX;
        for (int i = 0; i < StationSector.count(); i++) {
            int sx = StationSector.stationX(i);
            if (Math.abs(sx - px) > 160) continue;
            // loot + geometry first (once), raiders when the train is really close (once)
            if (!d.isStationLooted(i)) {
                populate(level, d, i, sx);
                d.flagStation(i);
            }
            if (!d.isStationRaided(i) && Math.abs(sx - px) <= SRConfig.raiderSpawnDistance() && i < 12) {
                raiders(level, d, sx, levelTierFor(d, i), RandomSource.create(d.worldSeed ^ (i * 0x5DEECE66DL)));
                d.flagStation(i, true);
            }
        }
    }

    private static int levelTierFor(RunData d, int index) {
        int plan = StationSector.planLevel(index);
        return d.effectiveStationLevel(plan);
    }

    private static void populate(ServerLevel level, RunData d, int index, int stationX) {
        int planLevel = StationSector.planLevel(index);
        int tier = d.clothingTier();
        int levelEff = planLevel;
        if (planLevel >= 3 && tier < 3) levelEff = 2;
        if (planLevel >= 2 && tier < 2) levelEff = 1;

        long seed = StationPlan.sectorSeed(d.worldSeed != 0 ? d.worldSeed : level.getSeed(), index, d.runSeedOffset);
        RandomSource rnd = RandomSource.create(seed);

        // station wide marker: a warm campfire on the platform
        buildPlatform(level, stationX);

        if (levelEff == 1) {
            boolean first = d.stationsVisited == 0;
            for (int k = 0; k < 2; k++) {
                int side = (k == 0) ? -1 : 1;
                int dz = side * (15 + rnd.nextInt(11));
                int dx = rnd.nextInt(12) - 6;
                BlockPos chestPos = new BlockPos(stationX + dx + 3, SRConfig.plainY() + 3, SRConfig.trainZ() + dz + 2);
                fillChest(level, chestPos, LootTable.IZBA, rnd);
                if (first && k == 0) giveSet(level, stationX + dx, dz, 1, rnd);
                else if (d.stationsVisited == 2) giveSet(level, stationX + dx, dz, 2, rnd);
            }
        } else if (levelEff == 2) {
            for (int k = 0; k < 2; k++) {
                int side = (k == 0) ? -1 : 1;
                int dz = side * (60 + rnd.nextInt(31));
                int dx = rnd.nextInt(36) - 18;
                furnishKhrushchyovka(level, d, stationX + dx, SRConfig.trainZ() + dz, 2, rnd);
                if (d.stationsVisited == 6) giveSet(level, stationX + dx, dz, 3, rnd);
            }
        } else if (levelEff >= 3) {
            for (int k = 0; k < 2; k++) {
                int side = (k % 2 == 0) ? -1 : 1;
                int dz = side * (100 + rnd.nextInt(41));
                int dx = rnd.nextInt(60) - 30;
                furnishKhrushchyovka(level, d, stationX + dx, SRConfig.trainZ() + dz, 3, rnd);
            }
        }

        d.stationsVisited++;
        d.setDirty();
        com.snowyrails.network.SRNetwork.CHANNEL.send(net.minecraftforge.network.PacketDistributor.DIMENSION.with(level::dimension),
                new com.snowyrails.network.TitlePacket("snowyrails.title.station", stationTitle(levelEff)));
        com.snowyrails.event.ServerEvents.refreshGeneratorSnapshot(level, d);
    }

    private static String stationTitle(int level) {
        return switch (level) {
            case 1 -> "snowyrails.title.l1";
            case 2 -> "snowyrails.title.l2";
            case 3 -> "snowyrails.title.l3";
            case StationPlan.YETI -> "snowyrails.title.yeti";
            default -> "snowyrails.title.depot";
        };
    }

    // ------------------------------------------------------------------ geometry touch-ups

    private static void buildPlatform(ServerLevel level, int stationX) {
        int y = SRConfig.plainY() + 2;   // platform deck, z stays relative to the rail axis
        for (int x = stationX - 6; x <= stationX + 6; x++) {
            for (int dz = -6; dz <= 6; dz++) {
                if (Math.abs(dz) <= 3) continue;
                int z = SRConfig.trainZ() + dz;
                BlockPos p = new BlockPos(x, y, z);
                level.setBlock(p, Blocks.SNOW_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        for (int dz = -6; dz <= 6; dz++) {
            if (Math.abs(dz) <= 3) continue;
            level.setBlock(new BlockPos(stationX - 6, y + 1, SRConfig.trainZ() + dz),
                    Blocks.SPRUCE_FENCE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        if (level.getBlockState(new BlockPos(stationX, y + 1, SRConfig.trainZ() + 5)).isAir()) {
            level.setBlock(new BlockPos(stationX, y + 1, SRConfig.trainZ() + 5),
                    Blocks.CAMPFIRE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private static void furnishKhrushchyovka(ServerLevel level, RunData d, int cx, int cz, int levelTier, RandomSource rnd) {
        int x0 = cx - KhrushchyovkaDecoration.W / 2;
        int z0 = cz - KhrushchyovkaDecoration.D / 2;
        int y0 = SRConfig.plainY() + 2;
        int budget = BUDGET;

        for (int floor = 0; floor < KhrushchyovkaDecoration.FLOORS; floor++) {
            int fy = y0 + floor * KhrushchyovkaDecoration.FLOOR_H;
            // two apartments per floor (north / south of the corridor)
            for (int a = 0; a < 2; a++) {
                int z = (a == 0) ? z0 + 3 : z0 + KhrushchyovkaDecoration.D - 3;
                int x = x0 + 3 + rnd.nextInt(KhrushchyovkaDecoration.W - 6);
                BlockPos pos = new BlockPos(x, fy, z);
                // small furniture per apartment
                if (rnd.nextBoolean()) {
                    level.setBlock(pos, Blocks.RED_BED.defaultBlockState(), Block.UPDATE_CLIENTS);
                } else {
                    level.setBlock(pos, Blocks.CRAFTING_TABLE.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                BlockPos chest = pos.offset(1, 0, 0);
                LootTable table = switch (levelTier) {
                    case 3 -> LootTable.CITY;
                    case 2 -> LootTable.KHRUSHCHYOVKA;
                    default -> LootTable.IZBA;
                };
                fillChest(level, chest, table, rnd);
                budget -= 4;
                if (budget < 0) return;
            }
            // stairwell lantern stays from the generator; add a radiator block here
            level.setBlock(new BlockPos(x0 + 2, fy, z0 + 5), Blocks.FURNACE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        // roof snow that the async pass could not write because it is above the chunk height
        for (int x = x0 - 1; x <= x0 + KhrushchyovkaDecoration.W; x += 2) {
            level.setBlock(new BlockPos(x, y0 + KhrushchyovkaDecoration.FLOORS * KhrushchyovkaDecoration.FLOOR_H + 1, cz),
                    Blocks.SNOW.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // ------------------------------------------------------------------ loot

    public enum LootTable { IZBA, KHRUSHCHYOVKA, CITY, DEPOT }

    private static void fillChest(ServerLevel level, BlockPos pos, LootTable table, RandomSource rnd) {
        level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, net.minecraft.core.Direction.WEST),
                Block.UPDATE_CLIENTS);
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof ChestBlockEntity chest)) return;
        List<ItemStack> loot = roll(table, rnd);
        for (int i = 0; i < loot.size() && i < chest.getContainerSize(); i++) {
            chest.setItem(i, loot.get(i));
        }
        chest.setChanged();
    }

    private static List<ItemStack> roll(LootTable table, RandomSource rnd) {
        List<ItemStack> out = new ArrayList<>();
        switch (table) {
            case IZBA -> {
                out.add(new ItemStack(Items.COAL, 3 + rnd.nextInt(9)));
                out.add(new ItemStack(Items.BREAD, 1 + rnd.nextInt(3)));
                out.add(new ItemStack(Items.IRON_INGOT, 1 + rnd.nextInt(3)));
                if (rnd.nextFloat() < 0.5F) out.add(new ItemStack(SRItems.CANNED_BEEF.get(), 1));
                if (rnd.nextFloat() < 0.35F) out.add(new ItemStack(Items.SNOWBALL, 4));
            }
            case KHRUSHCHYOVKA -> {
                out.add(new ItemStack(Items.IRON_INGOT, 4 + rnd.nextInt(5)));
                out.add(new ItemStack(Items.COAL, 6 + rnd.nextInt(10)));
                out.add(new ItemStack(Items.BREAD, 2 + rnd.nextInt(3)));
                if (rnd.nextFloat() < 0.6F) out.add(new ItemStack(SRItems.CANNED_BEEF.get()));
                if (rnd.nextFloat() < 0.4F) out.add(new ItemStack(SRItems.CANNED_SPRATS.get()));
                // the first weapon of the run can only come from a level 2 station
                out.add(new ItemStack(rnd.nextBoolean() ? SRItems.PISTOL.get() : SRItems.RIFLE.get()));
                out.add(new ItemStack(SRItems.AMMO.get(), 6 + rnd.nextInt(11)));
            }
            case CITY -> {
                out.add(new ItemStack(Items.IRON_INGOT, 8 + rnd.nextInt(8)));
                out.add(new ItemStack(SRItems.AMMO.get(), 12 + rnd.nextInt(17)));
                out.add(new ItemStack(SRItems.MEDKIT.get(), 1 + rnd.nextInt(2)));
                if (rnd.nextFloat() < 0.5F) out.add(new ItemStack(SRItems.RIFLE.get()));
                if (rnd.nextFloat() < 0.4F) out.add(new ItemStack(Items.GOLDEN_APPLE, 1));
                out.add(new ItemStack(Items.CHARCOAL, 8 + rnd.nextInt(9)));
            }
            default -> {
                out.add(new ItemStack(Items.GOLDEN_APPLE, 2));
                out.add(new ItemStack(SRItems.MEDKIT.get(), 3));
                out.add(new ItemStack(SRItems.AMMO.get(), 32));
            }
        }
        return out;
    }

    /** Drops a full clothing set in a chest next to the given station hut. */
    private static void giveSet(ServerLevel level, int x, int z, int tier, RandomSource rnd) {
        BlockPos pos = new BlockPos(x + 4, SRConfig.plainY() + 3, SRConfig.trainZ() + z + 3);
        fillChest(level, pos, LootTable.IZBA, rnd);
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof Container c) {
            List<ItemStack> set = switch (tier) {
                case 3 -> List.of(new ItemStack(SRItems.CLOTH_T3_HELMET.get()), new ItemStack(SRItems.CLOTH_T3_CHEST.get()),
                        new ItemStack(SRItems.CLOTH_T3_LEGS.get()), new ItemStack(SRItems.CLOTH_T3_BOOTS.get()),
                        new ItemStack(Items.IRON_INGOT, 8), new ItemStack(Items.COAL, 12));
                case 2 -> List.of(new ItemStack(SRItems.CLOTH_T2_HELMET.get()), new ItemStack(SRItems.CLOTH_T2_CHEST.get()),
                        new ItemStack(SRItems.CLOTH_T2_LEGS.get()), new ItemStack(SRItems.CLOTH_T2_BOOTS.get()),
                        new ItemStack(Items.IRON_INGOT, 5), new ItemStack(Items.COAL, 8));
                default -> List.of(new ItemStack(SRItems.CLOTH_T1_HELMET.get()), new ItemStack(SRItems.CLOTH_T1_CHEST.get()),
                        new ItemStack(SRItems.CLOTH_T1_LEGS.get()), new ItemStack(SRItems.CLOTH_T1_BOOTS.get()),
                        new ItemStack(Items.IRON_INGOT, 3));
            };
            for (int i = 0; i < set.size(); i++) c.setItem(i, set.get(i));
            c.setChanged();
        }
    }

    // ------------------------------------------------------------------ raiders

    private static void raiders(ServerLevel level, RunData d, int stationX, int levelTier, RandomSource rnd) {
        int count = switch (levelTier) {
            case 1 -> 2 + rnd.nextInt(2);                        // 2-3 melee
            case 2 -> 4 + rnd.nextInt(2);                        // 4-5 with pistols
            default -> 6 + rnd.nextInt(3);                       // 6-8 armoured
        };
        float vandalChance = 0.34F;
        for (int i = 0; i < count; i++) {
            com.snowyrails.entity.RaiderEntity raider = new com.snowyrails.entity.RaiderEntity(
                    com.snowyrails.registry.SREntities.RAIDER.get(), level);
            boolean vandal = i < 1 + rnd.nextInt(2) && rnd.nextFloat() < vandalChance * 3;
            raider.configure(Math.max(1, levelTier), vandal);
            double ox = stationX + rnd.nextGaussian() * 10;
            double oz = SRConfig.trainZ() + (rnd.nextBoolean() ? 1 : -1) * (14 + rnd.nextInt(20));
            raider.moveTo(ox, SRConfig.plainY() + 3, oz, rnd.nextFloat() * 360.0F, 0.0F);
            level.addFreshEntity(raider);
        }
    }

    /** Removes every hostile in the corridor, used by the ResetManager. */
    public static int clearMobs(ServerLevel level, int x0, int x1) {
        int removed = 0;
        for (net.minecraft.world.entity.Entity e : level.getEntities().getAll()) {
            if (e instanceof com.snowyrails.entity.RaiderEntity && e.getX() >= x0 - 64 && e.getX() <= x1 + 64) {
                e.discard();
                removed++;
            }
        }
        return removed;
    }

    /** Re-stamps the track (embankment, rails, sleepers) over a corridor, used after a reset. */
    public static void restoreTrack(ServerLevel level, int x0, int x1) {
        int sea = SRConfig.plainY();     // plain surface: snow
        int r = SRConfig.railZ();
        int zc = SRConfig.trainZ();
        for (int x = x0; x <= x1; x++) {
            for (int dz = -3; dz <= 3; dz++) {
                int z = zc + dz;
                BlockPos base = new BlockPos(x, sea, z);
                if (level.getBlockState(base).isAir()) {
                    level.setBlock(base, Blocks.SNOW_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                // embankment: gravel ballast on Y 63-64, rails on Y 65
                BlockPos ballast = new BlockPos(x, sea + 1, z);
                level.setBlock(ballast, Blocks.GRAVEL.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            for (int dz : new int[]{-r, r}) {
                level.setBlock(new BlockPos(x, sea + 2, zc + dz), Blocks.RAIL.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            if (Math.floorMod(x, 2) == 0) {
                // sleeper row on the centre line (the rails sit at z = +-1)
                BlockPos sleeper = new BlockPos(x, sea + 2, zc);
                level.setBlock(sleeper, Blocks.SPRUCE_PLANKS.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    public static void clearCorridor(ServerLevel level, int x0, int x1) {
        int sea = SRConfig.plainY();
        int zc = SRConfig.trainZ();
        for (int x = x0; x <= x1; x++) {
            for (int dz = -45; dz <= 45; dz++) {
                int z = zc + dz;
                for (int y = sea + 2; y <= sea + 8; y++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (!level.getBlockState(p).isAir()) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }
}
