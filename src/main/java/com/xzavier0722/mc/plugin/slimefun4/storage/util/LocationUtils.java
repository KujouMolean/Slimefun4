package com.xzavier0722.mc.plugin.slimefun4.storage.util;

import city.norain.slimefun4.SlimefunExtended;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;

public class LocationUtils {
    /**
     * toLocation 解析结果复用缓存：同一位置 key 反复解析时直接返回共享实例，
     * 免去 substring/parseInt/getWorld/构造开销。返回的 Location 为共享只读实例，
     * 调用方不得修改。世界未加载（getWorld 为 null）的结果不入缓存，
     * 待世界加载后可重新解析；世界卸载时由 {@link #invalidateWorld(String)} 清除。
     */
    private static final Cache<String, Location> LOCATION_CACHE =
            CacheBuilder.newBuilder().maximumSize(262144).concurrencyLevel(16).build();

    /**
     * 将 {@link Location} 转换为数据库中使用的
     * 标准格式位置信息
     *
     * @param l {@link Location}
     * @return 标准化后的位置信息字符串
     */
    public static String getLocKey(Location l) {
        return l.getWorld().getName() + ";" + l.getBlockX() + ":" + l.getBlockY() + ":" + l.getBlockZ();
    }

    /**
     * 将 {@link Chunk} 转换为数据库中使用的
     * 标准格式区块信息
     *
     * @param chunk {@link Chunk}
     * @return 标准化后的区块信息字符串
     */
    public static String getChunkKey(Chunk chunk) {
        return chunk.getWorld().getName() + ";" + chunk.getX() + ":" + chunk.getZ();
    }

    public static String getChunkKey(Location loc) {
        return loc.getWorld().getName() + ";" + (loc.getBlockX() >> 4) + ":" + (loc.getBlockZ() >> 4);
    }

    public static Location toLocation(String lKey) {
        if (lKey == null || lKey.isEmpty()) {
            return null;
        }

        Location cached = LOCATION_CACHE.getIfPresent(lKey);
        if (cached != null) {
            return cached;
        }

        try {
            int semicolon = lKey.indexOf(';');
            int colon1 = lKey.indexOf(':', semicolon + 1);
            int colon2 = lKey.indexOf(':', colon1 + 1);

            Location location = new Location(
                    Bukkit.getWorld(lKey.substring(0, semicolon)),
                    Integer.parseInt(lKey.substring(semicolon + 1, colon1)),
                    Integer.parseInt(lKey.substring(colon1 + 1, colon2)),
                    Integer.parseInt(lKey.substring(colon2 + 1)));
            if (location.getWorld() != null) {
                LOCATION_CACHE.put(lKey, location);
            }
            return location;
        } catch (Exception e) {
            throw new RuntimeException("Unable to parse location [" + lKey + "]", e);
        }
    }

    /**
     * 世界卸载时清除该世界的全部位置缓存，避免缓存持有已卸载世界的引用。
     *
     * @param worldName 卸载的世界名
     */
    public static void invalidateWorld(String worldName) {
        String prefix = worldName + ";";
        LOCATION_CACHE.asMap().keySet().removeIf(key -> key.startsWith(prefix));
    }

    public static boolean isSameChunk(Chunk c1, Chunk c2) {
        return c1 == c2
                || (isSameWorld(c1.getWorld(), c2.getWorld()) && c1.getX() == c2.getX() && c1.getZ() == c2.getZ());
    }

    public static boolean isSameChunk(Location l1, Location l2) {
        return l1 == l2
                || (isSameWorld(l1.getWorld(), l2.getWorld())
                        && (l1.getBlockX() >> 4) == (l2.getBlockX() >> 4)
                        && (l1.getBlockZ() >> 4) == (l2.getBlockZ() >> 4));
    }

    public static boolean isSameLoc(Location l1, Location l2) {
        return l1 == l2
                || (isSameWorld(l1.getWorld(), l2.getWorld())
                        && l1.getBlockX() == l2.getBlockX()
                        && l1.getBlockY() == l2.getBlockY()
                        && l1.getBlockZ() == l2.getBlockZ());
    }

    public static Chunk toChunk(World w, String cKey) {
        int semicolon = cKey.indexOf(';');
        int colon = cKey.indexOf(':', semicolon + 1);
        int chunkX = Integer.parseInt(cKey.substring(semicolon + 1, colon));
        int chunkZ = Integer.parseInt(cKey.substring(colon + 1));
        if (SlimefunExtended.isAtLeast(1, 19, 4)) {
            return w.getChunkAt(chunkX, chunkZ, false);
        } else {
            return w.getChunkAt(chunkX, chunkZ);
        }
    }

    public static boolean isSameWorld(World w1, World w2) {
        return w1 == w2 || w1.getUID().equals(w2.getUID());
    }

    /**
     * 将位置转换为易读的文本
     *
     * 注意: 请不要将其用于数据库转换过程中!
     *
     * @param location 位置
     * @return 易读的位置文本
     */
    public static String locationToString(Location location) {
        if (location == null) {
            return "null";
        }

        return "[world="
                + location.getWorld().getName()
                + ",x="
                + location.getX()
                + ",y="
                + location.getY()
                + ",z="
                + location.getZ()
                + "]";
    }
}
