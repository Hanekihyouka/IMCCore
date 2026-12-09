package haneki.imccore.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 管理所有保险库 / 礼物数据文件。仅在服务端主线程访问。
 * <pre>
 * world/data/imcc_vault/&lt;uuid&gt;/vault.dat
 * world/data/imcc_vault/&lt;uuid&gt;/gift.dat
 * world/data/imcc_global_gift.dat
 * </pre>
 * 已加载的数据常驻内存（单个玩家的数据很小），脏数据由 {@link #flush()} 定期写盘。
 */
public final class PlayerDataManager {
    private static final Map<UUID, PlayerVaultData> VAULTS = new HashMap<>();
    private static final Map<UUID, PlayerGiftData> GIFTS = new HashMap<>();
    private static GlobalGiftData global;
    private static Path root;
    private static HolderLookup.Provider registries;

    private PlayerDataManager() {}

    public static void init(MinecraftServer server) {
        VAULTS.clear();
        GIFTS.clear();
        registries = server.registryAccess();
        Path dataDir = server.getWorldPath(LevelResource.ROOT).resolve("data");
        root = dataDir.resolve("imcc_vault");
        global = new GlobalGiftData(dataDir.resolve("imcc_global_gift.dat"));
        global.loadOrCreate(registries);
    }

    public static void shutdown() {
        flush();
        VAULTS.clear();
        GIFTS.clear();
        global = null;
    }

    public static void flush() {
        if (global == null) return;
        global.flush(registries);
        VAULTS.values().forEach(d -> d.flush(registries));
        GIFTS.values().forEach(d -> d.flush(registries));
    }

    public static GlobalGiftData global() {
        return global;
    }

    public static PlayerVaultData vaults(UUID player) {
        return VAULTS.computeIfAbsent(player, id -> {
            PlayerVaultData data = new PlayerVaultData(root.resolve(id.toString()).resolve("vault.dat"));
            data.loadOrCreate(registries);
            return data;
        });
    }

    public static PlayerGiftData gifts(UUID player) {
        return GIFTS.computeIfAbsent(player, id -> {
            PlayerGiftData data = new PlayerGiftData(root.resolve(id.toString()).resolve("gift.dat"));
            data.loadOrCreate(registries);
            return data;
        });
    }

    /** 确保玩家的 vault.dat / gift.dat 存在（首次进服时创建）。 */
    public static void ensurePlayer(UUID player) {
        vaults(player);
        gifts(player);
    }
}
