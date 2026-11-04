package haneki.imccore.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** 一个礼物盒：来源、名称、时间和物品。个人礼物与系统礼物共用。 */
public class GiftBox {
    private final int id;
    @Nullable
    private final UUID sender;
    private final String senderName;
    private final long time;
    private final VaultInventory items;

    public GiftBox(int id, @Nullable UUID sender, String senderName, long time, int rows, Runnable changeListener) {
        this.id = id;
        this.sender = sender;
        this.senderName = senderName;
        this.time = time;
        this.items = new VaultInventory(rows, changeListener);
        this.items.setDefaultTitle(Component.literal("神秘礼品"));
    }

    public int getId() {
        return id;
    }

    /** 发送者 uuid，系统礼物为 null。 */
    @Nullable
    public UUID getSender() {
        return sender;
    }

    public String getSenderName() {
        return senderName;
    }

    public long getTime() {
        return time;
    }

    public VaultInventory getItems() {
        return items;
    }

    public Component getName() {
        return items.getDisplayName();
    }

    public void copyItemsFrom(VaultInventory source) {
        for (int i = 0; i < Math.min(items.getContainerSize(), source.getContainerSize()); i++) {
            items.getInventoryContents().set(i, source.getItem(i).copy());
        }
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("id", id);
        if (sender != null) tag.putUUID("sender", sender);
        tag.putString("sender_name", senderName);
        tag.putLong("time", time);
        tag.putInt("rows", items.getRows());
        if (items.hasCustomName()) {
            tag.putString("name", Component.Serializer.toJson(items.getCustomName(), registries));
        }
        tag.put("Items", items.saveToTag(registries));
        return tag;
    }

    public static GiftBox load(CompoundTag tag, HolderLookup.Provider registries, Runnable changeListener) {
        GiftBox box = new GiftBox(
                tag.getInt("id"),
                tag.hasUUID("sender") ? tag.getUUID("sender") : null,
                tag.getString("sender_name"),
                tag.getLong("time"),
                tag.contains("rows") ? tag.getInt("rows") : 3,
                changeListener);
        if (tag.contains("name")) {
            Component name = Component.Serializer.fromJson(tag.getString("name"), registries);
            if (name != null) box.items.setCustomNameSilently(name);
        }
        box.items.loadFromTag(tag.getCompound("Items"), registries);
        return box;
    }
}
