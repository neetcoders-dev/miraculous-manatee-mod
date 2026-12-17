package net.neetcoders.miraculousmanatee.client.terms;

import net.minecraft.client.Minecraft;
import net.neetcoders.miraculousmanatee.MiraculousManateeMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Opens the {@link TermsOfServiceScreen} every time the player joins a world or server. */
@EventBusSubscriber(modid = MiraculousManateeMod.MOD_ID, value = Dist.CLIENT)
public final class TermsOfService {
    /** Set on join; the screen opens on the first tick with no other screen (the loading screen) in the way. */
    private static boolean pending;

    private TermsOfService() {
    }

    @SubscribeEvent
    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        pending = true;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!pending) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            pending = false;
        } else if (minecraft.screen == null) {
            pending = false;
            minecraft.setScreen(new TermsOfServiceScreen());
        }
    }
}
