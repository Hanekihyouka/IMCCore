package haneki.imccore.data;

import haneki.imccore.IMCCore;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** 一个以压缩 NBT (.dat) 存储的文件，带脏标记。写入先写临时文件再替换，避免写一半崩溃造成数据损坏。 */
public abstract class PersistentFile {
    protected final Path file;
    private boolean dirty = false;

    protected PersistentFile(Path file) {
        this.file = file;
    }

    public void setDirty() {
        this.dirty = true;
    }

    public boolean isDirty() {
        return dirty;
    }

    protected abstract CompoundTag serialize(HolderLookup.Provider registries);

    protected abstract void deserialize(CompoundTag tag, HolderLookup.Provider registries);

    /** 读取文件；文件不存在时创建并写入空数据；文件损坏时备份后重新创建。 */
    public void loadOrCreate(HolderLookup.Provider registries) {
        if (Files.exists(file)) {
            try {
                deserialize(NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()), registries);
                return;
            } catch (Exception e) {
                IMCCore.LOGGER.error("无法读取 {}，将备份并重新创建。", file, e);
                try {
                    Files.move(file, file.resolveSibling(file.getFileName() + ".corrupt-" + System.currentTimeMillis()));
                } catch (IOException ex) {
                    IMCCore.LOGGER.error("备份损坏文件失败: {}", file, ex);
                }
            }
        }
        setDirty();
        flush(registries);
    }

    public void flush(HolderLookup.Provider registries) {
        if (!dirty) return;
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            NbtIo.writeCompressed(serialize(registries), tmp);
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
            dirty = false;
        } catch (IOException e) {
            IMCCore.LOGGER.error("保存 {} 失败", file, e);
        }
    }
}
