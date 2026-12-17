package net.neetcoders.miraculousmanatee.item;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.neetcoders.miraculousmanatee.MiraculousManateeMod;
import net.neetcoders.miraculousmanatee.config.ModServerConfig;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Surprise pop quizzes. Every {@code popQuiz.intervalMinutes} (give or take half of that, so nobody can predict it)
 * every player sees "POP QUIZ" on screen, and {@value #WARNING_TICKS} ticks later the Manatee Autograder grades their
 * first inventory slot exactly as if they had right-clicked it: same {@code Grader}, same explosions.
 */
@EventBusSubscriber(modid = MiraculousManateeMod.MOD_ID)
public final class PopQuiz {
    /** Time between the warning and the grading: long enough to panic, short enough to fail. */
    private static final int WARNING_TICKS = 60;
    private static final int TICKS_PER_MINUTE = 20 * 60;
    private static final RandomSource RANDOM = RandomSource.create();

    /** Ticks until the next warning; -1 means "pick a new time". */
    private static int ticksUntilQuiz = -1;
    /** Ticks until the warned players get graded; -1 when no quiz is running. */
    private static int ticksUntilGrading = -1;

    private PopQuiz() {
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        int intervalMinutes = ModServerConfig.POP_QUIZ_INTERVAL_MINUTES.get();
        if (intervalMinutes <= 0) {
            ticksUntilQuiz = -1;
            ticksUntilGrading = -1;
            return;
        }

        if (ticksUntilGrading >= 0 && --ticksUntilGrading < 0) {
            for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
                if (canTakeQuiz(player)) {
                    ManateeAutograderItem.gradeFirstSlot(player);
                }
            }
        }

        if (ticksUntilQuiz < 0) {
            int interval = intervalMinutes * TICKS_PER_MINUTE;
            ticksUntilQuiz = interval / 2 + RANDOM.nextInt(interval + 1);
        }
        if (--ticksUntilQuiz <= 0) {
            ticksUntilQuiz = -1;
            ticksUntilGrading = WARNING_TICKS;
            for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
                if (canTakeQuiz(player)) {
                    announce(player);
                }
            }
        }
    }

    private static boolean canTakeQuiz(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator();
    }

    private static void announce(ServerPlayer player) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(5, WARNING_TICKS, 10));
        player.connection.send(new ClientboundSetTitleTextPacket(
                Component.translatable("miraculousmanatee.pop_quiz.title")));
        player.connection.send(new ClientboundSetSubtitleTextPacket(
                Component.translatable("miraculousmanatee.pop_quiz.subtitle")));
        player.playNotifySound(SoundEvents.BELL_BLOCK, SoundSource.MASTER, 1.0f, 1.0f);
    }
}
