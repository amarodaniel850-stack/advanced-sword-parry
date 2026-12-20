package com.swordparry.parry;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraftforge.common.ToolActions;

public final class ParryUtil {
    private ParryUtil() {}

    /** Espadas vanilla y de otros mods (cualquier item que pueda hacer barrido de espada). */
    public static boolean isSword(ItemStack stack) {
        return !stack.isEmpty()
                && (stack.getItem() instanceof SwordItem || stack.canPerformAction(ToolActions.SWORD_SWEEP));
    }
}
