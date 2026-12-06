package com.snowyrails.cold;

import com.snowyrails.config.SRConfig;
import com.snowyrails.data.RunData;
import com.snowyrails.network.ColdPacket;
import com.snowyrails.network.SRNetwork;
import com.snowyrails.registry.SRItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * COLD.
 *
 * "Outside" = not inside the train AABB and can see the sky.
 * Inside the train or inside a building = warm (warmth regenerates 4x faster than it drains).
 *
 * Drain times: no clothes 10 s, full T1 30 s, full T2 60 s, full T3 300 s.
 * An incomplete set counts as the previous tier (and no set at all as tier 0).
 *
 * At zero: vanilla freezing (setTicksFrozen) plus 1 HP every 2 s.
 * The player only ever sees the snowflake / cold bar HUD.
 */
public final class ColdSystem {
    private static final Map<UUID, State> STATES = new HashMap<>();

    public static final class State {
        public float warmth = 1.0F;
        public int ticksFrozen = 0;
        public int damageTimer = 0;
        public int tier = 0;

        public void write(net.minecraft.nbt.CompoundTag tag) {
            tag.putFloat("warmth", warmth);
            tag.putInt("ticksFrozen", ticksFrozen);
        }

        public static State read(net.minecraft.nbt.CompoundTag tag) {
            State s = new State();
            s.warmth = tag.contains("warmth") ? tag.getFloat("warmth") : 1.0F;
            s.ticksFrozen = tag.getInt("ticksFrozen");
            return s;
        }
    }

    private ColdSystem() {}

