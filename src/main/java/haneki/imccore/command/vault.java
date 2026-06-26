package haneki.imccore.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import haneki.imccore.data.VaultInventory;
import haneki.imccore.data.VaultSavedData;
import haneki.imccore.text.stringParser;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.UUID;

public class vault {
    static public void register(CommandDispatcher<CommandSourceStack> dispatcher){
        dispatcher.register(
                Commands.literal("vault").requires(CommandSourceStack::isPlayer).requires(commandSourceStack -> commandSourceStack.hasPermission(2))
                    .then(Commands.literal("list")
                    .then(Commands.argument("player_uuid", StringArgumentType.string())
                        .executes(c->{
                            String player_uuid = StringArgumentType.getString(c, "player_uuid");
                            UUID uuid_p;
                            try {
                                uuid_p = UUID.fromString(player_uuid);
                            } catch (IllegalArgumentException exception) {
                                c.getSource().sendFailure(Component.literal("Invalid UUID: " + player_uuid));
                                return 0;
                            }
                            // 列出该玩家下的所有保险库
                            if (VaultSavedData.INSTANCE.getPlayerVaults(uuid_p) == null){
                                c.getSource().sendSystemMessage(Component.literal("没有可用的保险库。"));
                                return 1;
                            }
                            c.getSource().sendSystemMessage(Component.literal("该玩家有以下保险库，点击打开："));
                            VaultSavedData.INSTANCE.getPlayerVaults(uuid_p).keySet().forEach(key -> {
                                ClickEvent click = new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/vault open " + uuid_p + " " + key);
                                VaultInventory vi = VaultSavedData.INSTANCE.getVaultOrCreate(uuid_p, key);
                                MutableComponent link = Component.literal(key.toString());
                                switch (vi.getType()) {
                                    case GIFT:
                                        link.append("\uD83C\uDF81");
                                        break;
                                    default:
                                        link.append("\uD83D\uDCE6");
                                        break;
                                }
                                c.getSource().sendSystemMessage(link.setStyle(link.getStyle().withClickEvent(click)).append(vi.getDisplayName()));
                            });
                            return 1;
                        })
                    ).executes( c -> {
                            if (VaultSavedData.INSTANCE.get().isEmpty()){
                                c.getSource().sendSystemMessage(Component.literal("没有可用的保险库。"));
                            }else {
                                c.getSource().sendSystemMessage(Component.literal("以下玩家拥有保险库，点击查看："));
                                VaultSavedData.INSTANCE.get().forEach((player_uuid, vaults) -> {
                                    ClickEvent click = new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/vault open " + player_uuid);
                                    MutableComponent link = Component.literal(player_uuid + " ( " + vaults.size() + " )");
                                    c.getSource().sendSystemMessage(link.setStyle(link.getStyle().withClickEvent(click)));
                                });
                            }
                            return 1;
                        })
                    )
                    .then(Commands.literal("set_name")
                        .then(Commands.argument("player_uuid", StringArgumentType.string())
                        .then(Commands.argument("vault_uuid", StringArgumentType.string())
                        .then(Commands.argument("name", StringArgumentType.string())
                            .executes( c -> {
                                String player_uuid = StringArgumentType.getString(c, "player_uuid");
                                String vault_uuid = StringArgumentType.getString(c, "vault_uuid");
                                UUID uuid_p, uuid_v;
                                try {
                                    uuid_p = UUID.fromString(player_uuid);
                                    uuid_v = UUID.fromString(vault_uuid);
                                } catch (IllegalArgumentException exception) {
                                    c.getSource().sendFailure(Component.literal("Invalid UUID: " + player_uuid + " or " + vault_uuid));
                                    return 0;
                                }
                                String displayname = StringArgumentType.getString(c, "name");
                                VaultSavedData.INSTANCE.getVaultOrCreate(uuid_p, uuid_v).setDisplayname(stringParser.stringToText(displayname));
                                return 1;
                            })
                        )))
                    )
                    .then(Commands.literal("set_type")
                        .then(Commands.argument("player_uuid", StringArgumentType.string())
                        .then(Commands.argument("vault_uuid", StringArgumentType.string())
                        .then(Commands.argument("type", IntegerArgumentType.integer(0))
                            .executes( c -> {
                                String player_uuid = StringArgumentType.getString(c, "player_uuid");
                                String vault_uuid = StringArgumentType.getString(c, "vault_uuid");
                                UUID uuid_p, uuid_v;
                                try {
                                    uuid_p = UUID.fromString(player_uuid);
                                    uuid_v = UUID.fromString(vault_uuid);
                                } catch (IllegalArgumentException exception) {
                                    c.getSource().sendFailure(Component.literal("Invalid UUID: " + player_uuid + " or " + vault_uuid));
                                    return 0;
                                }
                                VaultSavedData.INSTANCE.getVaultOrCreate(uuid_p, uuid_v).setType(IntegerArgumentType.getInteger(c, "type"));
                                return 1;
                            })
                        )))
                    )
                    .then(Commands.literal("open")
                        .then(Commands.argument("player_uuid", StringArgumentType.string())
                        .then(Commands.argument("vault_uuid", StringArgumentType.string())
                            .executes(c -> {
                                String player_uuid = StringArgumentType.getString(c, "player_uuid");
                                String vault_uuid = StringArgumentType.getString(c, "vault_uuid");
                                UUID uuid_p, uuid_v;
                                try {
                                    uuid_p = UUID.fromString(player_uuid);
                                    uuid_v = UUID.fromString(vault_uuid);
                                } catch (IllegalArgumentException exception) {
                                    c.getSource().sendFailure(Component.literal("Invalid UUID: " + player_uuid + " or " + vault_uuid));
                                    return 0;
                                }
                                // 打开该保险库
                                ServerPlayer player;
                                Entity entity = c.getSource().getEntity();
                                if (entity instanceof ServerPlayer) {
                                    player = (ServerPlayer) entity;
                                    VaultInventory inventory = VaultSavedData.INSTANCE.getVaultOrCreate(uuid_p, uuid_v);
                                    player.openMenu(inventory);
                                }else {
                                    c.getSource().sendFailure(Component.literal("执行该命令的只能是玩家。"));
                                    return 0;
                                }
                                return 1;
                            })
                        ).executes(c -> {
                            String player_uuid = StringArgumentType.getString(c, "player_uuid");
                            UUID uuid_p;
                            try {
                                uuid_p = UUID.fromString(player_uuid);
                            } catch (IllegalArgumentException exception) {
                                c.getSource().sendFailure(Component.literal("Invalid UUID: " + player_uuid));
                                return 0;
                            }
                            // 列出该玩家下的所有保险库
                            if (VaultSavedData.INSTANCE.getPlayerVaults(uuid_p) == null){
                                c.getSource().sendSystemMessage(Component.literal("没有可用的保险库。"));
                                return 1;
                            }
                            c.getSource().sendSystemMessage(Component.literal("该玩家有以下保险库，点击打开："));
                            VaultSavedData.INSTANCE.getPlayerVaults(uuid_p).keySet().forEach(key -> {
                                ClickEvent click = new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/vault open " + uuid_p + " " + key);
                                VaultInventory vi = VaultSavedData.INSTANCE.getVaultOrCreate(uuid_p, key);
                                MutableComponent link = Component.literal(key.toString());
                                switch (vi.getType()){
                                    case GIFT : link.append("\uD83C\uDF81");break;
                                    default : link.append("\uD83D\uDCE6");break;
                                }
                                c.getSource().sendSystemMessage(link.setStyle(link.getStyle().withClickEvent(click)).append(vi.getDisplayName()));
                            });
                            return 1;
                        }))
                    )
                    .then(Commands.literal("delete")
                        .then(Commands.argument("player_uuid", StringArgumentType.string())
                        .then(Commands.argument("vault_uuid", StringArgumentType.string())
                            .executes( c -> {
                                String player_uuid = StringArgumentType.getString(c, "player_uuid");
                                String vault_uuid = StringArgumentType.getString(c, "vault_uuid");
                                UUID uuid_p, uuid_v;
                                try {
                                    uuid_p = UUID.fromString(player_uuid);
                                    uuid_v = UUID.fromString(vault_uuid);
                                } catch (IllegalArgumentException exception) {
                                    c.getSource().sendFailure(Component.literal("Invalid UUID: " + player_uuid + " or " + vault_uuid));
                                    return 0;
                                }
                                VaultSavedData.INSTANCE.deleteVault(uuid_p, uuid_v);
                                return 1;
                            })
                        ))
                    )
        );
    }
}
