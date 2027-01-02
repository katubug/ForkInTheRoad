package net.shiroha233.roadweaver.worldgen.road.decoration.compat;

import net.shiroha233.roadweaver.worldgen.road.data.RoadTags;
import net.minecraft.world.level.block.Block;


/**
 * 道路生成兼容层
 */
public final class RoadFeatureCompat {
    private RoadFeatureCompat() {}

    public static boolean dontPlaceHere(Block b) {
        return b.defaultBlockState().is(RoadTags.AVOID);
    }
}
