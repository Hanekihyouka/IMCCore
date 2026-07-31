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

public class VaultInventory implements IVaultInventory {
    private final NonNullList<ItemStack> contents;

    private MenuBuilder menuBuilder = null;

    private Component displayname = Component.empty();

    private VaultType type = VaultType.VAULT;

    public VaultInventory(NonNullList<ItemStack> contents) {
        if (!contents.isEmpty()){
            this.contents = contents;
        }else {
            this.contents = NonNullList.withSize(27, ItemStack.EMPTY);
        }
    }

    @Override
    public void setMenuBuilder(MenuBuilder builder) {
        this.menuBuilder = builder;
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

    @Override
    public int getContainerSize() {
        return 27;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack itemstack : this.contents) {
            if (!itemstack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return contents.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack itemstack = ContainerHelper.removeItem(this.contents, slot, amount);
        if (!itemstack.isEmpty()) {
            this.setChanged();
        }
        return itemstack;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack result = ContainerHelper.takeItem(contents, slot);
        if (!result.isEmpty()) {
            this.setChanged();
        }
        return result;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.contents.set(slot, stack);
        if (stack.getCount() > this.getMaxStackSize()) {
            stack.setCount(this.getMaxStackSize());
        }
        this.setChanged();
    }

    @Override
    public void setChanged() {
        VaultSavedData.INSTANCE.setDirty();
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }


    @Override
    public void clearContent() {
        contents.clear();
        setChanged();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        if (menuBuilder != null) {
            return menuBuilder.build(id, inventory, this, getContainerSize() / 9);
        }
        return switch (getContainerSize()) {
            case 9 -> new ChestMenu(MenuType.GENERIC_9x1, id, inventory, this, 1);
            case 18 -> new ChestMenu(MenuType.GENERIC_9x2, id, inventory, this, 2);
            case 36 -> new ChestMenu(MenuType.GENERIC_9x4, id, inventory, this, 4);
            case 45 -> new ChestMenu(MenuType.GENERIC_9x5, id, inventory, this, 5);
            case 54 -> ChestMenu.sixRows(id, inventory, this);
            default -> ChestMenu.threeRows(id, inventory, this);
        };
    }

    @Override
    public Component getDisplayName() {
        return displayname;
    }

    public void setDisplayname(Component name){
        this.displayname = name;
    }

    public VaultType getType() {
        return type;
    }

    public void setType(VaultType vaultType) {
        this.type = vaultType;
    }

    public void setType(int vaultType) {
        switch (vaultType){
            case 0 : setType(VaultType.VAULT); break;
            case 1 : setType(VaultType.GIFT); break;
        }
    }
}
