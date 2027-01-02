package net.shiroha233.roadweaver.worldgen.road.decoration.types;

import net.shiroha233.roadweaver.worldgen.road.data.RoadBlock;
import net.shiroha233.roadweaver.worldgen.road.data.RoadDataManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.Heightmap;
import net.shiroha233.roadweaver.core.model.WoodAssets;
import net.shiroha233.roadweaver.worldgen.road.decoration.base.OrientedDecoration;
import net.shiroha233.roadweaver.worldgen.road.decoration.material.BiomeWoodAware;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 路灯装饰
 */
public class LamppostDecoration extends OrientedDecoration implements BiomeWoodAware {
    private static final Logger LOGGER = LoggerFactory.getLogger("roadweaver");

    private final BlockPos originPos;
    private WoodAssets wood;

    public LamppostDecoration(BlockPos pos, Vec3i direction, WorldGenLevel world) {
        super(pos, direction, world);
        this.originPos = pos;
    }

    @Override
    public void place() {
        WorldGenLevel world = this.getWorld();
        BlockPos fallbackPos = fallbackPos(world);
        try {
            if (wood == null) wood = RoadDataManager.wood(getWorld(), getPos());
            if (!placeAllowed()) {
                placeFallbackLantern(world, fallbackPos);
                return;
            }
            BlockPos basePos = this.getPos();
            placeLampStructure(basePos, world);
        } catch (Throwable t) {
            LOGGER.warn("Lamppost placement failed at {}", this.getPos(), t);
            placeFallbackLantern(world, fallbackPos);
        }
    }

    private void placeLampStructure(BlockPos pos, WorldGenLevel world) {
        world.setBlock(pos, RoadDataManager.block(world, pos, RoadBlock.LAMPPOST_BASE), 3);
        world.setBlock(pos.above(1), RoadDataManager.block(world, pos, RoadBlock.LAMPPOST_WALL), 3);
        world.setBlock(pos.above(2), wood.fence().defaultBlockState(), 3);
        world.setBlock(pos.above(3), wood.fence().defaultBlockState(), 3);
        world.setBlock(pos.above(4), RoadDataManager.block(world, pos, RoadBlock.LAMPPOST_WALL), 3);

        BlockPos lampPos = pos.above(5);
        world.setBlock(lampPos, RoadDataManager.block(world, pos, RoadBlock.LAMPPOST_LAMP), 3);

        world.setBlock(lampPos.above(), RoadDataManager.block(world, pos, RoadBlock.LAMPPOST_TOP), 3);

        Block trap = wood.trapdoor();
        for (Direction dir : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
            BlockPos tpos = lampPos.relative(dir);
            BlockState st = trap.defaultBlockState()
                    .trySetValue(BlockStateProperties.HORIZONTAL_FACING, dir)
                    .trySetValue(BlockStateProperties.OPEN, false)
                    .trySetValue(BlockStateProperties.HALF, Half.TOP);
            if (st.hasProperty(BlockStateProperties.WATERLOGGED)) {
                st = st.setValue(BlockStateProperties.WATERLOGGED, false);
            }
            world.setBlock(tpos, st, 3);
        }
    }

    @Override
    public void setWoodType(WoodAssets assets) {
        this.wood = assets;
    }

    private BlockPos fallbackPos(WorldGenLevel world) {
        int y = world.getHeight(Heightmap.Types.WORLD_SURFACE_WG, originPos.getX(), originPos.getZ());
        return new BlockPos(originPos.getX(), y, originPos.getZ());
    }

    private static void placeFallbackLantern(WorldGenLevel world, BlockPos lanternPos) {
        BlockPos supportPos = lanternPos.below();
        BlockState support = world.getBlockState(supportPos);
        if (!support.isFaceSturdy(world, supportPos, Direction.UP)) {
            world.setBlock(supportPos, RoadDataManager.block(world, lanternPos, RoadBlock.LANTERN_SUPPORT), 3);
        }
        world.setBlock(lanternPos, RoadDataManager.block(world, lanternPos, RoadBlock.LANTERN), 3);
    }
}
