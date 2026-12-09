package haneki.imccore.data;

import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/** 礼物的发送、领取与提醒逻辑。 */
public final class GiftService {
    public static final int PLAYER_GIFT_ROWS = 3;
    public static final int SYSTEM_GIFT_ROWS = 6;
    private static final int MAX_LISTED = 10;

    private GiftService() {}

    /** 打开一个空容器让玩家放入物品；关闭时若非空，则交给 {@code onFinish} 处理。 */
    public static void openCompose(ServerPlayer player, Component title, int rows, java.util.function.Consumer<VaultInventory> onFinish) {
        VaultInventory box = new VaultInventory(rows, null);
        box.setDefaultTitle(title);
        box.setCloseListener(p -> {
            if (box.isInUse()) return; // 仍有其他查看者
            if (box.isEmpty()) {
                p.sendSystemMessage(Component.literal("没有放入任何物品，已取消。"));
                return;
            }
            onFinish.accept(box);
        });
        player.openMenu(box);
    }

    /** 向目标玩家（可离线）发送礼物，并在其在线时立刻提醒。{@code name} 为空时使用默认名称。 */
    public static void sendToPlayer(MinecraftServer server, ServerPlayer sender, UUID target, String targetName, Component name, VaultInventory content) {
        PlayerGiftData data = PlayerDataManager.gifts(target);
        GiftBox box = data.add(sender.getUUID(), sender.getGameProfile().getName(), content.getRows());
        box.copyItemsFrom(content);
        if (name != null) box.getItems().setCustomName(name);
        content.clearContent();
        sender.sendSystemMessage(Component.literal("已将礼物发送给 " + targetName + "。"));
        ServerPlayer online = server.getPlayerList().getPlayer(target);
        if (online != null) {
            online.sendSystemMessage(Component.literal("🎁 " + sender.getGameProfile().getName() + " 送给你一份礼物！"));
            notifyPlayer(online);
        }
    }

    /** 创建系统礼物并提醒所有在线玩家。 */
    public static void createSystemGift(MinecraftServer server, Component name, VaultInventory content) {
        GlobalGiftData.Entry entry = PlayerDataManager.global().add("系统", content.getRows());
        entry.box.copyItemsFrom(content);
        if (name != null) entry.box.getItems().setCustomName(name);
        content.clearContent();
        server.getPlayerList().getPlayers().forEach(GiftService::notifyPlayer);
    }

    /** 领取系统礼物：标记已领取，并转为玩家自己的礼物盒（保证背包放不下时物品不会丢失）。返回新礼物盒。 */
    public static GiftBox claimSystemGift(ServerPlayer player, GlobalGiftData.Entry entry) {
        if (!PlayerDataManager.global().markClaimed(entry, player.getUUID())) return null;
        GiftBox copy = PlayerDataManager.gifts(player.getUUID()).add(null, entry.box.getSenderName(), entry.box.getItems().getRows());
        copy.copyItemsFrom(entry.box.getItems());
        if (entry.box.getItems().hasCustomName()) copy.getItems().setCustomName(entry.box.getItems().getCustomName());
        return copy;
    }

    /** 进服 / 收到新礼物时的提醒：列出个人礼物与尚未领取的系统礼物。 */
    public static void notifyPlayer(ServerPlayer player) {
        PlayerGiftData personal = PlayerDataManager.gifts(player.getUUID());
        List<GlobalGiftData.Entry> system = PlayerDataManager.global().getUnclaimed(player.getUUID());
        int total = personal.size() + system.size();
        if (total == 0) return;

        player.sendSystemMessage(Component.literal("🎁 你有 " + total + " 份礼物待领取，输入 /gift list 查看。"));
        int shown = 0;
        for (GiftBox box : personal.getGifts()) {
            if (shown++ >= MAX_LISTED) break;
            player.sendSystemMessage(personalLine(player.getServer(), box));
        }
        for (GlobalGiftData.Entry e : system) {
            if (shown++ >= MAX_LISTED) break;
            player.sendSystemMessage(systemLine(e));
        }
        if (total > MAX_LISTED) {
            player.sendSystemMessage(Component.literal("……还有 " + (total - MAX_LISTED) + " 份，使用 /gift list 查看全部。"));
        }
    }

    public static MutableComponent personalLine(MinecraftServer server, GiftBox box) {
        MutableComponent line = Component.literal("🎁 [#" + box.getId() + "] ").append(box.getName())
                .append(Component.literal(" - 来自 " + senderName(server, box) + " " + formatTime(box.getTime())));
        return line.withStyle(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/gift open " + box.getId())));
    }

    public static MutableComponent systemLine(GlobalGiftData.Entry e) {
        MutableComponent line = Component.literal("🎁 [系统 #" + e.box.getId() + "] ").append(e.box.getName())
                .append(Component.literal(" " + formatTime(e.box.getTime())));
        return line.withStyle(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/gift claim " + e.box.getId())));
    }

    public static String senderName(MinecraftServer server, GiftBox box) {
        UUID sender = box.getSender();
        if (sender == null) return box.getSenderName().isBlank() ? "系统" : box.getSenderName();
        Player online = server.getPlayerList().getPlayer(sender);
        if (online != null) return online.getGameProfile().getName();
        return box.getSenderName().isBlank() ? sender.toString() : box.getSenderName();
    }

    private static String formatTime(long millis) {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date(millis));
    }
}
