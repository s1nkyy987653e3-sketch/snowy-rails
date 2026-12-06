package com.snowyrails.item;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import javax.annotation.Nullable;
import java.util.List;

/**
 * "Путевой лист" - the starting item: a short in-game manual with the rules of the run.
 *
 * The mod has no custom main menu (the ТЗ asks for a world, not a menu), so this is the
 * entry point: it is handed out on the first join and can be crafted/obtained from the
 * creative tab. The screen itself is client only.
 */
public class GuideBook extends Item {
    public GuideBook(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> com.snowyrails.client.gui.GuideScreen::open);
        } else if (player instanceof ServerPlayer sp) {
            // opening the book also unlocks the "how to play" reminder for this session
            sp.displayClientMessage(Component.translatable("snowyrails.guide.hint"), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("snowyrails.guide.tooltip"));
    }
}
