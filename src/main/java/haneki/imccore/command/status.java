package haneki.imccore.command;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public class status {
    static public void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("imc-status").executes(context ->{
                    if(context.getSource().getServer().isStopped()){
                        context.getSource().sendSystemMessage(Component.literal("0"));
                    }else {
                        context.getSource().sendSystemMessage(Component.literal("1"));
                    }
                    return 1;
                })
        );
    }
}
