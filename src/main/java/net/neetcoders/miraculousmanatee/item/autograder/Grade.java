package net.neetcoders.miraculousmanatee.item.autograder;

/**
 * The autograder's verdict.
 *
 * <p>Most of the time the short form is enough: {@code new Grade(87, "Nice.", 0f)}. Use the longer form when you also
 * want to give a reward or have the manatee eat the homework:
 * {@code new Grade(100, "Yum.", 0f, "minecraft:cookie", true)}. The longest form can also confiscate it:
 * {@code new Grade(0, "Confiscated.", 0f, null, false, true)}.
 *
 * @param score               shown as {@code score/100}; nothing stops you going below 0 or above 100
 * @param comment             feedback shown to the player in chat
 * @param explosionPower      0 for no explosion; 4 is about a TNT block (never breaks blocks, capped at 50)
 * @param rewardItemId        id of an item to give the player, e.g. {@code "minecraft:cookie"}; {@code null} or
 *                            {@code ""} for no reward. A misspelled id just gives nothing.
 * @param eatsHomework        {@code true} if the manatee eats the submission (the whole first-slot stack disappears)
 * @param confiscatesHomework {@code true} if the submission is taken out of the first slot and thrown on the ground
 *                            in front of the player (ignored if the homework was eaten)
 */
public record Grade(int score, String comment, float explosionPower, String rewardItemId, boolean eatsHomework,
                    boolean confiscatesHomework) {
    /** Short form: no reward and the homework stays where it is. */
    public Grade(int score, String comment, float explosionPower) {
        this(score, comment, explosionPower, null, false, false);
    }

    /** With a reward and/or eating the homework, but no confiscation. */
    public Grade(int score, String comment, float explosionPower, String rewardItemId, boolean eatsHomework) {
        this(score, comment, explosionPower, rewardItemId, eatsHomework, false);
    }
}
