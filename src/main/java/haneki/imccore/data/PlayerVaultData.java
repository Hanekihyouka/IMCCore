package haneki.imccore.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

import java.nio.file.Path;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

/** 单个玩家的保险库数据：world/data/imcc_vault/&lt;uuid&gt;/vault.dat */
public class PlayerVaultData extends PersistentFile {
    private int nextId = 1;
    private final Map<Integer, VaultInventory> vaults = new TreeMap<>();

    public PlayerVaultData(Path file) {
        super(file);
    }

    public Map<Integer, VaultInventory> getVaults() {
        return Collections.unmodifiableMap(vaults);
    }

    public VaultInventory get(int id) {
        return vaults.get(id);
    }

    public int size() {
        return vaults.size();
    }

    public int create(int rows, Component name) {
        int id = nextId++;
        vaults.put(id, newInventory(id, rows, name));
        setDirty();
        return id;
    }

    public boolean delete(int id) {
        if (vaults.remove(id) == null) return false;
        setDirty();
        return true;
    }

    private VaultInventory newInventory(int id, int rows, Component name) {
        VaultInventory inv = new VaultInventory(rows, this::setDirty);
        inv.setDefaultTitle(Component.literal("保险库 #" + id));
        if (name != null) inv.setCustomNameSilently(name);
        return inv;
    }

    @Override
    protected CompoundTag serialize(HolderLookup.Provider registries) {
        CompoundTag root = new CompoundTag();
        root.putInt("next_id", nextId);
        ListTag list = new ListTag();
        vaults.forEach((id, inv) -> {
            CompoundTag tag = new CompoundTag();
            tag.putInt("id", id);
            tag.putInt("rows", inv.getRows());
            if (inv.hasCustomName()) {
                tag.putString("name", Component.Serializer.toJson(inv.getCustomName(), registries));
            }
            tag.put("Items", inv.saveToTag(registries));
            list.add(tag);
        });
        root.put("vaults", list);
        return root;
    }

    @Override
    protected void deserialize(CompoundTag root, HolderLookup.Provider registries) {
        vaults.clear();
        int maxId = 0;
        for (Tag t : root.getList("vaults", Tag.TAG_COMPOUND)) {
            CompoundTag tag = (CompoundTag) t;
            int id = tag.getInt("id");
            Component name = tag.contains("name") ? Component.Serializer.fromJson(tag.getString("name"), registries) : null;
            VaultInventory inv = newInventory(id, tag.getInt("rows"), name);
            inv.loadFromTag(tag.getCompound("Items"), registries);
            vaults.put(id, inv);
            maxId = Math.max(maxId, id);
        }
        nextId = Math.max(root.getInt("next_id"), maxId + 1);
    }
}