    public static State state(Player player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new State());
    }

    /** Full set only: helmet + chest + legs + boots of the same tier. */
    public static int clothingTier(Player player) {
        int best = 0;
        for (int t = 3; t >= 1; t--) {
            if (hasFullSet(player, t)) {
                best = t;
                break;
            }
        }
        return best;
    }

    public static boolean hasFullSet(Player player, int tier) {
        var set = switch (tier) {
            case 1 -> new net.minecraft.world.item.Item[]{
                    SRItems.CLOTH_T1_HELMET.get(), SRItems.CLOTH_T1_CHEST.get(),
                    SRItems.CLOTH_T1_LEGS.get(), SRItems.CLOTH_T1_BOOTS.get()};
            case 2 -> new net.minecraft.world.item.Item[]{
                    SRItems.CLOTH_T2_HELMET.get(), SRItems.CLOTH_T2_CHEST.get(),
                    SRItems.CLOTH_T2_LEGS.get(), SRItems.CLOTH_T2_BOOTS.get()};
            default -> new net.minecraft.world.item.Item[]{
                    SRItems.CLOTH_T3_HELMET.get(), SRItems.CLOTH_T3_CHEST.get(),
                    SRItems.CLOTH_T3_LEGS.get(), SRItems.CLOTH_T3_BOOTS.get()};
        };
        return isWorn(player, EquipmentSlot.HEAD, set[0])
                && isWorn(player, EquipmentSlot.CHEST, set[1])
                && isWorn(player, EquipmentSlot.LEGS, set[2])
                && isWorn(player, EquipmentSlot.FEET, set[3]);
    }

    private static boolean isWorn(Player p, EquipmentSlot slot, net.minecraft.world.item.Item item) {
        ItemStack s = p.getItemBySlot(slot);
        return !s.isEmpty() && s.is(item);
    }

    /** Ticks of protection for the given tier (0 = naked). */
    public static int capacityFor(int tier) {
        return switch (tier) {
            case 3 -> SRConfig.tier3ColdTicks();
            case 2 -> SRConfig.tier2ColdTicks();
            case 1 -> SRConfig.tier1ColdTicks();
            default -> SRConfig.baseColdTicks();
        };
    }

    /** Warmth 0..1 for the HUD. */
    public static float warmth01(Player player) {
        return state(player).warmth;
    }

    // ------------------------------------------------------------------ warm test

    public static boolean isWarm(Level level, double x, double y, double z) {
        if (level.isClientSide()) return false;
        RunData d = RunData.get(level);
        // 1) inside the train (applies while parked and while moving)
        if (d.isInsideTrain(x, y, z)) return true;
        // 2) under a roof: sky is blocked above
        if (!level.canSeeSky(BlockPos.containing(x, y, z))) return true;
        return false;
    }

    public static boolean seesSky(Level level, double x, double y, double z) {
        return level.canSeeSky(BlockPos.containing(x, y, z));
    }

    // ------------------------------------------------------------------ tick

    public static void tick(ServerLevel level, ServerPlayer player) {
        RunData d = RunData.get(level);
        State st = state(player);

        int tier = clothingTier(player);
        st.tier = tier;
        if (tier >= 1) {
            if (tier >= 1) d.hasT1 = true;
            if (tier >= 2) d.hasT2 = true;
            if (tier >= 3) d.hasT3 = true;
            if (tier > 0) {
                com.snowyrails.worldgen.StationDecor.publish(Math.max(d.clothingTier(), tier), d.runSeedOffset);
            }
        }

        boolean warm = isWarm(level, player.getX(), player.getY(), player.getZ())
                || nearHeatSource(level, player.getBoundingBox());
        boolean sky = seesSky(level, player.getX(), player.getY(), player.getZ());
        boolean outside = !warm && sky;

        int capacity = Math.max(1, capacityFor(tier));
        float perTickDrain = 1.0F / capacity;
        if (outside) {
            st.warmth -= perTickDrain;
        } else {
            st.warmth += perTickDrain * (float) SRConfig.warmRegenMultiplier();
        }
        st.warmth = Math.max(0.0F, Math.min(1.0F, st.warmth));

        if (st.warmth <= 0.0F && outside) {
            st.damageTimer++;
            player.setTicksFrozen(Math.min(player.getTicksRequiredToFreeze() + 20, player.getTicksFrozen() + 4));
            if (st.damageTimer >= SRConfig.coldDamageIntervalTicks()) {
                st.damageTimer = 0;
                player.hurt(com.snowyrails.combat.DamageSources.freezing(level), (float) SRConfig.coldDamageAmount());
            }
        } else {
            st.damageTimer = 0;
            if (player.getTicksFrozen() > 0) player.setTicksFrozen(Math.max(0, player.getTicksFrozen() - 2));
        }

        // 4 packets per second is plenty for a snowflake bar
        if (level.getGameTime() % 5L == 0L) {
            SRNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new ColdPacket(st.warmth, tier, st.warmth <= 0.0F && outside));
        }
    }

    public static void onPlayerClone(ServerPlayer oldPlayer, ServerPlayer newPlayer) {
        State old = STATES.get(oldPlayer.getUUID());
        if (old != null) {
            State copy = new State();
            copy.warmth = Math.max(old.warmth, 0.35F);
            copy.ticksFrozen = 0;
            STATES.put(newPlayer.getUUID(), copy);
        }
    }

    public static void reset(net.minecraft.server.MinecraftServer server) {
        STATES.clear();
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            SRNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new ColdPacket(1.0F, 0, false));
        }
    }

    public static void removePlayer(UUID id) {
        STATES.remove(id);
    }

    /** Heat sources (campfires, lanterns, stoves) count as warm up to {@code heatSourceRadius} blocks. */
    public static boolean nearHeatSource(Level level, AABB box) {
        int r = SRConfig.heatSourceRadius();
        BlockPos min = BlockPos.containing(box.minX - r, box.minY - 2, box.minZ - r);
        BlockPos max = BlockPos.containing(box.maxX + r, box.maxY + 2, box.maxZ + r);
        for (BlockPos p : BlockPos.betweenClosed(min, max)) {
            var st = level.getBlockState(p);
            if (st.is(net.minecraft.world.level.block.Blocks.CAMPFIRE) || st.is(net.minecraft.world.level.block.Blocks.FIRE)
                    || st.is(net.minecraft.world.level.block.Blocks.FURNACE) || st.is(net.minecraft.world.level.block.Blocks.BLAST_FURNACE)
                    || st.is(net.minecraft.world.level.block.Blocks.LANTERN) || st.is(com.snowyrails.registry.SRBlocks.GAUGE_PANEL.get())) {
                return true;
            }
        }
        return false;
    }
}
