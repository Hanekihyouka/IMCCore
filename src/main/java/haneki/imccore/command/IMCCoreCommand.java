package haneki.imccore.command;

import haneki.imccore.IMCCore;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber(modid = IMCCore.MODID)
public class IMCCoreCommand {
    @SubscribeEvent
    public static void registerCommand(RegisterCommandsEvent event) {
        vault.register(event.getDispatcher());
        addLoreLine.register(event.getDispatcher());
        glow.register(event.getDispatcher());
        insertLoreLine.register(event.getDispatcher());
        removeGlow.register(event.getDispatcher());
        removeLore.register(event.getDispatcher());
        removeLoreLine.register(event.getDispatcher());
        removeName.register(event.getDispatcher());
        rename.register(event.getDispatcher());
        setLoreLine.register(event.getDispatcher());
        link.register(event.getDispatcher());
        gift.register(event.getDispatcher());
        mount.register(event.getDispatcher());
        status.register(event.getDispatcher());
    }
}
