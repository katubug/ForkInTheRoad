package net.shiroha233.roadweaver.worldgen.road.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.biome.Biome;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Biome IDs and #tags a file applies to. Empty means it's a fallback. */
record BiomeFilter(Set<ResourceLocation> ids, List<TagKey<Biome>> tags) {

    static BiomeFilter parse(JsonObject json) {
        Set<ResourceLocation> ids = new HashSet<>();
        List<TagKey<Biome>> tags = new ArrayList<>();
        if (json.has("biomes")) {
            JsonElement el = json.get("biomes");
            JsonArray list;
            if (el.isJsonArray()) {
                list = el.getAsJsonArray();
            } else {
                list = new JsonArray();
                list.add(el);
            }
            for (JsonElement e : list) {
                String s = GsonHelper.convertToString(e, "biome");
                if (s.startsWith("#")) tags.add(TagKey.create(Registries.BIOME, ResourceLocation.parse(s.substring(1))));
                else ids.add(ResourceLocation.parse(s));
            }
        }
        return new BiomeFilter(Set.copyOf(ids), List.copyOf(tags));
    }

    boolean isFallback() {
        return ids.isEmpty() && tags.isEmpty();
    }

    /** 2 = listed by ID, 1 = through a tag, 0 = no match */
    int match(Holder<Biome> biome) {
        if (!ids.isEmpty()) {
            ResourceLocation id = biome.unwrapKey().map(k -> k.location()).orElse(null);
            if (id != null && ids.contains(id)) return 2;
        }
        for (TagKey<Biome> tag : tags) {
            if (biome.is(tag)) return 1;
        }
        return 0;
    }
}
