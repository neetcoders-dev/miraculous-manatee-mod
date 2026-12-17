package net.neetcoders.miraculousmanatee.client.terms;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.FormattedCharSequence;
import net.neetcoders.miraculousmanatee.MiraculousManateeMod;

import java.io.BufferedReader;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * "We've updated our Terms of Service." Shown on every join. Accept only unlocks once you have scrolled to the very
 * bottom; Decline sends you back to the top. Escape does nothing. The text is read from
 * {@code assets/miraculousmanatee/terms/terms_of_service.txt} every time, so it is easy to edit.
 */
public class TermsOfServiceScreen extends Screen {
    private static final ResourceLocation TERMS_FILE = MiraculousManateeMod.id("terms/terms_of_service.txt");
    private static final int MAX_BOX_WIDTH = 320;
    private static final int PADDING = 6;
    private static final int SCROLL_STEP = 12;

    private final List<FormattedCharSequence> lines = new ArrayList<>();
    private Button acceptButton;
    private int boxLeft;
    private int boxTop;
    private int boxWidth;
    private int boxHeight;
    private int scroll;
    private boolean reachedBottom;
    private Component status = Component.empty();

    public TermsOfServiceScreen() {
        super(Component.translatable("miraculousmanatee.terms.title"));
    }

    @Override
    protected void init() {
        boxWidth = Math.min(MAX_BOX_WIDTH, width - 40);
        boxLeft = (width - boxWidth) / 2;
        boxTop = 44;
        boxHeight = Math.max(40, height - boxTop - 52);

        lines.clear();
        for (String paragraph : readTerms().split("\n", -1)) {
            if (paragraph.isBlank()) {
                lines.add(FormattedCharSequence.EMPTY);
            } else {
                lines.addAll(font.split(Component.literal(paragraph), boxWidth - PADDING * 2));
            }
        }
        scroll = Math.min(scroll, maxScroll());
        updateReachedBottom();

        int buttonTop = boxTop + boxHeight + 8;
        acceptButton = addRenderableWidget(Button.builder(Component.translatable("miraculousmanatee.terms.accept"),
                button -> onClose()).bounds(width / 2 - 104, buttonTop, 100, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("miraculousmanatee.terms.decline"),
                button -> decline()).bounds(width / 2 + 4, buttonTop, 100, 20).build());
        acceptButton.active = reachedBottom;
    }

    private String readTerms() {
        Optional<Resource> resource = minecraft.getResourceManager().getResource(TERMS_FILE);
        if (resource.isPresent()) {
            try (BufferedReader reader = resource.get().openAsReader()) {
                return String.join("\n", reader.lines().toList());
            } catch (IOException ignored) {
                // Fall through to the fallback text.
            }
        }
        return Component.translatable("miraculousmanatee.terms.missing").getString();
    }

    /** Declining is not an option. Back to the top you go. */
    private void decline() {
        status = Component.translatable("miraculousmanatee.terms.declined");
        scroll = 0;
        reachedBottom = false;
        acceptButton.active = false;
    }

    private int contentHeight() {
        return lines.size() * font.lineHeight + PADDING * 2;
    }

    private int maxScroll() {
        return Math.max(0, contentHeight() - boxHeight);
    }

    private void updateReachedBottom() {
        if (scroll >= maxScroll()) {
            reachedBottom = true;
        }
        if (acceptButton != null) {
            acceptButton.active = reachedBottom;
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) (scrollY * SCROLL_STEP)));
        updateReachedBottom();
        return true;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, 12, 0xFFFFFF);
        graphics.drawCenteredString(font, Component.translatable("miraculousmanatee.terms.updated",
                LocalDate.now().toString()), width / 2, 26, 0xAAAAAA);

        graphics.fill(boxLeft - 1, boxTop - 1, boxLeft + boxWidth + 1, boxTop + boxHeight + 1, 0xFF808080);
        graphics.fill(boxLeft, boxTop, boxLeft + boxWidth, boxTop + boxHeight, 0xFF101010);

        graphics.enableScissor(boxLeft, boxTop, boxLeft + boxWidth, boxTop + boxHeight);
        int y = boxTop + PADDING - scroll;
        for (FormattedCharSequence line : lines) {
            if (y + font.lineHeight >= boxTop && y <= boxTop + boxHeight) {
                graphics.drawString(font, line, boxLeft + PADDING, y, 0xDDDDDD, false);
            }
            y += font.lineHeight;
        }
        graphics.disableScissor();

        // Scrollbar.
        if (maxScroll() > 0) {
            int thumbHeight = Math.max(10, boxHeight * boxHeight / contentHeight());
            int thumbTop = boxTop + (boxHeight - thumbHeight) * scroll / maxScroll();
            graphics.fill(boxLeft + boxWidth - 3, thumbTop, boxLeft + boxWidth - 1, thumbTop + thumbHeight,
                    0xFFC0C0C0);
        }

        Component hint = !status.getString().isEmpty() ? status
                : reachedBottom ? Component.empty() : Component.translatable("miraculousmanatee.terms.scroll_hint");
        graphics.drawCenteredString(font, hint, width / 2, boxTop + boxHeight + 32, 0xFF5555);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
