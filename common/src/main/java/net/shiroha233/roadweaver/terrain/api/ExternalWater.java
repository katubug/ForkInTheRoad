package net.shiroha233.roadweaver.terrain.api;

import net.minecraft.server.level.ServerLevel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// water other mods carve after noise (dynamic waters rivers), our sampling can't see it so bridges ask here
public final class ExternalWater {
    private static final Logger LOGGER = LoggerFactory.getLogger("roadweaver");
    private static volatile Source source;

    private ExternalWater() {}

    public interface Source {
        /**
         * @param ground the predicted ground height at this column
         * @return the water there, or null for none
         */
        Waterline at(ServerLevel level, int x, int z, int ground);

        /** true if it cancels structures its water reaches */
        boolean cancelsStructures();
    }

    public record Waterline(int bedY, int waterY) {
        public int depth() {
            return waterY - bedY;
        }
    }

    public static void register(Source s) {
        source = s;
    }

    public static boolean active() {
        return source != null;
    }

    public static boolean cancelsStructures() {
        Source s = source;
        return s != null && s.cancelsStructures();
    }

    public static Waterline at(ServerLevel level, int x, int z, int ground) {
        Source s = source;
        if (s == null || level == null) return null;
        try {
            return s.at(level, x, z, ground);
        } catch (Throwable failure) {
            // other mod changed under us, turn the compat off instead of breaking worldgen
            source = null;
            LOGGER.error("External water query failed, disabling that compat: {}", failure.toString(), failure);
            return null;
        }
    }
}
