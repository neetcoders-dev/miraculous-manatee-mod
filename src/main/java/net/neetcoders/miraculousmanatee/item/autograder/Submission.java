package net.neetcoders.miraculousmanatee.item.autograder;

/**
 * What the player turned in: whatever was in their first inventory slot (the leftmost hotbar slot) when they used
 * the Manatee Autograder. That can be the autograder itself.
 *
 * @param itemId     the item's id, e.g. {@code "minecraft:diamond"} or {@code "miraculousmanatee:manatee_autograder"};
 *                   {@code "minecraft:air"} for an empty slot
 * @param count      how many of that item (0 for an empty slot)
 * @param playerName the player's name
 * @param isRaining  whether it is raining in the player's world
 * @param dayTime    the world's day time in ticks (0 = sunrise, 6000 = noon, 12000 = sunset, 18000 = midnight;
 *                   keeps counting up past 24000, so use {@code dayTime % 24000} for the time of day)
 * @param dimension  the id of the dimension the player is in, e.g. {@code "minecraft:overworld"},
 *                   {@code "minecraft:the_nether"}, {@code "minecraft:the_end"}
 * @param health     the player's health (20 = full, every heart is 2)
 */
public record Submission(String itemId, int count, String playerName, boolean isRaining, long dayTime,
                         String dimension, float health) {
}
