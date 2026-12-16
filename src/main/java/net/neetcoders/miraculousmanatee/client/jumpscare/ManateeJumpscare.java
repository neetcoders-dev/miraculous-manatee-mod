package net.neetcoders.miraculousmanatee.client.jumpscare;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.neetcoders.miraculousmanatee.MiraculousManateeMod;
import net.neetcoders.miraculousmanatee.config.ModClientConfig;
import net.neetcoders.miraculousmanatee.registry.ModSounds;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Every {@code jumpscareIntervalSeconds} of unpaused play, flashes a full-screen manatee for one second and screams.
 * The HUD layer is registered in {@code ClientEventHandlers#onRegisterGuiLayers}, above the spacebar notice.
 */
@EventBusSubscriber(modid = MiraculousManateeMod.MOD_ID, value = Dist.CLIENT)
public final class ManateeJumpscare {
    public static final ResourceLocation LAYER_ID = MiraculousManateeMod.id("manatee_jumpscare");
    private static final ResourceLocation TEXTURE = MiraculousManateeMod.id("textures/gui/manatee_jumpscare.png");
    private static final int TEXTURE_SIZE = 512;
    private static final int SCARE_DURATION_TICKS = 20;
    private static final int TICKS_PER_SECOND = 20;

    private static int ticksSinceLastScare;
    private static int scareTicksLeft;

    private ManateeJumpscare() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        int intervalSeconds = ModClientConfig.JUMPSCARE_INTERVAL_SECONDS.get();
        if (intervalSeconds <= 0 || minecraft.player == null || minecraft.level == null) {
            ticksSinceLastScare = 0;
            scareTicksLeft = 0;
            return;
        }
        if (minecraft.isPaused()) {
            return;
        }

        if (scareTicksLeft > 0) {
            scareTicksLeft--;
            return;
        }

        ticksSinceLastScare++;
        if (ticksSinceLastScare >= intervalSeconds * TICKS_PER_SECOND) {
            ticksSinceLastScare = 0;
            scareTicksLeft = SCARE_DURATION_TICKS;
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.MANATEE_JUMPSCARE.get(), 1.0f, 1.0f));
        }
    }

    /** HUD layer: the jumpscare image stretched over the whole screen while a scare is running. */
    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        if (scareTicksLeft <= 0) {
            return;
        }
        graphics.blit(TEXTURE, 0, 0, graphics.guiWidth(), graphics.guiHeight(), 0, 0, TEXTURE_SIZE, TEXTURE_SIZE,
                TEXTURE_SIZE, TEXTURE_SIZE);
    }
}
