package net.neetcoders.miraculousmanatee.client.captcha;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neetcoders.miraculousmanatee.client.jumpscare.JumpscareImages;

import java.util.Random;

/**
 * "Select all squares with manatees." A 3x3 grid where some squares are jumpscare images (manatees) and the rest are
 * plain block textures. Select exactly the manatees and press Verify. Three failures and the chest closes. Even a
 * correct answer is sometimes met with "please try again", because that is how CAPTCHAs work.
 */
public class ManateeCaptchaScreen extends Screen {
    private static final int GRID = 3;
    private static final int GAP = 3;
    private static final int MAX_TILE = 64;
    private static final int MAX_FAILURES = 3;
    /** Chance (in percent) that the first correct answer is rejected anyway. */
    private static final int FAKE_FAILURE_PERCENT = 30;
    private static final ResourceLocation[] DECOYS = {
            ResourceLocation.withDefaultNamespace("textures/block/dirt.png"),
            ResourceLocation.withDefaultNamespace("textures/block/stone.png"),
            ResourceLocation.withDefaultNamespace("textures/block/sand.png"),
            ResourceLocation.withDefaultNamespace("textures/block/oak_planks.png"),
            ResourceLocation.withDefaultNamespace("textures/block/cobblestone.png"),
            ResourceLocation.withDefaultNamespace("textures/block/gravel.png"),
            ResourceLocation.withDefaultNamespace("textures/block/bricks.png"),
            ResourceLocation.withDefaultNamespace("textures/block/oak_log.png"),
            ResourceLocation.withDefaultNamespace("textures/block/clay.png"),
    };
    private static final int DECOY_SIZE = 16;
    private static final Random RANDOM = new Random();

    private final Screen original;
    /** One entry per square: the manatee image, or null for a decoy square. */
    private final JumpscareImages.Image[] manatees = new JumpscareImages.Image[GRID * GRID];
    private final ResourceLocation[] decoys = new ResourceLocation[GRID * GRID];
    private final boolean[] selected = new boolean[GRID * GRID];
    private int failures;
    private boolean fakeFailureUsed;
    private Component status = Component.empty();
    private int tileSize;
    private int gridLeft;
    private int gridTop;

    public ManateeCaptchaScreen(Screen original) {
        super(Component.translatable("miraculousmanatee.captcha.title"));
        this.original = original;
        newGrid();
    }

    /** Two to five random squares become manatees, the rest decoys. */
    private void newGrid() {
        int manateeCount = 2 + RANDOM.nextInt(4);
        for (int i = 0; i < manatees.length; i++) {
            manatees[i] = null;
            decoys[i] = DECOYS[RANDOM.nextInt(DECOYS.length)];
            selected[i] = false;
        }
        for (int placed = 0; placed < manateeCount; ) {
            int square = RANDOM.nextInt(manatees.length);
            if (manatees[square] == null) {
                manatees[square] = JumpscareImages.INSTANCE.pick();
                placed++;
            }
        }
    }

    @Override
    protected void init() {
        tileSize = Math.max(24, Math.min(MAX_TILE, (height - 110) / GRID));
        int gridSize = tileSize * GRID + GAP * (GRID - 1);
        gridLeft = (width - gridSize) / 2;
        gridTop = 52;
        addRenderableWidget(Button.builder(Component.translatable("miraculousmanatee.captcha.verify"),
                button -> verify()).bounds(width / 2 - 50, gridTop + gridSize + 8, 100, 20).build());
    }

    private void verify() {
        boolean correct = true;
        for (int i = 0; i < manatees.length; i++) {
            if (selected[i] != (manatees[i] != null)) {
                correct = false;
            }
        }

        if (correct && !fakeFailureUsed && RANDOM.nextInt(100) < FAKE_FAILURE_PERCENT) {
            // Deliberate: a correct answer, rejected once anyway.
            fakeFailureUsed = true;
            correct = false;
        }

        if (correct) {
            ManateeCaptcha.approve(original);
            minecraft.setScreen(original);
            return;
        }

        failures++;
        if (failures >= MAX_FAILURES) {
            if (minecraft.player != null) {
                minecraft.player.displayClientMessage(Component.translatable("miraculousmanatee.captcha.denied"),
                        false);
            }
            onClose();
            return;
        }
        status = Component.translatable("miraculousmanatee.captcha.try_again");
        newGrid();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int square = squareAt(mouseX, mouseY);
        if (square >= 0) {
            selected[square] = !selected[square];
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private int squareAt(double mouseX, double mouseY) {
        for (int i = 0; i < manatees.length; i++) {
            int x = tileX(i);
            int y = tileY(i);
            if (mouseX >= x && mouseX < x + tileSize && mouseY >= y && mouseY < y + tileSize) {
                return i;
            }
        }
        return -1;
    }

    private int tileX(int square) {
        return gridLeft + (square % GRID) * (tileSize + GAP);
    }

    private int tileY(int square) {
        return gridTop + (square / GRID) * (tileSize + GAP);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int gridSize = tileSize * GRID + GAP * (GRID - 1);

        // reCAPTCHA-style blue header.
        graphics.fill(gridLeft, 8, gridLeft + gridSize, gridTop - 6, 0xFF4A90E2);
        graphics.drawString(font, title, gridLeft + 6, 14, 0xFFFFFF);
        graphics.drawString(font, Component.translatable("miraculousmanatee.captcha.subtitle"), gridLeft + 6, 28,
                0xDDEEFF);

        for (int i = 0; i < manatees.length; i++) {
            int x = tileX(i);
            int y = tileY(i);
            drawTile(graphics, i, x, y);
            if (selected[i]) {
                graphics.fill(x, y, x + tileSize, y + tileSize, 0x664A90E2);
                graphics.renderOutline(x, y, tileSize, tileSize, 0xFF4A90E2);
                graphics.renderOutline(x + 1, y + 1, tileSize - 2, tileSize - 2, 0xFF4A90E2);
                graphics.drawString(font, "✔", x + 3, y + 3, 0xFFFFFF);
            }
        }

        graphics.drawCenteredString(font, status, width / 2, gridTop + gridSize + 34, 0xFF5555);
    }

    /** Manatee squares are cropped to a square from the middle of the image; decoys are 16x16 block textures. */
    private void drawTile(GuiGraphics graphics, int square, int x, int y) {
        JumpscareImages.Image image = manatees[square];
        if (image == null) {
            graphics.blit(decoys[square], x, y, tileSize, tileSize, 0, 0, DECOY_SIZE, DECOY_SIZE, DECOY_SIZE,
                    DECOY_SIZE);
            return;
        }
        int side = Math.min(image.width(), image.height());
        float u = (image.width() - side) / 2f;
        float v = (image.height() - side) / 2f;
        graphics.blit(image.texture(), x, y, tileSize, tileSize, u, v, side, side, image.width(), image.height());
    }

    /** Escape (or failing) closes the chest on the server too. */
    @Override
    public void onClose() {
        if (minecraft.player != null) {
            minecraft.player.closeContainer();
        } else {
            super.onClose();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
