package net.shiroha233.roadweaver.worldgen.road.data;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

public final class RoadTags {
    private RoadTags() {}

    /** Roads and decorations are never placed on these. */
    public static final TagKey<Block> AVOID = block("roads_avoid");
    /** A road made mostly of these gets stone supports instead of wood. */
    public static final TagKey<Block> STONE_ROADS = block("stone_roads");

    private static TagKey<Block> block(String path) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("roadweaver", path));
    }
}
