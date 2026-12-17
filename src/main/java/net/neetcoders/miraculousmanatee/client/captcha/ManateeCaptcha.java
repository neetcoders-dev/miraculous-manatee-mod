package net.neetcoders.miraculousmanatee.client.captcha;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.neetcoders.miraculousmanatee.MiraculousManateeMod;
import net.neetcoders.miraculousmanatee.client.jumpscare.JumpscareImages;
import net.neetcoders.miraculousmanatee.config.ModClientConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.Random;

/**
 * Sometimes ({@code chestCaptchaChancePercent}) swaps a chest, barrel or shulker box screen for a
 * {@link ManateeCaptchaScreen} first. Passing it opens the real screen; failing or pressing Escape closes the chest.
 */
@EventBusSubscriber(modid = MiraculousManateeMod.MOD_ID, value = Dist.CLIENT)
public final class ManateeCaptcha {
    private static final Random RANDOM = new Random();

    /** The real screen the CAPTCHA just let through, so it isn't intercepted a second time. */
    private static Screen approved;

    private ManateeCaptcha() {
    }

    /** Called by the CAPTCHA screen when the player passes: opens the real chest screen. */
    static void approve(Screen original) {
        approved = original;
    }

    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        Screen screen = event.getNewScreen();
        if (!(screen instanceof ContainerScreen || screen instanceof ShulkerBoxScreen)) {
            return;
        }
        if (screen == approved) {
            approved = null;
            return;
        }
        int chance = ModClientConfig.CHEST_CAPTCHA_CHANCE_PERCENT.get();
        // The manatee squares are the jumpscare images, so there is no CAPTCHA without them.
        if (chance <= 0 || JumpscareImages.INSTANCE.count() == 0 || RANDOM.nextInt(100) >= chance) {
            return;
        }
        event.setNewScreen(new ManateeCaptchaScreen(screen));
    }
}
