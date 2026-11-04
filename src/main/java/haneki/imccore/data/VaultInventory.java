package haneki.imccore.data;

import haneki.imccore.api.IVaultInventory;
import haneki.imccore.api.MenuBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * 通用的 9 x N 物品容器，保险库与礼物盒共用。
 * 容器本身不关心存储位置，只在内容变化时通过 {@code changeListener} 通知所属的数据对象。
 */
public class VaultInventory implements IVaultInventory {
    public static final int MIN_ROWS = 1;
    public static final int MAX_ROWS = 6;

    private NonNullList<ItemStack> contents;
    private final Runnable changeListener;
    private MenuBuilder menuBuilder = null;
    private Consumer<Player> closeListener = null;
    private Component customName = Component.empty();
    private Component defaultTitle = Component.empty();
    private int openCount = 0;

    public VaultInventory(int rows, Runnable changeListener) {
        this.contents = NonNullList.withSize(clampRows(rows) * 9, ItemStack.EMPTY);
        this.changeListener = changeListener;
    }

    public static int clampRows(int rows) {
        return Math.max(MIN_ROWS, Math.min(MAX_ROWS, rows));
    }

    public int getRows() {
        return contents.size() / 9;
    }

    /** 尝试调整行数。缩小时被裁掉的格子必须为空，正在被打开时不允许调整。 */
    public boolean resize(int rows) {
        rows = clampRows(rows);
        if (isInUse()) return false;
        int newSize = rows * 9;
        for (int i = newSize; i < contents.size(); i++) {
            if (!contents.get(i).isEmpty()) return false;
        }
        NonNullList<ItemStack> next = NonNullList.withSize(newSize, ItemStack.EMPTY);
        for (int i = 0; i < Math.min(newSize, contents.size()); i++) {
            next.set(i, contents.get(i));
        }
        this.contents = next;
        setChanged();
        return true;
    }

    public boolean isInUse() {
        return openCount > 0;
    }

    @Override
    public void setMenuBuilder(MenuBuilder builder) {
        this.menuBuilder = builder;
    }

    public void setCloseListener(Consumer<Player> listener) {
        this.closeListener = listener;
    }

    @Override
    public NonNullList<ItemStack> getInventoryContents() {
        return this.contents;
    }

    @Override
    public CompoundTag saveToTag(HolderLookup.Provider provider) {
        CompoundTag result = new CompoundTag();
        ContainerHelper.saveAllItems(result, this.contents, provider);
        return result;
    }

    public void loadFromTag(CompoundTag tag, HolderLookup.Provider provider) {
        ContainerHelper.loadAllItems(tag, this.contents, provider);
    }

    @Override
    public int getContainerSize() {
        return contents.size();
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : this.contents) {
            if (!stack.isEmpty()) return false;
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return contents.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack result = ContainerHelper.removeItem(this.contents, slot, amount);
        if (!result.isEmpty()) setChanged();
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack result = ContainerHelper.takeItem(contents, slot);
        if (!result.isEmpty()) setChanged();
        return result;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.contents.set(slot, stack);
        stack.limitSize(this.getMaxStackSize(stack));
        setChanged();
    }

    @Override
    public void setChanged() {
        if (changeListener != null) changeListener.run();
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void startOpen(Player player) {
        openCount++;
    }

    @Override
    public void stopOpen(Player player) {
        openCount = Math.max(0, openCount - 1);
        if (closeListener != null) closeListener.accept(player);
    }

    @Override
    public void clearContent() {
        contents.clear();
        setChanged();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        if (menuBuilder != null) {
            return menuBuilder.build(id, inventory, this, getRows());
        }
        return switch (getRows()) {
            case 1 -> new ChestMenu(MenuType.GENERIC_9x1, id, inventory, this, 1);
            case 2 -> new ChestMenu(MenuType.GENERIC_9x2, id, inventory, this, 2);
            case 4 -> new ChestMenu(MenuType.GENERIC_9x4, id, inventory, this, 4);
            case 5 -> new ChestMenu(MenuType.GENERIC_9x5, id, inventory, this, 5);
            case 6 -> ChestMenu.sixRows(id, inventory, this);
            default -> ChestMenu.threeRows(id, inventory, this);
        };
    }

    /** 玩家自定义的名称，可能为空。 */
    public Component getCustomName() {
        return customName;
    }

    public void setCustomName(Component name) {
        this.customName = name;
        setChanged();
    }

    /** 加载数据时使用，不触发变更通知。 */
    public void setCustomNameSilently(Component name) {
        this.customName = name;
    }

    public boolean hasCustomName() {
        return !customName.getString().isBlank();
    }

    public void setDefaultTitle(Component title) {
        this.defaultTitle = title;
    }

    /** 菜单标题 / 列表显示名：有自定义名称则用自定义名称。 */
    @Override
    public Component getDisplayName() {
        return hasCustomName() ? customName : defaultTitle;
    }
}
