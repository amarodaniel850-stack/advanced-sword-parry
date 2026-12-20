package com.swordparry.parry;

import com.swordparry.SwordParryMod;
import com.swordparry.config.ParryConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

/** Eventos de combate (servidor). Todo se valida aqui, nunca en el cliente. */
@Mod.EventBusSubscriber(modid = SwordParryMod.MODID)
public final class ParryEvents {
    private ParryEvents() {}

    /** Parry perfecto: cancela todo el dano si el golpe cae dentro de la ventana. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ParryManager.ParryData data = ParryManager.get(player);
        if (data == null || !data.blocking) {
            return;
        }
        long now = player.level().getGameTime();
        if (now >= data.windowEnd) {
            return;
        }
        DamageSource source = event.getSource();
        // golpes durante los frames de invulnerabilidad no cuentan (vanilla tambien los ignora)
        if (player.invulnerableTime > 10 || player.isInvulnerableTo(source)) {
            return;
        }
        if (!ParryManager.isParryable(player, source)) {
            return;
        }
        event.setCanceled(true);
        ParryManager.performParry(player, source, data);
    }

    /** Choque comun: fuera de la ventana, con la espada en alto, el dano se reduce. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ParryManager.ParryData data = ParryManager.get(player);
        if (data == null || !data.blocking) {
            return;
        }
        DamageSource source = event.getSource();
        if (!ParryManager.isParryable(player, source)) {
            return;
        }
        double reduction = ParryConfig.COMMON.imperfectReduction.get();
        event.setAmount((float) (event.getAmount() * (1.0D - reduction)));
        ParryManager.performImperfect(player, source, data);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && ServerLifecycleHooks.getCurrentServer() != null) {
            ParryManager.serverTick(ServerLifecycleHooks.getCurrentServer());
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            ParryManager.forget(sp);
        }
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            ParryManager.setBlocking(sp, false);
        }
    }
}
