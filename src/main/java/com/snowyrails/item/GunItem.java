package com.snowyrails.item;

import com.snowyrails.combat.WeaponHandler;
import com.snowyrails.network.SRNetwork;
import com.snowyrails.network.ShootPacket;
import com.snowyrails.registry.SRItems;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * Shared gun logic. The client only sends {@link ShootPacket}; everything (hit scan,
 * ammo, damage, sound) happens on the server in {@link WeaponHandler}.
 */
public abstract class GunItem extends Item {
    protected GunItem(Properties props) {
        super(props);
    }

    public abstract SoundEvent shotSound();
    public abstract int cooldownTicks();
    /** damage is read from the config so it stays tunable */
    public abstract double damage();
    public abstract boolean isRifle();

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
            player.getCooldowns().addCooldown(this, cooldownTicks());
            SRNetwork.CHANNEL.sendToServer(new ShootPacket(player.getXRot(), player.getYRot(), player.isShiftKeyDown()));
            player.playSound(shotSound(), 1.0F, isRifle() ? 0.75F : 1.1F);
            return InteractionResultHolder.consume(stack);
        }
        // the server itself never fires from Item#use: the shot only comes through ShootPacket,
        // so a malicious client cannot skip the cooldown or the ammo check
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    public boolean hasAmmo(Player player) {
        if (player.getAbilities().instabuild) return true;
        return player.getInventory().contains(new ItemStack(SRItems.AMMO.get()));
    }

    public void consumeAmmo(Player player) {
        if (player.getAbilities().instabuild) return;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(SRItems.AMMO.get())) {
                s.shrink(1);
                return;
            }
        }
    }

    public static void hurtmarker(LivingEntity e) {
        e.hurtTime = Math.max(e.hurtTime, 3);
    }
}
