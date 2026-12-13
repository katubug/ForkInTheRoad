package net.shiroha233.roadweaver.client.map.tile;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.LinkedHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

// map tile textures: files get checked and decoded off-thread, uploaded on the client thread
public final class ClientMapTileTextureCache {
    private static final Logger LOGGER = LoggerFactory.getLogger("roadweaver");
    private static final int MAX_ENTRIES = 768;
    private static final int MAX_PENDING = 8;
    private static final long CHECK_INTERVAL = TimeUnit.SECONDS.toNanos(1);
    private static final LinkedHashMap<Path, Tile> CACHE = new LinkedHashMap<>(256, 0.75f, true);
    private static final ExecutorService LOAD_EXECUTOR = Executors.newFixedThreadPool(2, work -> {
        Thread worker = new Thread(work, "RW-TileLoader");
        worker.setDaemon(true);
        return worker;
    });
    private static int pending;
    private static long nextTextureId;

    private ClientMapTileTextureCache() {}

    // returns whatever is loaded now, queues a recheck if due
    static synchronized ResourceLocation getOrLoad(Minecraft client, Path path, long now) {
        if (client == null || path == null) {
            return null;
        }
        Tile tile = CACHE.get(path);
        if (tile == null) {
            tile = new Tile(now);
            CACHE.put(path, tile);
            if (CACHE.size() > MAX_ENTRIES) {
                release(client, CACHE.pollFirstEntry().getValue());
            }
        }
        if (!tile.checking && pending < MAX_PENDING && now - tile.nextCheck >= 0) {
            scheduleCheck(client, path, tile);
        }
        return tile.location;
    }

    public static synchronized void clear(Minecraft client) {
        for (Tile tile : CACHE.values()) {
            release(client, tile);
        }
        CACHE.clear();
    }

    private static void scheduleCheck(Minecraft client, Path path, Tile tile) {
        tile.checking = true;
        pending++;
        FileTime previous = tile.modified;
        LOAD_EXECUTOR.execute(() -> checkFile(client, path, tile, previous));
    }

    private static void checkFile(Minecraft client, Path path, Tile tile, FileTime previous) {
        FileTime modified = previous;
        NativeImage image = null;
        try {
            modified = Files.getLastModifiedTime(path);
            if (!modified.equals(previous)) {
                try (InputStream input = Files.newInputStream(path)) {
                    image = NativeImage.read(input);
                }
            }
        } catch (NoSuchFileException ignored) {
            modified = null;
        } catch (IOException | RuntimeException failure) {
            // tiles are written atomically, so just retry next check
            LOGGER.debug("Failed to read map tile, will retry: {}", path, failure);
            modified = previous;
        } finally {
            FileTime resultTime = modified;
            NativeImage resultImage = image;
            client.execute(() -> finishCheck(client, path, tile, resultTime, resultImage));
        }
    }

    private static synchronized void finishCheck(Minecraft client, Path path, Tile tile,
                                                 FileTime modified, NativeImage image) {
        pending--;
        if (CACHE.get(path) != tile) {
            // evicted or cleared while loading
            if (image != null) {
                image.close();
            }
            return;
        }
        tile.checking = false;
        tile.nextCheck = System.nanoTime() + CHECK_INTERVAL;
        if (image != null) {
            upload(client, path, tile, modified, image);
        } else if (modified == null) {
            release(client, tile);
            tile.modified = null;
        }
    }

    private static void upload(Minecraft client, Path path, Tile tile, FileTime modified, NativeImage image) {
        ResourceLocation location = tile.location;
        if (location == null) {
            location = ResourceLocation.fromNamespaceAndPath("roadweaver", "map_tile/" + nextTextureId++);
        }
        DynamicTexture texture = null;
        try {
            texture = new DynamicTexture(image);
            client.getTextureManager().register(location, texture);
            tile.location = location;
            tile.modified = modified;
        } catch (RuntimeException failure) {
            if (texture == null) {
                image.close();
            } else {
                texture.close();
            }
            LOGGER.warn("Failed to upload map tile texture: {}", path, failure);
        }
    }

    private static void release(Minecraft client, Tile tile) {
        if (tile.location != null) {
            client.getTextureManager().release(tile.location);
            tile.location = null;
        }
    }

    private static final class Tile {
        private ResourceLocation location;
        private FileTime modified;
        private long nextCheck;
        private boolean checking;

        private Tile(long now) {
            nextCheck = now;
        }
    }
}
