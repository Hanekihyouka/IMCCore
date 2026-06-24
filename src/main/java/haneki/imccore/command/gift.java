package haneki.imccore.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import haneki.imccore.data.VaultInventory;
import haneki.imccore.data.VaultSavedData;
import haneki.imccore.data.VaultType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import java.util.UUID;

public class gift {
    static public void register(CommandDispatcher<CommandSourceStack> dispatcher){
        dispatcher.register(Commands.literal("gift").requires(CommandSourceStack::isPlayer)
            .then(Commands.literal("list")
                .executes( c -> {
                    ServerPlayer player;
                    Entity entity = c.getSource().getEntity();
                    if (entity instanceof ServerPlayer) {
                        player = (ServerPlayer) entity;
                        if (VaultSavedData.INSTANCE.getPlayerVaults(player.getUUID()).isEmpty()){
                            player.sendSystemMessage(Component.literal("当前没有礼物可以领取。"));
                            return 0;
                        }
                        player.sendSystemMessage(Component.literal("点击领取以下礼物。"));
                        VaultSavedData.INSTANCE.getPlayerVaults(player.getUUID()).forEach((vault, vi) -> {
                            if (vi.getType() == VaultType.GIFT){
                                ClickEvent click = new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/gift open " + vault);
                                MutableComponent link = Component.literal("\uD83C\uDF81");
                                if (vi.getDisplayName().getString().isBlank()){
                                    link.append("神秘礼品");
                                }else {
                                    link.append(vi.getDisplayName());
                                }
                                c.getSource().sendSystemMessage(link.setStyle(link.getStyle().withClickEvent(click)));
                            }
                        });
                        player.sendSystemMessage(Component.literal("请确保背包中留有空间，塞不下的物品将会消失。"));
                    }else {
                        c.getSource().sendFailure(Component.literal("执行该命令的只能是玩家。"));
                        return 0;
                    }
                    return 1;
                })
            )
            .then(Commands.literal("open")
                .then(Commands.argument("gift_uuid", StringArgumentType.string())
                    .executes( c -> {
                        String gift_uuid = StringArgumentType.getString(c, "gift_uuid");
                        UUID uuid_v;
                        try {
                            uuid_v = UUID.fromString(gift_uuid);
                        } catch (IllegalArgumentException exception) {
                            c.getSource().sendFailure(Component.literal("Invalid UUID: " + gift_uuid));
                            return 0;
                        }
                        ServerPlayer player;
                        Entity entity = c.getSource().getEntity();
                        if (entity instanceof ServerPlayer) {
                            player = (ServerPlayer) entity;
                            if (VaultSavedData.INSTANCE.getPlayerVaults(player.getUUID()).containsKey(uuid_v)){
                                VaultInventory vi = VaultSavedData.INSTANCE.getVaultOrCreate(player.getUUID(), uuid_v);
                                if (vi.getType() != VaultType.GIFT){
                                    c.getSource().sendFailure(Component.literal("不存在的礼物: " + gift_uuid));
                                    return 0;
                                }
                                vi.getInventoryContents().forEach(player::addItem);
                                VaultSavedData.INSTANCE.deleteVault(player.getUUID(), uuid_v);
                                player.sendSystemMessage(Component.literal("领取了。"));
                            }else {
                                c.getSource().sendFailure(Component.literal("不存在的礼物: " + gift_uuid));
                            }
                        }else {
                            c.getSource().sendFailure(Component.literal("执行该命令的只能是玩家。"));
                            return 0;
                        }
                        return 1;
                    })
                )
            )
        );
    }
}
