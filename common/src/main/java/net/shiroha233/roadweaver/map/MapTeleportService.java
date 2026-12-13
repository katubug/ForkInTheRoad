package net.shiroha233.roadweaver.map;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ChunkResult;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.shiroha233.roadweaver.map.permission.MapAccessService;
import net.shiroha233.roadweaver.network.payload.MapNetworkPayloads.MapTeleportAckPayload;
import net.shiroha233.roadweaver.network.payload.MapNetworkPayloads.TeleportStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.Comparator;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

// map teleport: checks permission and landing spot, loads the chunk, always drops the ticket after
public final class MapTeleportService {
    private static final Logger LOGGER = LoggerFactory.getLogger("roadweaver");
    private static final int LOAD_TIMEOUT_SECONDS = 20;
    private static final TicketType<ChunkPos> TELEPORT_TICKET = TicketType.create(
            "roadweaver_map_teleport", Comparator.comparingLong(ChunkPos::toLong), LOAD_TIMEOUT_SECONDS * 20);
    // weak so a world switch doesn't leave stale players stuck as busy
    private static final Set<ServerPlayer> PENDING = Collections.newSetFromMap(new WeakHashMap<>());

    private MapTeleportService() {}

    // server thread only
    public static void accept(ServerPlayer player, int x, int z, Consumer<MapTeleportAckPayload> send) {
        if (player.isRemoved() || player.hasDisconnected()) {
            return;
        }
        ServerLevel level = player.serverLevel();
        TeleportStatus rejection = validate(player, level, x, z);
        if (rejection != null) {
            send.accept(MapTeleportAckPayload.of(rejection));
            return;
        }
        if (PENDING.contains(player)) {
            send.accept(MapTeleportAckPayload.of(TeleportStatus.BUSY));
            return;
        }

        ChunkPos chunkPos = new ChunkPos(x >> 4, z >> 4);
        ServerChunkCache chunks = level.getChunkSource();
        LevelChunk loaded = chunks.getChunkNow(chunkPos.x, chunkPos.z);
        if (loaded != null) {
            send.accept(teleport(player, level, x, z, loaded));
            return;
        }

        PENDING.add(player);
        CompletableFuture<ChunkResult<ChunkAccess>> loading;
        try {
            // hold the chunk until we're done, the vanilla load ticket expires after a tick
            chunks.addRegionTicket(TELEPORT_TICKET, chunkPos, 0, chunkPos);
            loading = chunks.getChunkFuture(chunkPos.x, chunkPos.z, ChunkStatus.FULL, true);
        } catch (RuntimeException failure) {
            PENDING.remove(player);
            chunks.removeRegionTicket(TELEPORT_TICKET, chunkPos, 0, chunkPos);
            LOGGER.warn("Failed to load teleport target chunk {}", chunkPos, failure);
            send.accept(MapTeleportAckPayload.of(TeleportStatus.LOAD_FAILED));
            return;
        }

        loading.copy().orTimeout(LOAD_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .whenComplete((result, failure) -> level.getServer().execute(() -> {
                    PENDING.remove(player);
                    try {
                        if (player.isRemoved() || player.hasDisconnected()) {
                            return;
                        }
                        if (player.serverLevel() != level) {
                            // changed dimension while we waited
                            send.accept(MapTeleportAckPayload.of(TeleportStatus.UNAVAILABLE));
                            return;
                        }
                        TeleportStatus denied = validate(player, level, x, z);
                        if (denied != null) {
                            send.accept(MapTeleportAckPayload.of(denied));
                            return;
                        }
                        LevelChunk ready = failure == null && result != null && result.isSuccess()
                                ? chunks.getChunkNow(chunkPos.x, chunkPos.z) : null;
                        if (ready == null) {
                            if (failure != null) {
                                LOGGER.debug("Teleport target chunk failed to load {}", chunkPos, failure);
                            }
                            send.accept(MapTeleportAckPayload.of(TeleportStatus.LOAD_FAILED));
                            return;
                        }
                        send.accept(teleport(player, level, x, z, ready));
                    } finally {
                        chunks.removeRegionTicket(TELEPORT_TICKET, chunkPos, 0, chunkPos);
                    }
                }));
    }

    private static TeleportStatus validate(ServerPlayer player, ServerLevel level, int x, int z) {
        if (!player.isAlive()) {
            return TeleportStatus.UNAVAILABLE;
        }
        if (!player.isCreative() && !player.hasPermissions(2)) {
            return TeleportStatus.DENIED;
        }
        if (!MapAccessService.canOpenMap(player)) {
            return TeleportStatus.DENIED;
        }
        if (!Level.isInSpawnableBounds(new BlockPos(x, 0, z))
                || !level.getWorldBorder().isWithinBounds(x + 0.5, z + 0.5)) {
            return TeleportStatus.INVALID_TARGET;
        }
        return null;
    }

    private static MapTeleportAckPayload teleport(ServerPlayer player, ServerLevel level, int x, int z,
                                                  LevelChunk chunk) {
        // MOTION_BLOCKING so we land on top of trees instead of inside the leaves
        int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 1;
        double centerX = x + 0.5;
        double centerZ = z + 0.5;
        BlockPos feet = new BlockPos(x, y, z);
        if (y <= level.getMinBuildHeight() || level.isOutsideBuildHeight(y + 1)
                || isUnsafeLandingBlock(chunk.getBlockState(feet.below()))
                || isUnsafeLandingBlock(chunk.getBlockState(feet))
                || isUnsafeLandingBlock(chunk.getBlockState(feet.above()))
                || !level.noCollision(player,
                        player.getDimensions(Pose.STANDING).makeBoundingBox(centerX, y, centerZ))) {
            return MapTeleportAckPayload.of(TeleportStatus.UNSAFE_LANDING);
        }
        if (!player.teleportTo(level, centerX, y, centerZ, Set.of(), player.getYRot(), player.getXRot())) {
            return MapTeleportAckPayload.of(TeleportStatus.UNAVAILABLE);
        }
        player.resetFallDistance();
        return new MapTeleportAckPayload(TeleportStatus.SUCCESS, x, y, z);
    }

    private static boolean isUnsafeLandingBlock(BlockState state) {
        return EntityType.PLAYER.isBlockDangerous(state) || state.getFluidState().is(FluidTags.LAVA);
    }
}
