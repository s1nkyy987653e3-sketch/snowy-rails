package com.snowyrails.event;

import com.snowyrails.data.RunData;
import com.snowyrails.registry.SRBlocks;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Small gameplay guards that do not belong to any specific system:
 *  - the AURORA container and the engine can not be broken by a player,
 *  - keepInventory is forced on the run,
 *  - death without the win restarts the run script.
 */
public class CommonEvents {

    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getState().is(SRBlocks.CARGO.get())) {
            event.setCanceled(true);
        }
        if (event.getState().is(SRBlocks.ENGINE_BLOCK.get())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer sp) {
            sp.serverLevel().getServer().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_KEEPINVENTORY).set(true, sp.serverLevel().getServer());
        }
    }

    @SubscribeEvent
    public void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer sp) {
            RunData d = RunData.get(sp.serverLevel());
            d.deaths++;
            d.setDirty();
        }
    }
}
