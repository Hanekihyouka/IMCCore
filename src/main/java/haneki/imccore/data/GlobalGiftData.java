package haneki.imccore.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;

import java.nio.file.Path;
import java.util.*;

/** 系统礼物：world/data/imcc_global_gift.dat。每个礼物盒记录已领取过的玩家 uuid。 */
public class GlobalGiftData extends PersistentFile {
    public static class Entry {
        public final GiftBox box;
        public final Set<UUID> claimed = new HashSet<>();

        Entry(GiftBox box) {
            this.box = box;
        }
    }

    private int nextId = 1;
    private final Map<Integer, Entry> gifts = new TreeMap<>();

    public GlobalGiftData(Path file) {
        super(file);
    }

    public Collection<Entry> getAll() {
        return Collections.unmodifiableCollection(gifts.values());
    }

    public Entry get(int id) {
        return gifts.get(id);
    }

    /** 该玩家尚未领取的系统礼物。 */
    public List<Entry> getUnclaimed(UUID player) {
        List<Entry> result = new ArrayList<>();
        for (Entry e : gifts.values()) {
            if (!e.claimed.contains(player)) result.add(e);
        }
        return result;
    }

    public Entry add(String senderName, int rows) {
        GiftBox box = new GiftBox(nextId++, null, senderName, System.currentTimeMillis(), rows, this::setDirty);
        Entry entry = new Entry(box);
        gifts.put(box.getId(), entry);
        setDirty();
        return entry;
    }

    public boolean remove(int id) {
        if (gifts.remove(id) == null) return false;
        setDirty();
        return true;
    }

    /** 标记玩家已领取。返回 false 表示之前已经领取过。 */
    public boolean markClaimed(Entry entry, UUID player) {
        if (!entry.claimed.add(player)) return false;
        setDirty();
        return true;
    }

    @Override
    protected CompoundTag serialize(HolderLookup.Provider registries) {
        CompoundTag root = new CompoundTag();
        root.putInt("next_id", nextId);
        ListTag list = new ListTag();
        for (Entry e : gifts.values()) {
            CompoundTag tag = e.box.save(registries);
            ListTag claimed = new ListTag();
            e.claimed.forEach(uuid -> claimed.add(NbtUtils.createUUID(uuid)));
            tag.put("claimed", claimed);
            list.add(tag);
        }
        root.put("gifts", list);
        return root;
    }

    @Override
    protected void deserialize(CompoundTag root, HolderLookup.Provider registries) {
        gifts.clear();
        int maxId = 0;
        for (Tag t : root.getList("gifts", Tag.TAG_COMPOUND)) {
            CompoundTag tag = (CompoundTag) t;
            Entry entry = new Entry(GiftBox.load(tag, registries, this::setDirty));
            for (Tag c : tag.getList("claimed", Tag.TAG_INT_ARRAY)) {
                entry.claimed.add(NbtUtils.loadUUID(c));
            }
            gifts.put(entry.box.getId(), entry);
            maxId = Math.max(maxId, entry.box.getId());
        }
        nextId = Math.max(root.getInt("next_id"), maxId + 1);
    }
}
