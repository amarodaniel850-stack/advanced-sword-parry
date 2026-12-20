package com.swordparry.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.swordparry.SwordParryMod;
import com.swordparry.config.ParryConfig;
import com.swordparry.network.BlockStatePacket;
import com.swordparry.network.ModNetwork;
import com.swordparry.parry.ParryUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SwordParryMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientEvents {
    private static boolean lastSent;
    private static boolean handTransformApplied;

    private ClientEvents() {}

    // ------------------------------------------------------------------ entrada

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            lastSent = false;
            ClientParryState.localWant = false;
            ClientParryState.tick();
            return;
        }
        boolean want = mc.screen == null
                && mc.options.keyUse.isDown()
                && mc.player.isAlive()
                && !mc.player.isSpectator()
                && !mc.player.isUsingItem()
                && ClientParryState.lockTicks <= 0
                && ParryUtil.isSword(mc.player.getMainHandItem());
        ClientParryState.localWant = want;
        if (want != lastSent) {
            lastSent = want;
            if (mc.getConnection() != null) {
                ModNetwork.CHANNEL.sendToServer(new BlockStatePacket(want));
            }
        }
        ClientParryState.tick();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        lastSent = false;
        ClientParryState.clear();
    }

    // ------------------------------------------------------------------ mano en primera persona

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (!ParryConfig.CLIENT.handAnimation.get()) {
            return;
        }
        // Con First Person Model el brazo se anima en el cuerpo (ArmPose + swing), no en la mano vanilla.
        if (ParryConfig.CLIENT.firstPersonModelCompat.get() && ModCompat.firstPersonModel()) {
            return;
        }
        float pt = event.getPartialTick();
        float b = Mth.lerp(pt, ClientParryState.prevBlockAnim, ClientParryState.blockAnim);
        float p = ClientParryState.animPulse(pt);
        PoseStack ps = event.getPoseStack();

        if (event.getHand() == InteractionHand.MAIN_HAND) {
            handTransformApplied = false;
            if ((b > 0.001F || p > 0.001F) && ParryUtil.isSword(event.getItemStack())) {
                applyTransform(ps, b, p, false);
                handTransformApplied = true;
            }
        } else if (handTransformApplied) {
            // la transformacion de la mano principal persiste en la pila: se deshace para la mano secundaria
            applyTransform(ps, b, p, true);
            handTransformApplied = false;
        }
    }

    private static void applyTransform(PoseStack ps, float b, float p, boolean inverse) {
        float t1x = -0.18F * b, t1y = 0.10F * b, t1z = -0.10F * b;
        float rz = 15.0F * b;
        float rx1 = -20.0F * b;
        float t2y = 0.05F * p, t2z = -0.22F * p;
        float rx2 = -35.0F * p;
        float ry = 20.0F * p;
        if (!inverse) {
            ps.translate(t1x, t1y, t1z);
            ps.mulPose(Axis.ZP.rotationDegrees(rz));
            ps.mulPose(Axis.XP.rotationDegrees(rx1));
            ps.translate(0.0F, t2y, t2z);
            ps.mulPose(Axis.XP.rotationDegrees(rx2));
            ps.mulPose(Axis.YP.rotationDegrees(ry));
        } else {
            ps.mulPose(Axis.YP.rotationDegrees(-ry));
            ps.mulPose(Axis.XP.rotationDegrees(-rx2));
            ps.translate(0.0F, -t2y, -t2z);
            ps.mulPose(Axis.XP.rotationDegrees(-rx1));
            ps.mulPose(Axis.ZP.rotationDegrees(-rz));
            ps.translate(-t1x, -t1y, -t1z);
        }
    }

    // ------------------------------------------------------------------ tercera persona

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        if (!ClientParryState.isBlocking(player.getId()) || !ParryUtil.isSword(player.getMainHandItem())) {
            return;
        }
        PlayerModel<AbstractClientPlayer> model = event.getRenderer().getModel();
        if (player.getMainArm() == HumanoidArm.RIGHT) {
            model.rightArmPose = HumanoidModel.ArmPose.BLOCK;
        } else {
            model.leftArmPose = HumanoidModel.ArmPose.BLOCK;
        }
    }

    // ------------------------------------------------------------------ flash y FOV

    @SubscribeEvent
    public static void onRenderOverlay(RenderGuiOverlayEvent.Post event) {
        if (event.getOverlay() != VanillaGuiOverlay.CROSSHAIR.type() || !ParryConfig.CLIENT.screenFlash.get()) {
            return;
        }
        float raw = ClientParryState.animRaw(event.getPartialTick());
        if (raw < 0.0F || !ClientParryState.isPerfectAnim()) {
            return;
        }
        float k = (1.0F - raw) * (1.0F - raw);
        int alpha = (int) (0x2A * k);
        if (alpha <= 0) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        int w = event.getWindow().getGuiScaledWidth();
        int h = event.getWindow().getGuiScaledHeight();
        int tint = (alpha << 24) | 0xFFB020;
        int strong = (Math.min(255, alpha * 2) << 24) | 0xFFC030;
        g.fill(0, 0, w, h, tint);
        g.fillGradient(0, 0, w, h / 4, strong, 0x00FFC030);
        g.fillGradient(0, h * 3 / 4, w, h, 0x00FFC030, strong);
    }

    @SubscribeEvent
    public static void onFov(ComputeFovModifierEvent event) {
        if (!ParryConfig.CLIENT.fovKick.get()) {
            return;
        }
        float p = ClientParryState.animPulse(Minecraft.getInstance().getFrameTime());
        if (p > 0.0F) {
            event.setNewFovModifier(event.getNewFovModifier() * (1.0F - 0.06F * p));
        }
    }
}
