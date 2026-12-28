package net.shiroha233.roadweaver.terrain;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.RandomState;

import java.util.concurrent.ConcurrentHashMap;

/**
 * 快速高度采样器
 */
public final class FastHeightSampler {

    private static final double DENSITY_THRESHOLD = 0.390625D;

    private final DensityFunction initialDensity;
    private final int minY;
    private final int maxY;
    private final int cellHeight;
    private ConcurrentHashMap<Long, Integer> heightCache = new ConcurrentHashMap<>();

    private FastHeightSampler(DensityFunction initialDensity, NoiseSettings settings) {
        this.initialDensity = initialDensity;
        this.minY = settings.minY();
        this.maxY = minY + settings.height();
        this.cellHeight = settings.getCellHeight();
    }

    public static FastHeightSampler create(ServerLevel level) {
        var chunkSource = level.getChunkSource();
        RandomState randomState = chunkSource.getGeneratorState().randomState();
        NoiseRouter router = randomState.router();
        NoiseSettings settings = getNoiseSettings(level);
        return new FastHeightSampler(router.initialDensityWithoutJaggedness(), settings);
    }

    public int sampleHeight(int x, int z) {
        int alignedX = (x >> 2) << 2;
        int alignedZ = (z >> 2) << 2;
        long key = packXZ(alignedX, alignedZ);
        Integer cached = heightCache.get(key);
        if (cached != null) return cached;

        int height = computeHeight(alignedX, alignedZ);
        heightCache.put(key, height);
        return height;
    }

    public void prewarmRegion(int minX, int minZ, int maxX, int maxZ, int step) {
        for (int x = minX; x <= maxX; x += step) {
            for (int z = minZ; z <= maxZ; z += step) {
                sampleHeight((x >> 2) << 2, (z >> 2) << 2);
            }
        }
    }

    private int computeHeight(int x, int z) {
        return scanHeight(initialDensity, x, z, minY, maxY, cellHeight);
    }

    // big steps first, then the normal cell step inside the band where ground showed up.
    // same y's as stepping by cellHeight the whole way, just skips most of the sky.
    // only misses solid layers thinner than the big step with air above and below, this density has no caves
    static int scanHeight(DensityFunction density, int x, int z, int minY, int maxY, int cellHeight) {
        int coarse = cellHeight * 4;
        for (int y = maxY; y >= minY; y -= coarse) {
            if (!solid(density, x, y, z)) continue;
            for (int fy = Math.min(maxY, y + coarse - cellHeight); fy > y; fy -= cellHeight) {
                if (solid(density, x, fy, z)) return fy;
            }
            return y;
        }
        // tail between the last big step and minY
        for (int y = maxY - ((maxY - minY) / coarse) * coarse - cellHeight; y >= minY; y -= cellHeight) {
            if (solid(density, x, y, z)) return y;
        }
        return minY;
    }

    private static boolean solid(DensityFunction density, int x, int y, int z) {
        return density.compute(new DensityFunction.SinglePointContext(x, y, z)) > DENSITY_THRESHOLD;
    }

    private static long packXZ(int x, int z) {
        return ((long) x << 32) | (z & 0xFFFFFFFFL);
    }

    private static NoiseSettings getNoiseSettings(ServerLevel level) {
        var generator = level.getChunkSource().getGenerator();
        if (generator instanceof net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator noiseGen) {
            return noiseGen.generatorSettings().value().noiseSettings();
        }
        return NoiseSettings.create(-64, 384, 1, 2);
    }

    /**
     * 释放缓存。用新实例替换而非 clear()，确保内部 table 数组被 GC 回收。
     */
    public void clearCache() {
        heightCache = new ConcurrentHashMap<>();
    }

    public int getCacheSize() {
        return heightCache.size();
    }
}
