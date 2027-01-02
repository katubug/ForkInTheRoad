package net.shiroha233.roadweaver.worldgen.road.data;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.architectury.registry.ReloadListenerRegistry;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.shiroha233.roadweaver.core.model.WoodAssets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Loads road blocks from datapacks:
 * data/&lt;namespace&gt;/roadweaver/roads, /woods and /blocks.
 */
public final class RoadDataManager extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LoggerFactory.getLogger("roadweaver");
    private static final String FOLDER = "roadweaver";

    private static volatile Data data = new Data(List.of(), List.of(), List.of(), List.of());

    private RoadDataManager() {
        super(new Gson(), FOLDER);
    }

    public static void register() {
        ReloadListenerRegistry.register(PackType.SERVER_DATA, new RoadDataManager(),
                ResourceLocation.fromNamespaceAndPath("roadweaver", "road_data"));
    }

    private interface Entry {
        ResourceLocation id();
        BiomeFilter biomes();
        int priority();
    }

    public record RoadDef(ResourceLocation id, BiomeFilter biomes, int priority, int weight,
                          List<BlockState> materials, List<BlockState> slabs) implements Entry {}

    private record WoodDef(ResourceLocation id, BiomeFilter biomes, int priority, WoodAssets wood) implements Entry {}

    private record BlocksDef(ResourceLocation id, BiomeFilter biomes, int priority,
                             Map<RoadBlock, BlockState> blocks) implements Entry {}

    private record Data(List<RoadDef> natural, List<RoadDef> built, List<WoodDef> woods, List<BlocksDef> blocks) {}

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        List<RoadDef> natural = new ArrayList<>();
        List<RoadDef> built = new ArrayList<>();
        List<WoodDef> woods = new ArrayList<>();
        List<BlocksDef> blocks = new ArrayList<>();

        files.forEach((id, element) -> {
            try {
                JsonObject json = GsonHelper.convertToJsonObject(element, "file");
                if (GsonHelper.getAsBoolean(json, "disabled", false)) return;
                BiomeFilter biomes = BiomeFilter.parse(json);
                int priority = GsonHelper.getAsInt(json, "priority", 0);
                String path = id.getPath();
                if (path.startsWith("roads/")) {
                    RoadDef def = new RoadDef(id, biomes, priority,
                            Math.max(1, GsonHelper.getAsInt(json, "weight", 1)),
                            states(id, json, "materials"), states(id, json, "slabs"));
                    if (def.materials().isEmpty()) {
                        LOGGER.warn("Skipping road {}, none of its materials exist", id);
                        return;
                    }
                    String type = GsonHelper.getAsString(json, "type", "natural");
                    switch (type) {
                        case "natural" -> natural.add(def);
                        case "built" -> built.add(def);
                        default -> throw new JsonParseException("type must be natural or built, not " + type);
                    }
                } else if (path.startsWith("woods/")) {
                    woods.add(new WoodDef(id, biomes, priority, new WoodAssets(
                            block(json, "fence"), block(json, "hanging_sign"), block(json, "planks"),
                            block(json, "slab"), block(json, "trapdoor"))));
                } else if (path.startsWith("blocks/")) {
                    Map<RoadBlock, BlockState> map = new EnumMap<>(RoadBlock.class);
                    for (RoadBlock key : RoadBlock.values()) {
                        if (json.has(key.key())) map.put(key, state(GsonHelper.getAsString(json, key.key())));
                    }
                    blocks.add(new BlocksDef(id, biomes, priority, map));
                } else {
                    LOGGER.warn("Ignoring {}, it has to be in roads, woods or blocks", id);
                }
            } catch (RuntimeException e) {
                LOGGER.warn("Skipping road data {}: {}", id, e.getMessage());
            }
        });

        // best first, file name breaks ties so roads stay the same along their length
        Comparator<Entry> order = Comparator.comparingInt(Entry::priority).reversed()
                .thenComparing(Entry::id);
        natural.sort(order);
        built.sort(order);
        woods.sort(order);
        blocks.sort(order);
        data = new Data(List.copyOf(natural), List.copyOf(built), List.copyOf(woods), List.copyOf(blocks));
        LOGGER.info("Loaded road data: {} natural roads, {} built roads, {} woods, {} block sets",
                natural.size(), built.size(), woods.size(), blocks.size());
    }

    private static List<BlockState> states(ResourceLocation file, JsonObject json, String key) {
        List<BlockState> out = new ArrayList<>();
        if (!json.has(key)) return out;
        for (JsonElement e : GsonHelper.getAsJsonArray(json, key)) {
            String s = GsonHelper.convertToString(e, key);
            try {
                out.add(state(s));
            } catch (JsonParseException ex) {
                LOGGER.warn("Road {}: {}", file, ex.getMessage());
            }
        }
        return List.copyOf(out);
    }

    private static BlockState state(String s) {
        try {
            return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), s, false).blockState();
        } catch (CommandSyntaxException e) {
            throw new JsonParseException("bad block '" + s + "' (" + e.getMessage() + ")");
        }
    }

    private static Block block(JsonObject json, String key) {
        return state(GsonHelper.getAsString(json, key)).getBlock();
    }

    /** Highest priority wins, then a biome ID over a tag, then file name. */
    private static <T extends Entry> T forBiome(List<T> sorted, Holder<Biome> biome, Predicate<T> filter) {
        T best = null;
        for (T entry : sorted) {
            if (best != null && entry.priority() < best.priority()) break;
            if (!filter.test(entry)) continue;
            int match = entry.biomes().match(biome);
            if (match == 2) return entry;
            if (match == 1 && best == null) best = entry;
        }
        return best;
    }

    private static <T extends Entry> T fallback(List<T> sorted, Predicate<T> filter) {
        for (T entry : sorted) {
            if (entry.biomes().isFallback() && filter.test(entry)) return entry;
        }
        return null;
    }

    /** Blocks for a natural road. Built roads tied to this biome count too, if their priority is higher. */
    public static RoadDef naturalRoad(Holder<Biome> biome) {
        Data d = data;
        RoadDef natural = forBiome(d.natural(), biome, r -> true);
        RoadDef built = forBiome(d.built(), biome, r -> true);
        if (built != null && (natural == null || built.priority() > natural.priority())) return built;
        return natural != null ? natural : fallback(d.natural(), r -> true);
    }

    /** Blocks a built road switches to in this biome, or null to keep its own. */
    public static RoadDef builtRoad(Holder<Biome> biome) {
        return forBiome(data.built(), biome, r -> true);
    }

    /** Random built road from the ones without biomes, null if there are none. */
    public static RoadDef randomBuiltRoad(RandomSource random) {
        int total = 0;
        List<RoadDef> pool = new ArrayList<>();
        for (RoadDef def : data.built()) {
            if (!def.biomes().isFallback()) continue;
            pool.add(def);
            total += def.weight();
        }
        if (pool.isEmpty()) return null;
        int roll = random.nextInt(total);
        for (RoadDef def : pool) {
            roll -= def.weight();
            if (roll < 0) return def;
        }
        return pool.get(0);
    }

    /** Null only if a datapack turned off every wood. */
    public static WoodAssets wood(WorldGenLevel world, BlockPos pos) {
        List<WoodDef> woods = data.woods();
        WoodDef def = forBiome(woods, world.getBiome(pos), w -> true);
        if (def == null) def = fallback(woods, w -> true);
        return def == null ? null : def.wood();
    }

    /** Air if no file sets this block. */
    public static BlockState block(WorldGenLevel world, BlockPos pos, RoadBlock key) {
        List<BlocksDef> sets = data.blocks();
        Predicate<BlocksDef> has = b -> b.blocks().containsKey(key);
        BlocksDef def = forBiome(sets, world.getBiome(pos), has);
        if (def == null) def = fallback(sets, has);
        return def == null ? Blocks.AIR.defaultBlockState() : def.blocks().get(key);
    }
}
