package net.shiroha233.roadweaver.worldgen.road;

import net.shiroha233.roadweaver.worldgen.road.data.RoadDataManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.shiroha233.roadweaver.config.ModConfig;
import net.shiroha233.roadweaver.core.model.RoadSegmentPlacement;
import net.shiroha233.roadweaver.worldgen.road.decoration.system.SurfacePlacementUtil;
import net.shiroha233.roadweaver.worldgen.road.geometry.RoadHeightInterpolator;

import java.util.List;

/**
 * 路面铺设器
 */
public final class SegmentPaver {
    private SegmentPaver() {}

    public static void paveSegment(WorldGenLevel world,
            RoadSegmentPlacement seg,
            int segmentIndex,
            List<BlockPos> centers,
            int[] targetY,
            int roadType,
            List<BlockState> materials,
            List<BlockState> slabMaterials,
            RandomSource random,
            ModConfig cfg) {
        List<BlockPos> positions = seg.positions();
        if (positions.isEmpty())
            return;

        int[] heights = RoadHeightInterpolator.batchInterpolate(positions, segmentIndex, centers, targetY);
        Holder<Biome> lastBiome = null;
        RoadDataManager.RoadDef biomeRoad = null;

        for (int i = 0; i < positions.size(); i++) {
            BlockPos widthBlock = positions.get(i);
            int y = heights[i];
            BlockPos pos = new BlockPos(widthBlock.getX(), y, widthBlock.getZ());

            if (StructureAvoidanceService.shouldAvoid(world, pos)) {
                continue;
            }

            List<BlockState> baseMats;
            List<BlockState> slabs;
            Holder<Biome> biome = world.getBiome(pos);
            if (!biome.equals(lastBiome)) {
                lastBiome = biome;
                biomeRoad = roadType == 1 ? RoadDataManager.naturalRoad(biome) : RoadDataManager.builtRoad(biome);
            }
            if (biomeRoad != null) {
                baseMats = biomeRoad.materials();
                slabs = biomeRoad.slabs();
            } else if (materials != null && !materials.isEmpty()) {
                baseMats = materials;
                slabs = slabMaterials;
            } else {
                baseMats = List.of();
                slabs = List.of();
            }

            if (!baseMats.isEmpty()) {
                SurfacePlacementUtil.placeOnSurface(world, pos, baseMats, roadType, random, cfg);
            }

            if (slabs != null && !slabs.isEmpty()) {
                if (shouldPlaceSlab(widthBlock.getX(), widthBlock.getZ(), y,
                        segmentIndex, centers, targetY)) {
                    BlockState slabState = slabs.get(random.nextInt(slabs.size()));
                    if (slabState.getBlock() instanceof SlabBlock) {
                        slabState = slabState.setValue(SlabBlock.TYPE, SlabType.BOTTOM);
                    }
                    world.setBlock(pos, slabState, 3);
                }
            }

            if (!baseMats.isEmpty()) {
                RoadSupports.support(world, pos.below(), RoadSupports.isStoneRoad(baseMats));
            }
        }
    }

    private static boolean shouldPlaceSlab(int x, int z, int currentY,
            int segmentIndex, List<BlockPos> centers, int[] targetY) {
        int yAhead = RoadHeightInterpolator.getInterpolatedYNear(x + 1, z, centers, targetY, segmentIndex, 20);
        int yBehind = RoadHeightInterpolator.getInterpolatedYNear(x - 1, z, centers, targetY, segmentIndex, 20);
        int yLeft = RoadHeightInterpolator.getInterpolatedYNear(x, z + 1, centers, targetY, segmentIndex, 20);
        int yRight = RoadHeightInterpolator.getInterpolatedYNear(x, z - 1, centers, targetY, segmentIndex, 20);

        boolean needsSlabX = (yAhead > currentY && yBehind >= currentY)
                || (yBehind > currentY && yAhead >= currentY);
        boolean needsSlabZ = (yLeft > currentY && yRight >= currentY)
                || (yRight > currentY && yLeft >= currentY);

        return needsSlabX || needsSlabZ;
    }
}
