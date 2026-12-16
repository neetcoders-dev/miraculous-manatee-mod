package net.neetcoders.miraculousmanatee.item.autograder;

/**
 * THE MANATEE AUTOGRADER'S BRAIN. This is the file to edit.
 *
 * <p>Right-clicking with the Manatee Autograder calls {@link #grade(Submission)} with whatever is in the player's
 * offhand. Whatever {@link Grade} you return is shown in chat, and if its explosion power is above 0 the player
 * explodes (blocks are never damaged).
 *
 * <p>Item ids look like {@code "minecraft:diamond"}. Press F3+H in game to show ids on item tooltips.
 *
 * <p>If this method throws an exception the game does not crash; the player just gets a "the autograder crashed"
 * message. Go wild.
 */
public final class Grader {
    private Grader() {
    }

    public static Grade grade(Submission submission) {
        // Example: an empty offhand. Uncomment to try it.
        // if (submission.count() == 0) {
        //     return new Grade(0, "You turned in nothing.", 0f);
        // }

        // Example: a nether star is a neutron star. Too dense. Explodes.
        // if (submission.itemId().equals("minecraft:nether_star")) {
        //     return new Grade(-1, "You submitted a neutron star.", 4f);
        // }

        // Example: late work.
        // if (submission.dayTime() % 24000 > 13000) {
        //     return new Grade(50, "Submitted after sunset. Late penalty applied.", 0f);
        // }

        return new Grade(87, "Good effort, " + submission.playerName() + ". Needs more manatee.", 0f);
    }
}
