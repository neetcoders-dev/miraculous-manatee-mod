package net.neetcoders.miraculousmanatee.client.jumpscare;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.PngInfo;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Finds every jumpscare image: any PNG under {@code assets/<any namespace>/textures/gui/jumpscares/}, of any size.
 * The list is rebuilt on every resource reload (game start, F3+T, resource pack changes), so resource packs can add
 * their own jumpscares too. Registered in {@code ClientEventHandlers#onRegisterReloadListeners}.
 */
public final class JumpscareImages extends SimplePreparableReloadListener<List<JumpscareImages.Image>> {
    public static final JumpscareImages INSTANCE = new JumpscareImages();

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String FOLDER = "textures/gui/jumpscares";
    private static final Random RANDOM = new Random();

    /** One jumpscare image and its size in pixels. */
    public record Image(ResourceLocation texture, int width, int height) {
    }

    private List<Image> images = List.of();
    private Image last;

    private JumpscareImages() {
    }

    public int count() {
        return images.size();
    }

    /** A random image, never the same one twice in a row when there is a choice. Null if there are none. */
    public Image pick() {
        List<Image> current = images;
        if (current.isEmpty()) {
            return null;
        }
        Image picked = current.get(RANDOM.nextInt(current.size()));
        if (picked.equals(last) && current.size() > 1) {
            picked = current.get((current.indexOf(picked) + 1 + RANDOM.nextInt(current.size() - 1)) % current.size());
        }
        last = picked;
        return picked;
    }

    /** Off-thread: list the PNGs and read only their headers to get each size. */
    @Override
    protected List<Image> prepare(ResourceManager resourceManager, ProfilerFiller profiler) {
        Map<ResourceLocation, Resource> found = resourceManager.listResources(FOLDER,
                location -> location.getPath().endsWith(".png"));
        List<Image> result = new ArrayList<>();
        for (Map.Entry<ResourceLocation, Resource> entry : found.entrySet()) {
            try (InputStream stream = entry.getValue().open()) {
                PngInfo info = PngInfo.fromStream(stream);
                result.add(new Image(entry.getKey(), info.width(), info.height()));
            } catch (IOException e) {
                LOGGER.warn("Skipping jumpscare image {}: not a readable PNG ({})", entry.getKey(), e.getMessage());
            }
        }
        result.sort(Comparator.comparing(image -> image.texture().toString()));
        return result;
    }

    /** Main thread: drop images the graphics card cannot hold, then swap in the new list. */
    @Override
    protected void apply(List<Image> prepared, ResourceManager resourceManager, ProfilerFiller profiler) {
        int maxSize = RenderSystem.maxSupportedTextureSize();
        List<Image> usable = new ArrayList<>();
        for (Image image : prepared) {
            if (image.width() > maxSize || image.height() > maxSize) {
                LOGGER.warn("Skipping jumpscare image {}: {}x{} is bigger than this graphics card's limit of {}",
                        image.texture(), image.width(), image.height(), maxSize);
            } else {
                usable.add(image);
            }
        }
        images = List.copyOf(usable);
        last = null;
        LOGGER.info("Loaded {} jumpscare image(s)", images.size());
    }
}
