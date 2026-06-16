package haneki.imccore;

import haneki.imccore.command.*;
import haneki.imccore.text.stringParser;
import net.neoforged.neoforge.event.ServerChatEvent;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

@Mod(IMCCore.MODID)
public class IMCCore {
    public static final String MODID = "imccore";
    public static final Logger LOGGER = LogUtils.getLogger();

    public IMCCore(IEventBus modEventBus, ModContainer modContainer) {

        modEventBus.addListener(this::commonSetup);
        NeoForge.EVENT_BUS.register(this);
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {

    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
    }

    @SubscribeEvent
    public void onRegisterChat(ServerChatEvent event){
        event.setMessage(stringParser.stringToText(event.getMessage().getString()));
    }
}
