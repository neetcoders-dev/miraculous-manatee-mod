package net.neetcoders.miraculousmanatee.item.autograder;

/**
 * THE MANATEE AUTOGRADER'S BRAIN. This is the file to edit.
 *
 * <p>Right-clicking with the Manatee Autograder calls {@link #grade(Submission)} with whatever is in the player's
 * first inventory slot (the leftmost hotbar slot), which can be the autograder itself. Whatever {@link Grade} you
 * return is shown in chat, then the homework is eaten or confiscated (never the autograder, it can't leave the
 * inventory), the reward is given, and finally, if its explosion power is above 0, the player explodes (blocks are
 * never damaged).
 *
 * <p>How it works: the rules below are checked from top to bottom and the <b>first one that matches wins</b>
 * (it {@code return}s straight away). If no special rule matches, the submission gets a normal score, and then a few
 * modifiers change that score one after another.
 *
 * <p>To add a rule, copy one of the {@code if} blocks, change the condition and the {@link Grade}, and put it where
 * you want it in the list (higher up = checked first).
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
        String item = submission.itemId();

        // ---------- Special rules: first match wins ----------

        // Empty first slot.
        if (submission.count() == 0) {
            return new Grade(0, "You turned in nothing.", 0f);
        }

        // The student submitted the autograder to the autograder. It grades itself and blows up.
        if (item.equals("miraculousmanatee:manatee_autograder")) {
            return new Grade(-100, "You submitted the autograder. It graded itself and could not handle the result.",
                    4f);
        }

        // An actual neutron star. Contraband: confiscated and thrown on the floor (where it makes a crater).
        if (item.equals("miraculousmanatee:neutron_star")) {
            return new Grade(0, "Neutron stars are not permitted in the exam hall. Confiscated.", 0f, null, false,
                    true);
        }

        // A nether star is a neutron star. Too dense. Explodes.
        if (item.equals("minecraft:nether_star")) {
            return new Grade(-1, "You submitted a neutron star. The autograder did not survive.", 500f);
        }

        // TNT does what TNT does.
        if (item.equals("minecraft:tnt")) {
            return new Grade(0, "Your submission is explosive. Literally.", 2f);
        }

        // Kelp is the manatee's favourite food. Bribery works. The kelp gets eaten.
        if (item.equals("minecraft:kelp") || item.equals("minecraft:dried_kelp")) {
            return new Grade(100, "Bribery accepted. The manatee ate it.", 0f, null, true);
        }

        // A full stack of 64 identical items is obviously copied. Confiscated (eaten).
        if (submission.count() == 64) {
            return new Grade(0, "Plagiarism detected: 64 identical copies. Confiscated.", 0f, null, true);
        }

        // Dirt.
        if (item.equals("minecraft:dirt")) {
            return new Grade(1, "Bro submitted dirt", 0f);
        }

        // coal nuke
        if (item.equals("minecraft:coal") || item.equals("minecraft:charcoal")) {
            return new Grade(20, "COAL NUKE", 10f);
        }

        // violence
        if (item.contains("sword") || item.contains("bow")) {
            return new Grade(500, "Violence is encouraged", 0f);
        }

        // Books are too long to read.
        if (item.equals("minecraft:writable_book") || item.equals("minecraft:written_book")) {
            return new Grade(40, "Not reading allat.", 10f);
        }

        // A clock.
        if (item.equals("minecraft:clock")) {
            return new Grade(50, "Still late.", 0f);
        }

        // ---------- Normal grading ----------

        // "AI-powered" score: the same item always gets the same score from 0 to 100.
        int score = Math.floorMod(item.hashCode(), 101);
        String comment = "Graded by AMI (Artificial Manatee Intelligence).";

        // ---------- Modifiers: every one that matches is applied, in this order ----------

        // Submitted from the Nether: bonus points.
        if (submission.dimension().equals("minecraft:the_nether")) {
            score = score + 10;
            comment = comment + " Submitted from the Nether: your work is fire.";
        }

        // Rain: the homework got wet, half the points are gone.
        if (submission.isRaining()) {
            score = score / 2;
            comment = comment + " Your homework got wet.";
        }

        // After sunset counts as late.
        if (isLate(submission)) {
            score = score - 20;
            comment = comment + " Late penalty applied.";
        }

        // Low health (2 hearts or less): sympathy, but no extra points.
        if (submission.health() <= 4) {
            comment = comment + " Low HP. Extension granted.";
        }

        // The grading curve. DELIBERATELY BROKEN, DO NOT FIX: scores above 75 "overflow" and wrap around to
        // negative. That is the joke. It must stay.
        if (score > 75) {
            score = score - 100; // curve overflow
            comment = comment + " Curved.";
        }

        if (item.equals("minecraft:bucket")) {
            score = 67;
        }

        // ---------- Rewards ----------

        String reward = null;
        if (score == 67) {
            reward = "minecraft:saddle";
            comment = "SIX SEVENNNN";
        } else if (score >= 0) {
            reward = "minecraft:cookie";
        } else {
            reward = "minecraft:dirt";
        }

        return new Grade(score, comment, 0f, reward, false);
    }

    /** True after sunset (day time past 13000 ticks). */
    private static boolean isLate(Submission submission) {
        return submission.dayTime() % 24000 > 13000;
    }
}
