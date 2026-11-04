package haneki.imccore.command;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import haneki.imccore.Config;
import haneki.imccore.data.PlayerDataManager;
import haneki.imccore.data.PlayerVaultData;
import haneki.imccore.data.VaultInventory;
import haneki.imccore.text.stringParser;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.UUID;

/**
 * /vault create [rows] [name] | list | open &lt;id&gt; | rename &lt;id&gt; [name] | resize &lt;id&gt; &lt;rows&gt; | delete &lt;id&gt; [confirm]
 * 管理员(权限 2)：/vault admin &lt;player&gt; list | open &lt;id&gt; | delete &lt;id&gt;
 */
public class vault {
    private static final int DEFAULT_ROWS = 3;

    /** 解析“当前操作的是谁的保险库”：普通命令是自己，admin 命令是指定玩家。 */
    private interface OwnerResolver {
        UUID resolve(CommandContext<CommandSourceStack> c) throws CommandSyntaxException;
    }

    static public void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("vault").requires(CommandSourceStack::isPlayer);

        OwnerResolver self = c -> c.getSource().getPlayerOrException().getUUID();

        root.then(Commands.literal("create")
                .executes(c -> create(c, self, DEFAULT_ROWS, null))
                .then(Commands.argument("rows", IntegerArgumentType.integer(VaultInventory.MIN_ROWS, VaultInventory.MAX_ROWS))
                        .executes(c -> create(c, self, IntegerArgumentType.getInteger(c, "rows"), null))
                        .then(Commands.argument("name", StringArgumentType.greedyString())
                                .executes(c -> create(c, self, IntegerArgumentType.getInteger(c, "rows"), StringArgumentType.getString(c, "name"))))));

        root.then(Commands.literal("list").executes(c -> list(c, self, false)));

        root.then(Commands.literal("open").then(idArg(self).executes(c -> open(c, self))));

        root.then(Commands.literal("rename")
                .then(idArg(self)
                        .executes(c -> rename(c, self, null))
                        .then(Commands.argument("name", StringArgumentType.greedyString())
                                .executes(c -> rename(c, self, StringArgumentType.getString(c, "name"))))));

        root.then(Commands.literal("resize")
                .then(idArg(self)
                        .then(Commands.argument("rows", IntegerArgumentType.integer(VaultInventory.MIN_ROWS, VaultInventory.MAX_ROWS))
                                .executes(c -> resize(c, self)))));

        root.then(Commands.literal("delete")
                .then(idArg(self)
                        .executes(c -> delete(c, self, false))
                        .then(Commands.literal("confirm").executes(c -> delete(c, self, true)))));

        // 管理员：查看 / 打开 / 删除任意玩家的保险库
        OwnerResolver target = c -> {
            var profiles = GameProfileArgument.getGameProfiles(c, "player");
            if (profiles.size() != 1) {
                throw new com.mojang.brigadier.exceptions.SimpleCommandExceptionType(Component.literal("请指定且仅指定一名玩家。")).create();
            }
            GameProfile profile = profiles.iterator().next();
            return profile.getId();
        };
        root.then(Commands.literal("admin").requires(s -> s.hasPermission(2))
                .then(Commands.argument("player", GameProfileArgument.gameProfile())
                        .then(Commands.literal("list").executes(c -> list(c, target, true)))
                        .then(Commands.literal("open").then(idArg(target).executes(c -> open(c, target))))
                        .then(Commands.literal("delete")
                                .then(idArg(target)
                                        .executes(c -> delete(c, target, true))))));

