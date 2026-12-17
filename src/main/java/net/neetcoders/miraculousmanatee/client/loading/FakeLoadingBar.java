package net.neetcoders.miraculousmanatee.client.loading;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.neetcoders.miraculousmanatee.MiraculousManateeMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.lwjgl.glfw.GLFW;

import java.util.Random;

/**
 * Opening your inventory shows a manatee loading bar first. It races to 99%, then sits there for a while, then the
 * inventory appears. Clicks and keys are ignored while it "loads" (Escape still closes the screen).
 */
@EventBusSubscriber(modid = MiraculousManateeMod.MOD_ID, value = Dist.CLIENT)
public final class FakeLoadingBar {
    private static final long MIN_DURATION_MS = 1500;
    private static final long MAX_DURATION_MS = 3000;
    /** Fraction of the loading time spent getting to 99%; the rest is spent stuck at 99%. */
    private static final float RUSH_FRACTION = 0.5f;
    private static final long MESSAGE_CHANGE_MS = 700;
    private static final int MESSAGE_COUNT = 5;
    private static final int BAR_WIDTH = 160;
    private static final int BAR_HEIGHT = 10;
    private static final Random RANDOM = new Random();

    /** The screen currently "loading", so resizing the window doesn't start it again. */
    private static Screen loadingScreen;
    private static long startMs;
    private static long durationMs;

    private FakeLoadingBar() {
    }

    private static boolean isInventory(Screen screen) {
        return screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen;
    }

    private static boolean isLoading(Screen screen) {
        return screen == loadingScreen && Util.getMillis() - startMs < durationMs;
    }

    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post event) {
        Screen screen = event.getScreen();
        if (isInventory(screen) && screen != loadingScreen) {
            loadingScreen = screen;
            startMs = Util.getMillis();
            durationMs = MIN_DURATION_MS + (long) (RANDOM.nextDouble() * (MAX_DURATION_MS - MIN_DURATION_MS));
        }
    }

    @SubscribeEvent
    public static void onRender(ScreenEvent.Render.Post event) {
        Screen screen = event.getScreen();
        if (!isLoading(screen)) {
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();
        Font font = Minecraft.getInstance().font;
        long elapsed = Util.getMillis() - startMs;
        int percent = percentFor(elapsed);

        int width = screen.width;
        int height = screen.height;
        int barLeft = (width - BAR_WIDTH) / 2;
        int barTop = height / 2;

        graphics.pose().pushPose();
        // Above the inventory's items and tooltips.
        graphics.pose().translate(0, 0, 500);
        graphics.fill(0, 0, width, height, 0xF0101820);
        graphics.drawCenteredString(font, Component.translatable("miraculousmanatee.loading.title"), width / 2,
                barTop - 30, 0xFFFFFF);
        graphics.fill(barLeft - 1, barTop - 1, barLeft + BAR_WIDTH + 1, barTop + BAR_HEIGHT + 1, 0xFFAAAAAA);
        graphics.fill(barLeft, barTop, barLeft + BAR_WIDTH, barTop + BAR_HEIGHT, 0xFF000000);
        graphics.fill(barLeft, barTop, barLeft + BAR_WIDTH * percent / 100, barTop + BAR_HEIGHT, 0xFF6FA8DC);
        graphics.drawCenteredString(font, percent + "%", width / 2, barTop + BAR_HEIGHT + 6, 0xFFFFFF);
        int message = (int) ((elapsed / MESSAGE_CHANGE_MS) % MESSAGE_COUNT);
        graphics.drawCenteredString(font, Component.translatable("miraculousmanatee.loading.message." + message),
                width / 2, barTop + BAR_HEIGHT + 20, 0xAAAAAA);
        graphics.pose().popPose();
    }

    /** Races to 99% (fast at first, slowing down), then stays at 99% until the time is up. */
    private static int percentFor(long elapsedMs) {
        float t = (float) elapsedMs / (durationMs * RUSH_FRACTION);
        if (t >= 1) {
            return 99;
        }
        float eased = 1 - (1 - t) * (1 - t);
        return Math.min(99, (int) (eased * 99));
    }

    // ---------- Ignore input while loading ----------

    private static void block(Screen screen, ICancellableEvent event) {
        if (isLoading(screen)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onMousePressed(ScreenEvent.MouseButtonPressed.Pre event) {
        block(event.getScreen(), event);
    }

    @SubscribeEvent
    public static void onMouseReleased(ScreenEvent.MouseButtonReleased.Pre event) {
        block(event.getScreen(), event);
    }

    @SubscribeEvent
    public static void onMouseDragged(ScreenEvent.MouseDragged.Pre event) {
        block(event.getScreen(), event);
    }

    @SubscribeEvent
    public static void onMouseScrolled(ScreenEvent.MouseScrolled.Pre event) {
        block(event.getScreen(), event);
    }

    @SubscribeEvent
    public static void onKeyPressed(ScreenEvent.KeyPressed.Pre event) {
        // Escape still works, so you can at least give up.
        if (event.getKeyCode() != GLFW.GLFW_KEY_ESCAPE) {
            block(event.getScreen(), event);
        }
    }

    @SubscribeEvent
    public static void onCharTyped(ScreenEvent.CharacterTyped.Pre event) {
        block(event.getScreen(), event);
    }
}
