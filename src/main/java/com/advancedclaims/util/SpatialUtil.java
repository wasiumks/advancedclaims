package com.advancedclaims.util;

import com.advancedclaims.domain.ClaimData;
import org.bukkit.Location;

public final class SpatialUtil {

    private SpatialUtil() {}

    public static boolean isInside(Location loc, ClaimData c) {
        return loc.getBlockX() >= c.minX() && loc.getBlockX() <= c.maxX() &&
                loc.getBlockY() >= c.minY() && loc.getBlockY() <= c.maxY() &&
                loc.getBlockZ() >= c.minZ() && loc.getBlockZ() <= c.maxZ();
    }

    public static boolean isColliding(int minX1, int minY1, int minZ1, int maxX1, int maxY1, int maxZ1,
                                      ClaimData other) {
        return minX1 <= other.maxX() && maxX1 >= other.minX() &&
                minY1 <= other.maxY() && maxY1 >= other.minY() &&
                minZ1 <= other.maxZ() && maxZ1 >= other.minZ();
    }
}
