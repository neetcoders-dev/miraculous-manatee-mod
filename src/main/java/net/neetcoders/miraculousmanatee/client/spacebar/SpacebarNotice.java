package net.neetcoders.miraculousmanatee.client.spacebar;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neetcoders.miraculousmanatee.MiraculousManateeMod;
import net.neetcoders.miraculousmanatee.config.ModClientConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

/**
 * The spacebar notice: a HUD image that stays on screen until the player either gives up jumping
 * ({@code /disable_spacebar}) or solves a differential equation ({@code /remove_notice}). Both choices are saved in
 * the client config, so they survive restarts. The HUD layer itself is registered in
 * {@code ClientEventHandlers#onRegisterGuiLayers}.
 */
@EventBusSubscriber(modid = MiraculousManateeMod.MOD_ID, value = Dist.CLIENT)
public final class SpacebarNotice {
    public static final ResourceLocation LAYER_ID = MiraculousManateeMod.id("spacebar_notice");
    private static final ResourceLocation TEXTURE = MiraculousManateeMod.id("textures/gui/spacebar_notice.png");
    private static final int TEXTURE_WIDTH = 512;
    private static final int TEXTURE_HEIGHT = 256;
    private static final int TOP_MARGIN = 4;

    /**
     * Set by {@code /remove_notice}, consumed on the next client tick. Opening the quiz straight from the command
     * would race the chat screen closing itself after the command runs.
     */
    private static boolean quizPending;

    private SpacebarNotice() {
    }

    /** HUD layer: the notice image, top-centre, half the screen wide at a 2:1 aspect ratio. */
    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui || minecraft.player == null || ModClientConfig.SPACEBAR_NOTICE_HIDDEN.get()) {
            return;
        }

        int width = graphics.guiWidth() / 2;
        int height = width * TEXTURE_HEIGHT / TEXTURE_WIDTH;
        int x = (graphics.guiWidth() - width) / 2;

        RenderSystem.enableBlend();
        graphics.blit(TEXTURE, x, TOP_MARGIN, width, height, 0, 0, TEXTURE_WIDTH, TEXTURE_HEIGHT, TEXTURE_WIDTH,
                TEXTURE_HEIGHT);
        RenderSystem.disableBlend();
    }

    /** Called by the quiz screen on a correct answer. */
    public static void hideNoticeForever() {
        ModClientConfig.SPACEBAR_NOTICE_HIDDEN.set(true);
        ModClientConfig.SPACEBAR_NOTICE_HIDDEN.save();
    }

    @SubscribeEvent
    public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("disable_spacebar").executes(context -> {
            ModClientConfig.SPACEBAR_NOTICE_HIDDEN.set(true);
            ModClientConfig.SPACEBAR_DISABLED.set(true);
            ModClientConfig.SPACEBAR_DISABLED.save();
            context.getSource().sendSystemMessage(Component.translatable("miraculousmanatee.spacebar.disabled"));
            return 1;
        }));
        event.getDispatcher().register(Commands.literal("remove_notice").executes(context -> {
            if (ModClientConfig.SPACEBAR_NOTICE_HIDDEN.get()) {
                context.getSource().sendSystemMessage(
                        Component.translatable("miraculousmanatee.spacebar.already_hidden"));
            } else {
                quizPending = true;
            }
            return 1;
        }));
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!quizPending) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            quizPending = false;
        } else if (minecraft.screen == null) {
            quizPending = false;
            minecraft.setScreen(new DiffEqQuizScreen());
        }
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (ModClientConfig.SPACEBAR_DISABLED.get()) {
            event.getInput().jumping = false;
        }
    }
}
