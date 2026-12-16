package net.neetcoders.miraculousmanatee.item;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neetcoders.miraculousmanatee.item.autograder.Grade;
import net.neetcoders.miraculousmanatee.item.autograder.Grader;
import net.neetcoders.miraculousmanatee.item.autograder.Submission;

/**
 * Grades whatever is in the player's offhand. The grading itself is in {@link Grader}; this class only gathers the
 * {@link Submission}, then shows and applies the {@link Grade}.
 */
public class ManateeAutograderItem extends Item {
    private static final int COOLDOWN_TICKS = 20;
    /** Big explosions scan a huge area for entities and can freeze the server, so the grade is capped. */
    private static final float MAX_EXPLOSION_POWER = 50f;

    public ManateeAutograderItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack autograder = player.getItemInHand(hand);
        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);

        if (!level.isClientSide()) {
            ItemStack offhand = player.getOffhandItem();
            Submission submission = new Submission(
                    BuiltInRegistries.ITEM.getKey(offhand.getItem()).toString(),
                    offhand.getCount(),
                    player.getName().getString(),
                    level.isRaining(),
                    level.getDayTime());

            Grade grade;
            try {
                grade = Grader.grade(submission);
            } catch (RuntimeException e) {
                player.sendSystemMessage(Component.translatable("miraculousmanatee.autograder.crashed", e.toString()));
                return InteractionResultHolder.fail(autograder);
            }

            if (grade == null) {
                player.sendSystemMessage(Component.translatable("miraculousmanatee.autograder.no_grade"));
                return InteractionResultHolder.fail(autograder);
            }

            String comment = grade.comment() == null ? "" : grade.comment();
            player.sendSystemMessage(Component.translatable("miraculousmanatee.autograder.result", grade.score(),
                    comment));

            float power = Math.min(grade.explosionPower(), MAX_EXPLOSION_POWER);
            if (power > 0) {
                // Null source so the player is not excluded from their own explosion.
                level.explode(null, player.getX(), player.getY(), player.getZ(), power,
                        Level.ExplosionInteraction.NONE);
            }
        }

        return InteractionResultHolder.sidedSuccess(autograder, level.isClientSide());
    }
}