        dispatcher.register(root);
    }

    private static RequiredArgumentBuilder<CommandSourceStack, Integer> idArg(OwnerResolver owner) {
        return Commands.argument("id", IntegerArgumentType.integer(1)).suggests((c, b) -> {
            try {
                PlayerDataManager.vaults(owner.resolve(c)).getVaults().keySet().forEach(id -> b.suggest(id));
            } catch (CommandSyntaxException ignored) {}
            return b.buildFuture();
        });
    }

    private static int create(CommandContext<CommandSourceStack> c, OwnerResolver owner, int rows, String name) throws CommandSyntaxException {
        PlayerVaultData data = PlayerDataManager.vaults(owner.resolve(c));
        int max = Config.Max_Vaults_Per_Player.get();
        if (data.size() >= max) {
            c.getSource().sendFailure(Component.literal("保险库数量已达上限 (" + max + ")。"));
            return 0;
        }
        int id = data.create(rows, name == null ? null : stringParser.stringToText(name));
        c.getSource().sendSuccess(() -> Component.literal("已创建保险库 #" + id + "。").append(openLink(id)), false);
        return id;
    }

    private static int list(CommandContext<CommandSourceStack> c, OwnerResolver owner, boolean admin) throws CommandSyntaxException {
        UUID uuid = owner.resolve(c);
        PlayerVaultData data = PlayerDataManager.vaults(uuid);
        if (data.size() == 0) {
            c.getSource().sendSystemMessage(Component.literal("没有可用的保险库。"));
            return 0;
        }
        String ownerName = c.getSource().getServer().getProfileCache().get(uuid).map(GameProfile::getName).orElse(uuid.toString());
        c.getSource().sendSystemMessage(Component.literal("保险库列表 (" + data.size() + "/" + Config.Max_Vaults_Per_Player.get() + ")" + (admin ? " [" + ownerName + "]" : "") + "，点击打开："));
        data.getVaults().forEach((id, inv) -> {
            long used = inv.getInventoryContents().stream().filter(s -> !s.isEmpty()).count();
            MutableComponent line = Component.literal("📦 #" + id + " ").append(inv.getDisplayName())
                    .append(Component.literal(" (" + used + "/" + inv.getContainerSize() + ")"));
            String cmd = admin ? "/vault admin " + ownerName + " open " + id : "/vault open " + id;
            c.getSource().sendSystemMessage(line.withStyle(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, cmd))));
        });
        return data.size();
    }

    private static MutableComponent openLink(int id) {
        String cmd = "/vault open " + id;
        return Component.literal(" [打开]").withStyle(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, cmd)));
    }

    private static VaultInventory find(CommandContext<CommandSourceStack> c, OwnerResolver owner) throws CommandSyntaxException {
        int id = IntegerArgumentType.getInteger(c, "id");
        VaultInventory inv = PlayerDataManager.vaults(owner.resolve(c)).get(id);
        if (inv == null) c.getSource().sendFailure(Component.literal("不存在的保险库: #" + id));
        return inv;
    }

    private static int open(CommandContext<CommandSourceStack> c, OwnerResolver owner) throws CommandSyntaxException {
        VaultInventory inv = find(c, owner);
        if (inv == null) return 0;
        c.getSource().getPlayerOrException().openMenu(inv);
        return 1;
    }

    private static int rename(CommandContext<CommandSourceStack> c, OwnerResolver owner, String name) throws CommandSyntaxException {
        VaultInventory inv = find(c, owner);
        if (inv == null) return 0;
        inv.setCustomName(name == null ? Component.empty() : stringParser.stringToText(name));
        c.getSource().sendSuccess(() -> Component.literal(name == null ? "已清除名称。" : "已重命名。"), false);
        return 1;
    }

    private static int resize(CommandContext<CommandSourceStack> c, OwnerResolver owner) throws CommandSyntaxException {
        VaultInventory inv = find(c, owner);
        if (inv == null) return 0;
        int rows = IntegerArgumentType.getInteger(c, "rows");
        if (!inv.resize(rows)) {
            c.getSource().sendFailure(Component.literal("无法调整：保险库正在被打开，或要裁掉的格子里还有物品。"));
            return 0;
        }
        c.getSource().sendSuccess(() -> Component.literal("保险库现在有 " + rows + " 行。"), false);
        return 1;
    }

    private static int delete(CommandContext<CommandSourceStack> c, OwnerResolver owner, boolean confirmed) throws CommandSyntaxException {
        VaultInventory inv = find(c, owner);
        if (inv == null) return 0;
        int id = IntegerArgumentType.getInteger(c, "id");
        if (inv.isInUse()) {
            c.getSource().sendFailure(Component.literal("保险库正在被打开，无法删除。"));
            return 0;
        }
        if (!inv.isEmpty() && !confirmed) {
            c.getSource().sendFailure(Component.literal("保险库 #" + id + " 里还有物品，删除后将永久丢失。确认请输入 /vault delete " + id + " confirm"));
            return 0;
        }
        PlayerDataManager.vaults(owner.resolve(c)).delete(id);
        c.getSource().sendSuccess(() -> Component.literal("已删除保险库 #" + id + "。"), false);
        return 1;
    }
}
