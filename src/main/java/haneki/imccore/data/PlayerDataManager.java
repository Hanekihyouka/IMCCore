package haneki.imccore.data;

import haneki.imccore.IMCCore;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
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
        migrateLegacy(dataDir.resolve("imcc_vault.dat"));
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

    /** 迁移旧版单文件 imcc_vault.dat：普通保险库 -> vault.dat，礼物类型 -> gift.dat。 */
    private static void migrateLegacy(Path legacy) {
        if (!Files.exists(legacy)) return;
        try {
            CompoundTag data = NbtIo.readCompressed(legacy, NbtAccounter.unlimitedHeap()).getCompound("data");
            int vaultCount = 0, giftCount = 0;
            for (Tag p : data.getCompound("vault").getList("players", Tag.TAG_COMPOUND)) {
                CompoundTag player = (CompoundTag) p;
                UUID owner = player.getUUID("player_uuid");
                for (Tag v : player.getList("vaults", Tag.TAG_COMPOUND)) {
                    CompoundTag old = (CompoundTag) v;
                    Component name = old.contains("name") ? Component.Serializer.fromJson(old.getString("name"), registries) : null;
                    VaultInventory target;
                    if (old.getInt("type") == 1) {
                        GiftBox box = gifts(owner).add(null, "系统", 3);
                        target = box.getItems();
                        giftCount++;
                    } else {
                        PlayerVaultData vd = vaults(owner);
                        target = vd.get(vd.create(3, null));
                        vaultCount++;
                    }
                    if (name != null) target.setCustomNameSilently(name);
                    target.loadFromTag(old.getCompound("Inventory"), registries);
                }
            }
            flush();
            Files.move(legacy, legacy.resolveSibling("imcc_vault.dat.migrated"));
            IMCCore.LOGGER.info("已迁移旧版保险库数据: {} 个保险库, {} 个礼物。", vaultCount, giftCount);
        } catch (IOException | RuntimeException e) {
            IMCCore.LOGGER.error("迁移旧版 imcc_vault.dat 失败，旧文件保持不变。", e);
        }
    }
}
