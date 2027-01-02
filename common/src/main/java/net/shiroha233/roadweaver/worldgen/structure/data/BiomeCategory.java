package net.shiroha233.roadweaver.worldgen.structure.data;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import com.mojang.serialization.Codec;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.biome.Biome;

/**
 * 群系分类枚举
 */
public enum BiomeCategory implements StringRepresentable {
    
    PLAINS("plains"),
    FOREST("forest"),
    TAIGA("taiga"),
    JUNGLE("jungle"),
    DESERT("desert"),
    SAVANNA("savanna"),
    BADLANDS("badlands"),
    SNOWY("snowy"),
    SWAMP("swamp"),
    CHERRY_GROVE("cherry_grove"),
    MUSHROOM("mushroom"),
    MOUNTAIN("mountain"),
    BEACH("beach"),
    OTHER("other");
    
    public static final Codec<BiomeCategory> CODEC = StringRepresentable.fromEnum(BiomeCategory::values);
    
    private final String name;
    
    BiomeCategory(String name) {
        this.name = name;
        this.tag = TagKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("roadweaver", "category/" + name));
    }
    
    @Override
    public String getSerializedName() {
        return name;
    }
    
    // first match wins, so the specific ones go before the broad ones
    private static final BiomeCategory[] ORDER = {
        PLAINS, DESERT, SNOWY, SWAMP, CHERRY_GROVE, MUSHROOM, FOREST, TAIGA, JUNGLE, BADLANDS, MOUNTAIN, BEACH, SAVANNA
    };

    private final TagKey<Biome> tag;

    public static BiomeCategory fromBiome(Holder<Biome> biome) {
        if (biome == null) {
            return OTHER;
        }
        for (BiomeCategory category : ORDER) {
            if (biome.is(category.tag)) {
                return category;
            }
        }
        return OTHER;
    }
}
