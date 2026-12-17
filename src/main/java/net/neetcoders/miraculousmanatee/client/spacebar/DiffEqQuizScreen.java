package net.neetcoders.miraculousmanatee.client.spacebar;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Locale;

/**
 * Opened by {@code /remove_notice} and {@code /restore_jump}; a correct answer does whatever its {@link Purpose} says.
 * Every two wrong answers make the questions harder, and after a few wrong answers the screen starts giving
 * (unhelpful) hints.
 */
public class DiffEqQuizScreen extends Screen {
    private static final int BOX_WIDTH = 200;
    private static final int TEXT_COLOR = 0xFFFFFF;
    private static final int ERROR_COLOR = 0xFF5555;
    private static final int HINT_COLOR = 0xFFFF55;
    private static final int ATTEMPTS_COLOR = 0xAAAAAA;
    /** The equation is drawn this much bigger than normal text, like a LaTeX display equation. */
    private static final float EQUATION_SCALE = 1.75f;
    private static final int HINTS_AFTER = 3;
    private static final int WRONG_HINT_AFTER = 8;
    private static final String[] UNHELPFUL_HINTS = {
            "miraculousmanatee.spacebar.quiz.hint.not_42",
            "miraculousmanatee.spacebar.quiz.hint.integrate",
            "miraculousmanatee.spacebar.quiz.hint.manatee_knows",
            "miraculousmanatee.spacebar.quiz.hint.ask_a_physicist",
    };

    /** What the quiz unlocks. Each purpose has its own title, prompt and success message in the lang file. */
    public enum Purpose {
        /** {@code /remove_notice}: hides the notice until the player next joins a world. */
        REMOVE_NOTICE("miraculousmanatee.spacebar.quiz.title", "miraculousmanatee.spacebar.quiz.prompt",
                "miraculousmanatee.spacebar.quiz.correct"),
        /** {@code /restore_jump}: undoes {@code /disable_spacebar}. */
        RESTORE_JUMP("miraculousmanatee.spacebar.restore.title", "miraculousmanatee.spacebar.restore.prompt",
                "miraculousmanatee.spacebar.restore.correct");

        private final String titleKey;
        private final String promptKey;
        private final String correctKey;

        Purpose(String titleKey, String promptKey, String correctKey) {
            this.titleKey = titleKey;
            this.promptKey = promptKey;
            this.correctKey = correctKey;
        }

        private void onSolved() {
            switch (this) {
                case REMOVE_NOTICE -> SpacebarNotice.hideNotice();
                case RESTORE_JUMP -> SpacebarNotice.restoreJump();
            }
        }
    }

    private final Purpose purpose;
    private DiffEqGenerator.Question question = DiffEqGenerator.next();
    private EditBox answerBox;
    private Component status = Component.empty();
    private int wrongAttempts;

    public DiffEqQuizScreen(Purpose purpose) {
        super(Component.translatable(purpose.titleKey));
        this.purpose = purpose;
    }

    @Override
    protected void init() {
        int left = (width - BOX_WIDTH) / 2;
        int top = height / 2;

        answerBox = new EditBox(font, left, top, BOX_WIDTH, 20,
                Component.translatable("miraculousmanatee.spacebar.quiz.answer_hint"));
        answerBox.setHint(Component.translatable("miraculousmanatee.spacebar.quiz.answer_hint"));
        answerBox.setMaxLength(32);
        addRenderableWidget(answerBox);

        addRenderableWidget(Button.builder(Component.translatable("miraculousmanatee.spacebar.quiz.submit"),
                button -> submit()).bounds(left, top + 26, BOX_WIDTH, 20).build());

        setInitialFocus(answerBox);
    }

    private void submit() {
        String input = answerBox.getValue();
        if (question.isCorrect(input)) {
            purpose.onSolved();
            if (minecraft.player != null) {
                minecraft.player.displayClientMessage(
                        Component.translatable(purpose.correctKey), false);
            }
            onClose();
            return;
        }

        wrongAttempts++;
        status = wrongAnswerMessage(input);
        question = DiffEqGenerator.next(Math.min(wrongAttempts / 2, DiffEqGenerator.MAX_DIFFICULTY));
        answerBox.setValue("");
    }

    /** A few special answers get their own reply. They still count as wrong. */
    private static Component wrongAnswerMessage(String input) {
        String answer = input.trim().toLowerCase(Locale.ROOT);
        if (answer.isEmpty()) {
            return Component.translatable("miraculousmanatee.spacebar.quiz.blank");
        }
        if (answer.equals("42")) {
            return Component.translatable("miraculousmanatee.spacebar.quiz.forty_two");
        }
        if (answer.equals("manatee")) {
            return Component.translatable("miraculousmanatee.spacebar.quiz.manatee");
        }
        return Component.translatable("miraculousmanatee.spacebar.quiz.wrong");
    }

    /** Nothing at first, then useless hints, then a confidently wrong one. */
    private Component hint() {
        if (wrongAttempts >= WRONG_HINT_AFTER) {
            if (question.isWordQuestion()) {
                return Component.translatable("miraculousmanatee.spacebar.quiz.hint.word");
            }
            // DELIBERATELY WRONG: the "+ 1" is an intentional off-by-one. The hint is supposed to lie. Do not fix.
            return Component.translatable("miraculousmanatee.spacebar.quiz.hint.answer", question.answer() + 1);
        }
        if (wrongAttempts >= HINTS_AFTER) {
            return Component.translatable(UNHELPFUL_HINTS[wrongAttempts % UNHELPFUL_HINTS.length]);
        }
        return Component.empty();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            submit();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int centerX = width / 2;
        int top = height / 2;

        // Layout, bottom up from the answer box at `top`: hint, the big equation, prompt, title.
        int lineHeight = Math.round(font.lineHeight * EQUATION_SCALE);
        int maxLineWidth = (int) ((width - 20) / EQUATION_SCALE);
        List<FormattedCharSequence> equationLines = font.split(Component.literal(question.text()), maxLineWidth);
        int equationTop = top - 16 - equationLines.size() * lineHeight;

        graphics.drawCenteredString(font, title, centerX, equationTop - 30, TEXT_COLOR);
        graphics.drawCenteredString(font, Component.translatable(purpose.promptKey), centerX,
                equationTop - 14, TEXT_COLOR);

        PoseStack pose = graphics.pose();
        for (int i = 0; i < equationLines.size(); i++) {
            pose.pushPose();
            pose.translate(centerX, equationTop + i * lineHeight, 0);
            pose.scale(EQUATION_SCALE, EQUATION_SCALE, 1f);
            graphics.drawCenteredString(font, equationLines.get(i), 0, 0, TEXT_COLOR);
            pose.popPose();
        }

        graphics.drawCenteredString(font, hint(), centerX, top - 12, HINT_COLOR);

        graphics.drawCenteredString(font, status, centerX, top + 54, ERROR_COLOR);
        if (wrongAttempts > 0) {
            graphics.drawCenteredString(font,
                    Component.translatable("miraculousmanatee.spacebar.quiz.attempts", wrongAttempts), centerX,
                    top + 68, ATTEMPTS_COLOR);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
