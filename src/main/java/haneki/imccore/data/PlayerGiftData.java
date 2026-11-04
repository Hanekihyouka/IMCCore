package haneki.imccore.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/** 单个玩家收到的礼物：world/data/imcc_vault/&lt;uuid&gt;/gift.dat */
public class PlayerGiftData extends PersistentFile {
    private int nextId = 1;
    private final Map<Integer, GiftBox> gifts = new TreeMap<>();

    public PlayerGiftData(Path file) {
        super(file);
    }

    public Collection<GiftBox> getGifts() {
        return Collections.unmodifiableCollection(gifts.values());
    }

    @Nullable
    public GiftBox get(int id) {
        return gifts.get(id);
    }

    public int size() {
        return gifts.size();
    }

    /** 创建一个空礼物盒并加入列表，调用者负责填充物品。 */
    public GiftBox add(@Nullable UUID sender, String senderName, int rows) {
        GiftBox box = new GiftBox(nextId++, sender, senderName, System.currentTimeMillis(), rows, this::setDirty);
        gifts.put(box.getId(), box);
        setDirty();
        return box;
    }

    public boolean remove(int id) {
        if (gifts.remove(id) == null) return false;
        setDirty();
        return true;
    }

    @Override
    protected CompoundTag serialize(HolderLookup.Provider registries) {
        CompoundTag root = new CompoundTag();
        root.putInt("next_id", nextId);
        ListTag list = new ListTag();
        gifts.values().forEach(box -> list.add(box.save(registries)));
        root.put("gifts", list);
        return root;
    }

    @Override
    protected void deserialize(CompoundTag root, HolderLookup.Provider registries) {
        gifts.clear();
        int maxId = 0;
        for (Tag t : root.getList("gifts", Tag.TAG_COMPOUND)) {
            GiftBox box = GiftBox.load((CompoundTag) t, registries, this::setDirty);
            gifts.put(box.getId(), box);
            maxId = Math.max(maxId, box.getId());
        }
        nextId = Math.max(root.getInt("next_id"), maxId + 1);
    }
}
