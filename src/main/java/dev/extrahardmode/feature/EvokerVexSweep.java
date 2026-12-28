package dev.extrahardmode.feature;

import dev.extrahardmode.ExtraHardModeMod;
import dev.extrahardmode.player.EhmAttachments;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * One pass over chunks that were already in a world when this sweep was armed.
 * Evokers and vexes found there are removed. A hunt mark goes back on the spawn
 * count instead of counting as a kill. A chunk is recorded once it has been
 * scanned, so a later hunt in that chunk stays.
 *
 * <p>The pass starts only when {@code config/tougher-sweep-evokers-vexes} is
 * present at server start. That file is removed and {@code tougher-evoker-sweep.on}
 * is written. Nothing is removed on a server that was not armed this way.
 */
public final class EvokerVexSweep {
    private static final String REQUEST = "tougher-sweep-evokers-vexes";
    private static final String ARMED = "tougher-evoker-sweep.on";
    private static final String CHUNKS = "tougher-evoker-sweep-chunks.txt";
    private static final String PENDING = "tougher-evoker-sweep-pending.txt";
    /** Chunks to bring in at startup, one {@code dimension|x|z} per line. Removed after they are scanned. */
    private static final String LOAD = "tougher-evoker-sweep-load.txt";
    private static final int LOAD_RADIUS = 1;
    /** Spawn chunks can start ticking just after the server reports ready. */
    private static final int CATCH_UP_TICKS = 200;

    private static boolean armed;
    private static int catchUpTicks;
    private static final Set<String> SWEPT = new HashSet<>();
    private static final Set<String> PENDING_CHUNKS = new HashSet<>();
    private static final List<String> DIRTY = new ArrayList<>();

