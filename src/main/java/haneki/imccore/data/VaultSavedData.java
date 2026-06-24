package haneki.imccore.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class VaultSavedData extends SavedData {
    public static VaultSavedData INSTANCE = new VaultSavedData();
    private final Map<UUID, Map<UUID, VaultInventory>> vaults = new HashMap<>();

    public void clear() {
        vaults.clear();
    }

    public static SavedData.Factory<VaultSavedData> getPersistentStateType(MinecraftServer server) {
        return new SavedData.Factory<>(VaultSavedData::new, (nbt, lookupRegistry) -> VaultSavedData.load(nbt, lookupRegistry, server), null);
    }

    public boolean exist(UUID player_uuid){
        return vaults.containsKey(player_uuid);
    }

    public boolean exist(UUID player_uuid, UUID vault_uuid){
        return exist(player_uuid) && vaults.get(player_uuid).containsKey(vault_uuid);
    }

    public void addVault(UUID player_uuid, UUID vault_uuid, VaultInventory vaultInventory){
        if (exist(player_uuid)){
            if (!exist(player_uuid, vault_uuid)){
                vaults.get(player_uuid).put(vault_uuid, vaultInventory);
            }
        }else {
            Map<UUID, VaultInventory> thisPlayerVaults = new HashMap<>();
            thisPlayerVaults.put(vault_uuid, vaultInventory);
            vaults.put(player_uuid,thisPlayerVaults);
        }
    }

    public void createEmptyVault(UUID player_uuid, UUID vault_uuid){
        addVault(player_uuid, vault_uuid, new VaultInventory(NonNullList.withSize(27, ItemStack.EMPTY)));
        INSTANCE.setDirty();
    }

    public void deleteVault(UUID player_uuid, UUID vault_uuid){
        if (exist(player_uuid)){
            vaults.get(player_uuid).remove(vault_uuid);
        }
        INSTANCE.setDirty();
    }

    public Map<UUID, Map<UUID, VaultInventory>> get(){
        return vaults;
    }

    public VaultInventory getVaultOrCreate(UUID player_uuid, UUID vault_uuid) {
        if (!exist(player_uuid, vault_uuid)) {
            createEmptyVault(player_uuid, vault_uuid);
        }
        return vaults.get(player_uuid).get(vault_uuid);
    }

    public Map<UUID, VaultInventory> getPlayerVaults(UUID player_uuid){
        return vaults.get(player_uuid);
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag compound, HolderLookup.@NotNull Provider registries) {
        CompoundTag vault = new CompoundTag();
        ListTag playerCompounds = new ListTag();
        vaults.forEach((player_uuid, players) -> {
            CompoundTag player = new CompoundTag();
            player.putUUID("player_uuid", player_uuid);
            ListTag vaultCompounds = new ListTag();
            players.forEach((vault_uuid, vaultInventory) -> {
                CompoundTag vaultCompound = new CompoundTag();
                vaultCompound.putInt("type", vaultInventory.getType().ordinal());
                vaultCompound.putUUID("vault_uuid", vault_uuid);
                if (!vaultInventory.getDisplayName().getString().isBlank()){
                    vaultCompound.putString("name", Component.Serializer.toJson(vaultInventory.getDisplayName(), registries));
                }
                vaultCompound.put("Inventory", vaultInventory.saveToTag(registries));
                vaultCompounds.add(vaultCompound);
            });
            player.put("vaults", vaultCompounds);
            playerCompounds.add(player);
        });
        vault.put("players", playerCompounds);
        compound.put("vault", vault);
        return compound;
    }

    public static VaultSavedData load(CompoundTag compound, HolderLookup.Provider registries, MinecraftServer server) {
        INSTANCE.clear();
        compound.getCompound("vault").getList("players", Tag.TAG_COMPOUND).forEach(player -> {
            CompoundTag playerCompound = (CompoundTag) player;
            playerCompound.getList("vaults", Tag.TAG_COMPOUND).forEach(vaultCompound -> {
                CompoundTag vaultInstance = (CompoundTag) vaultCompound;
                NonNullList<ItemStack> vaultInventoryItems = NonNullList.withSize(27, ItemStack.EMPTY);
                ContainerHelper.loadAllItems(vaultInstance.getCompound("Inventory"), vaultInventoryItems, registries);
                VaultInventory vi = new VaultInventory(vaultInventoryItems);
                if (vaultInstance.contains("type")){
                    vi.setType(vaultInstance.getInt("type"));
                }
                if (vaultInstance.contains("name")){
                    vi.setDisplayname(Component.Serializer.fromJson(vaultInstance.getString("name"), registries));
                }
                INSTANCE.addVault(playerCompound.getUUID("player_uuid"), vaultInstance.getUUID("vault_uuid"), vi);
            });
        });
        return INSTANCE;
    }
}
