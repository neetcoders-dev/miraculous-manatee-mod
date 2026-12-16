package net.neetcoders.miraculousmanatee.item.autograder;

/**
 * The autograder's verdict.
 *
 * @param score          shown as {@code score/100}; nothing stops you going below 0 or above 100
 * @param comment        feedback shown to the player in chat
 * @param explosionPower 0 for no explosion; 4 is about a TNT block (never breaks blocks, capped at 50)
 */
public record Grade(int score, String comment, float explosionPower) {
}
