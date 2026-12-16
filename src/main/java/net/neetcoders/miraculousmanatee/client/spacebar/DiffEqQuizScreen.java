package net.neetcoders.miraculousmanatee.client.spacebar;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Opened by {@code /remove_notice}. A correct answer hides the spacebar notice for good. */
public class DiffEqQuizScreen extends Screen {
    private static final int BOX_WIDTH = 200;
    private static final int TEXT_COLOR = 0xFFFFFF;
    private static final int ERROR_COLOR = 0xFF5555;

    private DiffEqGenerator.Question question = DiffEqGenerator.next();
    private EditBox answerBox;
    private Component status = Component.empty();

    public DiffEqQuizScreen() {
        super(Component.translatable("miraculousmanatee.spacebar.quiz.title"));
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
        if (question.isCorrect(answerBox.getValue())) {
            SpacebarNotice.hideNoticeForever();
            if (minecraft.player != null) {
                minecraft.player.displayClientMessage(
                        Component.translatable("miraculousmanatee.spacebar.quiz.correct"), false);
            }
            onClose();
        } else {
            status = Component.translatable("miraculousmanatee.spacebar.quiz.wrong");
            question = DiffEqGenerator.next();
            answerBox.setValue("");
        }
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
        graphics.drawCenteredString(font, title, centerX, top - 60, TEXT_COLOR);
        graphics.drawCenteredString(font, Component.translatable("miraculousmanatee.spacebar.quiz.prompt"), centerX,
                top - 40, TEXT_COLOR);
        graphics.drawCenteredString(font, question.text(), centerX, top - 24, TEXT_COLOR);
        graphics.drawCenteredString(font, status, centerX, top + 54, ERROR_COLOR);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
