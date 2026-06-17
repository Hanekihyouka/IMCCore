package haneki.imccore.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import haneki.imccore.text.stringParser;
import haneki.imccore.util.chatLinker;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;


public class link {
    static public void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("link")
                        .requires(CommandSourceStack::isPlayer)
                        .then(Commands.argument("website", StringArgumentType.greedyString())
                                .then(Commands.argument("description", StringArgumentType.greedyString())
                                        .executes(context -> broadcast(context.getSource(), StringArgumentType.getString(context, "website"), StringArgumentType.getString(context, "description"))))
                                .executes(context ->
                                {
                                    String website = StringArgumentType.getString(context, "website");
                                    int delimiter = website.indexOf(" ");
                                    return delimiter > -1 ?
                                            broadcast(context.getSource(), website.substring(0, delimiter), website.substring(delimiter + 1)) :
                                            broadcast(context.getSource(), website, "分享了一个链接。");
                                })
                        )

        );
    }

    public static int broadcast(CommandSourceStack source, String website, String description) {
        source.getServer().getPlayerList().broadcastSystemMessage(chatLinker.newChatWithLinks(website, stringParser.stringToText("<" + source.getTextName() + "> " + description)), false);
        return 1;
    }
}
