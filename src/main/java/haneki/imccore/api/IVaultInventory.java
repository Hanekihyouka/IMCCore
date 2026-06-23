package haneki.imccore.api;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.item.ItemStack;


public interface IVaultInventory extends Container, MenuProvider {

    NonNullList<ItemStack> getInventoryContents();

    CompoundTag saveToTag(HolderLookup.Provider provider);

    void setMenuBuilder(MenuBuilder builder);
}
