package haneki.imccore.command;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import haneki.imccore.data.*;
import haneki.imccore.text.stringParser;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.List;
import java.util.function.Function;

/**
 * /gift list | open &lt;id&gt; | claim &lt;id&gt; | send &lt;player&gt; [name]
 * 管理员(权限 2)：/gift system create [name] | list | delete &lt;id&gt;
 */
public class gift {
    static public void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("gift").requires(CommandSourceStack::isPlayer)
                .then(Commands.literal("list").executes(gift::list))
                .then(Commands.literal("open")
                        .then(idArg(p -> PlayerDataManager.gifts(p.getUUID()).getGifts().stream().map(GiftBox::getId).toList())
                                .executes(gift::open)))
                .then(Commands.literal("claim")
                        .then(idArg(p -> PlayerDataManager.global().getUnclaimed(p.getUUID()).stream().map(e -> e.box.getId()).toList())
                                .executes(gift::claim)))
                .then(Commands.literal("send")
                        .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                .executes(c -> send(c, null))
                                .then(Commands.argument("name", StringArgumentType.greedyString())
                                        .executes(c -> send(c, StringArgumentType.getString(c, "name"))))))
                .then(Commands.literal("system").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("create")
                                .executes(c -> createSystem(c, null))
                                .then(Commands.argument("name", StringArgumentType.greedyString())
                                        .executes(c -> createSystem(c, StringArgumentType.getString(c, "name")))))
                        .then(Commands.literal("list").executes(gift::listSystem))
                        .then(Commands.literal("delete")
                                .then(idArg(p -> PlayerDataManager.global().getAll().stream().map(e -> e.box.getId()).toList())
                                        .executes(gift::deleteSystem)))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, Integer> idArg(Function<ServerPlayer, List<Integer>> ids) {
        return Commands.argument("id", IntegerArgumentType.integer(1)).suggests((c, b) -> {
            try {
                ids.apply(c.getSource().getPlayerOrException()).forEach(b::suggest);
            } catch (CommandSyntaxException ignored) {}
            return b.buildFuture();
        });
    }

    private static int list(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        PlayerGiftData personal = PlayerDataManager.gifts(player.getUUID());
        List<GlobalGiftData.Entry> system = PlayerDataManager.global().getUnclaimed(player.getUUID());
        if (personal.size() + system.size() == 0) {
            player.sendSystemMessage(Component.literal("当前没有礼物可以领取。"));
            return 0;
        }
        player.sendSystemMessage(Component.literal("点击打开以下礼物："));
        personal.getGifts().forEach(box -> player.sendSystemMessage(GiftService.personalLine(player.server, box)));
        system.forEach(e -> player.sendSystemMessage(GiftService.systemLine(e)));
        return personal.size() + system.size();
    }

    private static int open(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        PlayerGiftData data = PlayerDataManager.gifts(player.getUUID());
        int id = IntegerArgumentType.getInteger(c, "id");
        GiftBox box = data.get(id);
        if (box == null) {
            c.getSource().sendFailure(Component.literal("不存在的礼物: #" + id));
            return 0;
        }
        openBox(player, data, box);
        return 1;
    }

    /** 打开礼物盒让玩家自行取出物品；取空后关闭界面时礼物盒自动移除。 */
    private static void openBox(ServerPlayer player, PlayerGiftData data, GiftBox box) {
        VaultInventory items = box.getItems();
        items.setCloseListener(p -> {
            if (items.isEmpty() && !items.isInUse()) {
                data.remove(box.getId());
            }
        });
        player.openMenu(items);
    }

    private static int claim(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        int id = IntegerArgumentType.getInteger(c, "id");
        GlobalGiftData.Entry entry = PlayerDataManager.global().get(id);
        if (entry == null) {
            c.getSource().sendFailure(Component.literal("不存在的系统礼物: #" + id));
            return 0;
        }
        GiftBox copy = GiftService.claimSystemGift(player, entry);
        if (copy == null) {
            c.getSource().sendFailure(Component.literal("你已经领取过这份礼物了。"));
            return 0;
        }
        openBox(player, PlayerDataManager.gifts(player.getUUID()), copy);
        return 1;
    }

    private static int send(CommandContext<CommandSourceStack> c, String name) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        Collection<GameProfile> profiles = GameProfileArgument.getGameProfiles(c, "player");
        if (profiles.size() != 1) {
            c.getSource().sendFailure(Component.literal("请指定且仅指定一名玩家。"));
            return 0;
        }
        GameProfile target = profiles.iterator().next();
        player.sendSystemMessage(Component.literal("请把要送给 " + target.getName() + " 的物品放入界面，关闭界面后发送。"));
        Component title = name == null ? null : stringParser.stringToText(name);
        GiftService.openCompose(player, title == null ? Component.literal("送给 " + target.getName() + " 的礼物") : title, GiftService.PLAYER_GIFT_ROWS,
                content -> GiftService.sendToPlayer(player.server, player, target.getId(), target.getName(), title, content));
        return 1;
    }

    private static int createSystem(CommandContext<CommandSourceStack> c, String name) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        Component title = name == null ? null : stringParser.stringToText(name);
        player.sendSystemMessage(Component.literal("请把系统礼物的物品放入界面，关闭界面后发送给全服玩家。"));
        GiftService.openCompose(player, title == null ? Component.literal("系统礼物") : title, GiftService.SYSTEM_GIFT_ROWS, content -> {
            GiftService.createSystemGift(player.server, title, content);
            player.sendSystemMessage(Component.literal("系统礼物已创建。"));
        });
        return 1;
    }

    private static int listSystem(CommandContext<CommandSourceStack> c) {
        Collection<GlobalGiftData.Entry> all = PlayerDataManager.global().getAll();
        if (all.isEmpty()) {
            c.getSource().sendSystemMessage(Component.literal("没有系统礼物。"));
            return 0;
        }
        all.forEach(e -> c.getSource().sendSystemMessage(Component.literal("🎁 [系统 #" + e.box.getId() + "] ")
                .append(e.box.getName()).append(Component.literal(" 已领取: " + e.claimed.size()))));
        return all.size();
    }

    private static int deleteSystem(CommandContext<CommandSourceStack> c) {
        int id = IntegerArgumentType.getInteger(c, "id");
        if (!PlayerDataManager.global().remove(id)) {
            c.getSource().sendFailure(Component.literal("不存在的系统礼物: #" + id));
            return 0;
        }
        c.getSource().sendSuccess(() -> Component.literal("已删除系统礼物 #" + id + "。"), true);
        return 1;
    }
}
