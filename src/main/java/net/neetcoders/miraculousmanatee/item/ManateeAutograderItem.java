package net.neetcoders.miraculousmanatee.item;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neetcoders.miraculousmanatee.item.autograder.Grade;
import net.neetcoders.miraculousmanatee.item.autograder.Grader;
import net.neetcoders.miraculousmanatee.item.autograder.Submission;

/**
 * Grades whatever is in the player's other hand (usually the offhand). The grading itself is in {@link Grader};
 * this class only gathers the {@link Submission}, then shows and applies the {@link Grade}: chat message, eaten
 * homework and reward, explosion.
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
            // The submission is whatever is in the other hand, so the autograder never grades itself.
            InteractionHand submissionHand = hand == InteractionHand.MAIN_HAND
                    ? InteractionHand.OFF_HAND
                    : InteractionHand.MAIN_HAND;
            ItemStack submitted = player.getItemInHand(submissionHand);
            Submission submission = new Submission(
                    BuiltInRegistries.ITEM.getKey(submitted.getItem()).toString(),
                    submitted.getCount(),
                    player.getName().getString(),
                    level.isRaining(),
                    level.getDayTime(),
                    level.dimension().location().toString(),
                    player.getHealth());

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

            if (grade.eatsHomework() && !submitted.isEmpty()) {
                player.setItemInHand(submissionHand, ItemStack.EMPTY);
            }

            giveReward(player, grade.rewardItemId());

            float power = Math.min(grade.explosionPower(), MAX_EXPLOSION_POWER);
            if (power > 0) {
                // Null source so the player is not excluded from their own explosion.
                level.explode(null, player.getX(), player.getY(), player.getZ(), power,
                        Level.ExplosionInteraction.NONE);
            }
        }

        return InteractionResultHolder.sidedSuccess(autograder, level.isClientSide());
    }

    /** Gives one of {@code itemId}, dropping it at the player if the inventory is full. Unknown ids give nothing. */
    private static void giveReward(Player player, String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return;
        }
        ResourceLocation id = ResourceLocation.tryParse(itemId.trim());
        Item item = id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        if (item == null || item == Items.AIR) {
            player.sendSystemMessage(Component.translatable("miraculousmanatee.autograder.unknown_reward", itemId));
            return;
        }

        ItemStack reward = new ItemStack(item);
        player.sendSystemMessage(Component.translatable("miraculousmanatee.autograder.reward",
                reward.getHoverName()));
        if (!player.getInventory().add(reward)) {
            player.drop(reward, false);
        }
    }
}
