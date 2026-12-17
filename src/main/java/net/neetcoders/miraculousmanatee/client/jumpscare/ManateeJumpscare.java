package net.neetcoders.miraculousmanatee.client.jumpscare;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neetcoders.miraculousmanatee.MiraculousManateeMod;
import net.neetcoders.miraculousmanatee.config.ModClientConfig;
import net.neetcoders.miraculousmanatee.registry.ModSounds;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

import java.util.Random;

/**
 * Flashes a random full-screen jumpscare image for one second and screams. How often is set by
 * {@code jumpscareIntervalSeconds} (0 = off) or, with {@code jumpscareRandomInterval}, a random 1 to 15 seconds.
 * Images come from {@link JumpscareImages}. The {@code /jumpscare} client command changes the settings in game.
 * The HUD layer is registered in {@code ClientEventHandlers#onRegisterGuiLayers}, above the spacebar notice.
 */
@EventBusSubscriber(modid = MiraculousManateeMod.MOD_ID, value = Dist.CLIENT)
public final class ManateeJumpscare {
    public static final ResourceLocation LAYER_ID = MiraculousManateeMod.id("manatee_jumpscare");
    private static final int SCARE_DURATION_TICKS = 20;
    private static final int TICKS_PER_SECOND = 20;
    private static final int RANDOM_MIN_SECONDS = 1;
    private static final int RANDOM_MAX_SECONDS = 15;
    /** Interval used when {@code /jumpscare random} turns jumpscares on from off. */
    private static final int DEFAULT_INTERVAL_SECONDS = 30;
    private static final Random RANDOM = new Random();

    /** Ticks left before the next scare; -1 means "pick a new wait on the next tick". */
    private static int ticksUntilScare = -1;
    private static int scareTicksLeft;
    private static JumpscareImages.Image currentImage;

    private ManateeJumpscare() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            ticksUntilScare = -1;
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

        int intervalSeconds = ModClientConfig.JUMPSCARE_INTERVAL_SECONDS.get();
        if (intervalSeconds <= 0) {
            ticksUntilScare = -1;
            return;
        }

        int longestWait = maxWaitTicks(intervalSeconds);
        if (ticksUntilScare < 0) {
            ticksUntilScare = nextWaitTicks(intervalSeconds);
        } else if (ticksUntilScare > longestWait) {
            // The settings were lowered (e.g. in the config screen): don't keep waiting on the old, longer timer.
            ticksUntilScare = longestWait;
        }

        ticksUntilScare--;
        if (ticksUntilScare <= 0) {
            scare();
        }
    }

    /** Starts a scare right now and schedules the next one. */
    public static void scare() {
        currentImage = JumpscareImages.INSTANCE.pick();
        scareTicksLeft = SCARE_DURATION_TICKS;
        ticksUntilScare = -1;
        Minecraft.getInstance().getSoundManager()
                .play(SimpleSoundInstance.forUI(ModSounds.MANATEE_JUMPSCARE.get(), 1.0f, 1.0f));
    }

    private static boolean isRandom() {
        return ModClientConfig.JUMPSCARE_RANDOM_INTERVAL.get();
    }

    private static int nextWaitTicks(int intervalSeconds) {
        if (isRandom()) {
            int min = RANDOM_MIN_SECONDS * TICKS_PER_SECOND;
            int max = RANDOM_MAX_SECONDS * TICKS_PER_SECOND;
            return min + RANDOM.nextInt(max - min + 1);
        }
        return intervalSeconds * TICKS_PER_SECOND;
    }

    private static int maxWaitTicks(int intervalSeconds) {
        return (isRandom() ? RANDOM_MAX_SECONDS : intervalSeconds) * TICKS_PER_SECOND;
    }

    /**
     * HUD layer: the current image scaled to cover the whole screen, keeping its shape (the edges that don't fit are
     * cropped, like a phone wallpaper). Works for any image size.
     */
    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        JumpscareImages.Image image = currentImage;
        if (scareTicksLeft <= 0 || image == null) {
            return;
        }
        int screenWidth = graphics.guiWidth();
        int screenHeight = graphics.guiHeight();
        float scale = Math.max((float) screenWidth / image.width(), (float) screenHeight / image.height());
        int visibleWidth = Math.min(image.width(), Math.round(screenWidth / scale));
        int visibleHeight = Math.min(image.height(), Math.round(screenHeight / scale));
        float u = (image.width() - visibleWidth) / 2f;
        float v = (image.height() - visibleHeight) / 2f;

        RenderSystem.enableBlend();
        graphics.blit(image.texture(), 0, 0, screenWidth, screenHeight, u, v, visibleWidth, visibleHeight,
                image.width(), image.height());
        RenderSystem.disableBlend();
    }

    // ---------- /jumpscare command ----------

    @SubscribeEvent
    public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("jumpscare")
                .executes(ManateeJumpscare::status)
                .then(Commands.literal("interval")
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 3600))
                                .executes(context -> {
                                    int seconds = IntegerArgumentType.getInteger(context, "seconds");
                                    setSettings(seconds, false);
                                    return status(context);
                                })))
                .then(Commands.literal("random").executes(context -> {
                    int interval = ModClientConfig.JUMPSCARE_INTERVAL_SECONDS.get();
                    setSettings(interval > 0 ? interval : DEFAULT_INTERVAL_SECONDS, true);
                    return status(context);
                }))
                .then(Commands.literal("off").executes(context -> {
                    setSettings(0, ModClientConfig.JUMPSCARE_RANDOM_INTERVAL.get());
                    return status(context);
                }))
                .then(Commands.literal("now").executes(context -> {
                    scare();
                    return 1;
                })));
    }

    private static void setSettings(int intervalSeconds, boolean random) {
        ModClientConfig.JUMPSCARE_INTERVAL_SECONDS.set(intervalSeconds);
        ModClientConfig.JUMPSCARE_RANDOM_INTERVAL.set(random);
        ModClientConfig.JUMPSCARE_RANDOM_INTERVAL.save();
        ticksUntilScare = -1;
    }

    private static int status(CommandContext<CommandSourceStack> context) {
        int interval = ModClientConfig.JUMPSCARE_INTERVAL_SECONDS.get();
        Component timing;
        if (interval <= 0) {
            timing = Component.translatable("miraculousmanatee.jumpscare.command.off");
        } else if (isRandom()) {
            timing = Component.translatable("miraculousmanatee.jumpscare.command.random", RANDOM_MIN_SECONDS,
                    RANDOM_MAX_SECONDS);
        } else {
            timing = Component.translatable("miraculousmanatee.jumpscare.command.fixed", interval);
        }
        context.getSource().sendSystemMessage(Component.translatable("miraculousmanatee.jumpscare.command.status",
                timing, JumpscareImages.INSTANCE.count()));
        return 1;
    }
}
