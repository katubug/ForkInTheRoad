package net.shiroha233.roadweaver.worldgen.road.data;

import java.util.Locale;

/** Every block placed by roads that isn't the road itself or wood. */
public enum RoadBlock {
    BRIDGE_DECK,
    BRIDGE_PIER,
    BUOY_BASE,
    BUOY_POST,
    BUOY_LIGHT,
    LAMPPOST_BASE,
    LAMPPOST_WALL,
    LAMPPOST_LAMP,
    LAMPPOST_TOP,
    LANTERN,
    LANTERN_SUPPORT,
    EMBANKMENT,
    STONE_DECK,
    STONE_DECK_SLAB,
    SUPPORT_PILLAR;

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}