    private EvokerVexSweep() {}

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(EvokerVexSweep::onStarted);
        ServerChunkEvents.CHUNK_LOAD.register(EvokerVexSweep::onChunkLoad);
        ServerEntityEvents.ENTITY_LOAD.register(EvokerVexSweep::onEntityLoad);
        ServerTickEvents.END_LEVEL_TICK.register(EvokerVexSweep::onLevelTick);
    }

    /** Apply hunt marks that were cleared while their owner was offline. */
    public static void claim(ServerPlayer player) {
        if (player == null) {
            return;
        }
        Path path = configDir().resolve(PENDING);
        if (!Files.exists(path)) {
            return;
        }
        String owner = player.getUUID().toString();
        List<String> keep = new ArrayList<>();
        List<String> mine = new ArrayList<>();
        try {
            for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
                String trimmed = line.trim();
                int space = trimmed.indexOf(' ');
                if (space <= 0) {
                    continue;
                }
                String who = trimmed.substring(0, space);
                String entityId = trimmed.substring(space + 1).trim();
                if (entityId.isEmpty()) {
                    continue;
                }
                if (owner.equals(who)) {
                    mine.add(entityId);
                } else {
                    keep.add(trimmed);
                }
            }
        } catch (IOException ex) {
            ExtraHardModeMod.LOGGER.error("EHM could not read hunt marks to release", ex);
            return;
        }
        if (mine.isEmpty()) {
            return;
        }
        WiseLessons.releaseMarks(player, mine);
        try {
            if (keep.isEmpty()) {
                Files.deleteIfExists(path);
            } else {
                Files.write(path, keep, StandardCharsets.UTF_8);
            }
        } catch (IOException ex) {
            ExtraHardModeMod.LOGGER.error("EHM could not update hunt marks to release", ex);
        }
    }

    private static void onStarted(MinecraftServer server) {
        armed = false;
        catchUpTicks = 0;
        SWEPT.clear();
        PENDING_CHUNKS.clear();
        DIRTY.clear();
        Path config = configDir();
        Path request = config.resolve(REQUEST);
        Path marker = config.resolve(ARMED);
        try {
            Files.createDirectories(config);
            if (Files.exists(request)) {
                Files.delete(request);
                Files.writeString(marker, "evokers and vexes\n", StandardCharsets.UTF_8);
            }
            if (!Files.exists(marker)) {
                return;
            }
            loadSwept(config.resolve(CHUNKS));
        } catch (IOException ex) {
            ExtraHardModeMod.LOGGER.error("EHM could not arm the evoker sweep", ex);
            return;
        }
        armed = true;
        catchUpTicks = CATCH_UP_TICKS;
        ExtraHardModeMod.LOGGER.info("EHM is clearing evokers and vexes already in this world, one chunk at a time.");
        for (ServerLevel level : server.getAllLevels()) {
            noteLoaded(level);
            sweepReady(level);
        }
        loadListed(server);
        flushDirty();
    }

    private static void onChunkLoad(ServerLevel level, LevelChunk chunk, boolean generated) {
        if (!armed || level == null || chunk == null) {
            return;
        }
        queue(level, chunk.getPos());
    }

    private static void onEntityLoad(Entity entity, ServerLevel level) {
        if (!armed || entity == null || level == null || !isTarget(entity)) {
            return;
        }
        String key = key(level, entity.chunkPosition());
        if (SWEPT.contains(key)) {
            return;
        }
        queue(level, entity.chunkPosition());
    }

    private static void onLevelTick(ServerLevel level) {
        if (!armed || level == null) {
            return;
        }
        if (catchUpTicks > 0) {
            noteLoaded(level);
            if (level.getServer() != null && level == level.getServer().overworld()) {
                catchUpTicks--;
            }
        }
        sweepReady(level);
        flushDirty();
    }

    /**
     * An empty server does not keep the chunks that still hold the ambush.
     * The load list names those chunks. Each one is brought in, scanned, and released.
     */
    private static void loadListed(MinecraftServer server) {
        Path path = configDir().resolve(LOAD);
        if (!Files.exists(path)) {
            return;
        }
        List<String> lines;
        try {
            lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            ExtraHardModeMod.LOGGER.error("EHM could not read chunks to clear", ex);
            return;
        }
        List<String> missed = new ArrayList<>();
        List<Held> held = new ArrayList<>();
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            int zBar = trimmed.lastIndexOf('|');
            int xBar = zBar <= 0 ? -1 : trimmed.lastIndexOf('|', zBar - 1);
            if (xBar < 0) {
                missed.add(trimmed);
                continue;
            }
            String dimension = trimmed.substring(0, xBar);
            int x;
            int z;
            try {
                x = Integer.parseInt(trimmed.substring(xBar + 1, zBar));
                z = Integer.parseInt(trimmed.substring(zBar + 1));
            } catch (NumberFormatException ex) {
                missed.add(trimmed);
                continue;
            }
            ServerLevel level = findLevel(server, dimension);
            if (level == null) {
                missed.add(trimmed);
                continue;
            }
            ChunkPos pos = new ChunkPos(x, z);
            String key = key(level, pos);
            if (SWEPT.contains(key)) {
                continue;
            }
            CompletableFuture<?> loading = level.getChunkSource()
                    .addTicketAndLoadWithRadius(TicketType.ENDER_PEARL, pos, LOAD_RADIUS);
            if (!loading.isDone()) {
                server.managedBlock(loading::isDone);
            }
            if (!loading.isCompletedExceptionally()) {
                level.waitForEntities(pos, LOAD_RADIUS);
            }
            queue(level, pos);
            held.add(new Held(level, pos));
        }
        for (ServerLevel level : server.getAllLevels()) {
            sweepReady(level);
        }
        flushDirty();
        for (Held ticket : held) {
            String key = key(ticket.level, ticket.pos);
            if (!SWEPT.contains(key)) {
                missed.add(key);
            }
            ticket.level.getChunkSource().removeTicketWithRadius(TicketType.ENDER_PEARL, ticket.pos, LOAD_RADIUS);
        }
        try {
            if (missed.isEmpty()) {
                Files.deleteIfExists(path);
            } else {
                Files.write(path, missed, StandardCharsets.UTF_8);
            }
        } catch (IOException ex) {
            ExtraHardModeMod.LOGGER.error("EHM could not update the chunk list to clear", ex);
        }
        server.saveEverything(false, true, true);
    }

    private static ServerLevel findLevel(MinecraftServer server, String dimension) {
        if (server == null || dimension == null || dimension.isEmpty()) {
            return null;
        }
        for (ServerLevel level : server.getAllLevels()) {
            if (dimension.equals(level.dimension().identifier().toString())) {
                return level;
            }
        }
        return null;
    }

    private record Held(ServerLevel level, ChunkPos pos) {}

    /** Queue chunks that are already ticking, and any loaded evoker or vex. */
    private static void noteLoaded(ServerLevel level) {
        level.getChunkSource().chunkMap.forEachBlockTickingChunk(chunk -> queue(level, chunk.getPos()));
        for (Entity entity : level.getAllEntities()) {
            if (isTarget(entity)) {
                queue(level, entity.chunkPosition());
            }
        }
    }

    private static void queue(ServerLevel level, ChunkPos pos) {
        if (pos == null) {
            return;
        }
        String key = key(level, pos);
        if (SWEPT.contains(key)) {
            return;
        }
        PENDING_CHUNKS.add(key);
    }

    private static void sweepReady(ServerLevel level) {
        if (PENDING_CHUNKS.isEmpty()) {
            return;
        }
        String dimension = level.dimension().identifier().toString();
        String prefix = dimension + "|";
        List<String> ready = new ArrayList<>();
        List<String> dropped = new ArrayList<>();
        for (String key : PENDING_CHUNKS) {
            if (!key.startsWith(prefix)) {
                continue;
            }
            int zBar = key.lastIndexOf('|');
            int xBar = zBar <= 0 ? -1 : key.lastIndexOf('|', zBar - 1);
            if (xBar < 0 || zBar <= xBar) {
                dropped.add(key);
                continue;
            }
            int x;
            int z;
            try {
                x = Integer.parseInt(key.substring(xBar + 1, zBar));
                z = Integer.parseInt(key.substring(zBar + 1));
            } catch (NumberFormatException ex) {
                dropped.add(key);
                continue;
            }
            if (!level.hasChunk(x, z)) {
                dropped.add(key);
                continue;
            }
            if (!level.areEntitiesLoaded(ChunkPos.pack(x, z))) {
                continue;
            }
            ready.add(key);
        }
        PENDING_CHUNKS.removeAll(dropped);
        if (ready.isEmpty()) {
            return;
        }
        Map<String, List<Entity>> found = new HashMap<>();
        collect(level, EntityTypes.EVOKER, found);
        collect(level, EntityTypes.VEX, found);
        for (String key : ready) {
            int evokers = 0;
            int vexes = 0;
            List<Entity> entities = found.get(key);
            if (entities != null) {
                for (Entity entity : entities) {
                    if (!(entity instanceof LivingEntity living) || !living.isAlive() || living.isRemoved()) {
                        continue;
                    }
                    if (living.getType() == EntityTypes.EVOKER) {
                        evokers++;
                    } else if (living.getType() == EntityTypes.VEX) {
                        vexes++;
                    }
                    releaseAndDiscard(living);
                }
            }
            markSwept(key);
            if (evokers + vexes > 0) {
                int bar = key.lastIndexOf('|');
                int xBar = key.lastIndexOf('|', bar - 1);
                ExtraHardModeMod.LOGGER.info(
                        "EHM removed {} evokers and {} vexes in {} chunk {}, {}",
                        evokers,
                        vexes,
                        dimension,
                        key.substring(xBar + 1, bar),
                        key.substring(bar + 1));
            }
        }
    }

    private static <T extends Entity> void collect(ServerLevel level, EntityType<T> type, Map<String, List<Entity>> into) {
        for (T entity : level.getEntities(type, entity -> entity.isAlive() && !entity.isRemoved())) {
            String key = key(level, entity.chunkPosition());
            into.computeIfAbsent(key, ignored -> new ArrayList<>()).add(entity);
        }
    }

    private static void releaseAndDiscard(LivingEntity living) {
        if (WiseLessons.isLessonMob(living)) {
            UUID owner = living.getAttached(EhmAttachments.EHM_WISE_LESSON_OWNER);
            String id = living.getStringUUID();
            if (owner != null && living.level() instanceof ServerLevel level && level.getServer() != null) {
                ServerPlayer player = level.getServer().getPlayerList().getPlayer(owner);
                if (player != null) {
                    WiseLessons.releaseMarks(player, List.of(id));
                } else {
                    rememberPending(owner, id);
                }
            }
            living.setAttached(EhmAttachments.EHM_WISE_LESSON_MOB, Boolean.FALSE);
        }
        living.discard();
    }

    private static void rememberPending(UUID owner, String entityId) {
        Path path = configDir().resolve(PENDING);
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(
                    path,
                    owner + " " + entityId + "\n",
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } catch (IOException ex) {
            ExtraHardModeMod.LOGGER.error("EHM could not remember a hunt mark for {}", owner, ex);
        }
    }

    private static void markSwept(String key) {
        PENDING_CHUNKS.remove(key);
        if (SWEPT.add(key)) {
            DIRTY.add(key);
        }
    }

    private static void flushDirty() {
        if (DIRTY.isEmpty()) {
            return;
        }
        Path path = configDir().resolve(CHUNKS);
        try {
            Files.createDirectories(path.getParent());
            Files.write(path, DIRTY, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            DIRTY.clear();
        } catch (IOException ex) {
            ExtraHardModeMod.LOGGER.error("EHM could not record swept chunks", ex);
        }
    }

    private static void loadSwept(Path path) throws IOException {
        if (!Files.exists(path)) {
            return;
        }
        for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty()) {
                SWEPT.add(trimmed);
            }
        }
    }

    private static boolean isTarget(Entity entity) {
        return entity.getType() == EntityTypes.EVOKER || entity.getType() == EntityTypes.VEX;
    }

    private static String key(ServerLevel level, ChunkPos pos) {
        return level.dimension().identifier() + "|" + pos.x() + "|" + pos.z();
    }

    private static Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }
}
