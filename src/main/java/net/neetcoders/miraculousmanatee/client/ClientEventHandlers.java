package net.neetcoders.miraculousmanatee.client;

import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neetcoders.miraculousmanatee.MiraculousManateeMod;
import net.neetcoders.miraculousmanatee.client.jumpscare.JumpscareImages;
import net.neetcoders.miraculousmanatee.client.jumpscare.ManateeJumpscare;
import net.neetcoders.miraculousmanatee.client.renderer.EvilManateeRenderer;
import net.neetcoders.miraculousmanatee.client.renderer.ManateeRenderer;
import net.neetcoders.miraculousmanatee.client.renderer.PenguinRenderer;
import net.neetcoders.miraculousmanatee.client.spacebar.SpacebarNotice;
import net.neetcoders.miraculousmanatee.config.ModClientConfig;
import net.neetcoders.miraculousmanatee.registry.ModEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

@EventBusSubscriber(modid = MiraculousManateeMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientEventHandlers {
    private ClientEventHandlers() {
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.MANATEE.get(), ManateeRenderer::new);
        event.registerEntityRenderer(ModEntities.PENGUIN.get(), PenguinRenderer::new);
        event.registerEntityRenderer(ModEntities.EVIL_MANATEE.get(), EvilManateeRenderer::new);
        if (ModClientConfig.RENDER_BLUBBER_PROJECTILE.get()) {
            event.registerEntityRenderer(ModEntities.BLUBBER_PROJECTILE.get(), ThrownItemRenderer::new);
        }
    }

    /** HUD overlays. Each registerAboveAll call stacks on top of the previous one. */
    @SubscribeEvent
    public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(SpacebarNotice.LAYER_ID, SpacebarNotice::render);
        event.registerAboveAll(ManateeJumpscare.LAYER_ID, ManateeJumpscare::render);
    }

    /** Rescans the jumpscare images on every resource reload (game start, F3+T, resource pack changes). */
    @SubscribeEvent
    public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(JumpscareImages.INSTANCE);
    }
}
