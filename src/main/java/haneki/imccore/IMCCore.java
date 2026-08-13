package haneki.imccore;

import haneki.imccore.data.VaultSavedData;
import haneki.imccore.data.VaultType;
import haneki.imccore.text.stringParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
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

import java.io.*;

import static net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent.UsePhase.ITEM_AFTER_BLOCK;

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
        MinecraftServer server = event.getServer();
        VaultSavedData.INSTANCE.clear();
        ServerLevel overworld = server.overworld();
        VaultSavedData.INSTANCE = overworld.getDataStorage().computeIfAbsent(VaultSavedData.getPersistentStateType(server), "imcc_vault");
        VaultSavedData.INSTANCE.setDirty();
        try (Writer writer = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream("pid"), "utf-8"))) {
            long pid = ProcessHandle.current().pid();
            writer.write(Long.toString(pid));
        } catch (IOException ignored) {}
    }

    @SubscribeEvent
    public void serverStarted(ServerStartedEvent event) {

    }

    @SubscribeEvent
    public void onRegisterChat(ServerChatEvent event){
        event.setMessage(stringParser.stringToText(event.getMessage().getString()));
    }

    @SubscribeEvent
    public void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event){
        Player player = event.getEntity();
        if (VaultSavedData.INSTANCE.exist(player.getUUID())){
            if (!VaultSavedData.INSTANCE.getPlayerVaults(player.getUUID()).isEmpty()) {
                VaultSavedData.INSTANCE.getPlayerVaults(player.getUUID()).forEach((vault, vi) -> {
                    if (vi.getType() == VaultType.GIFT) {
                        ClickEvent click = new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/gift open " + vault);
                        MutableComponent link = Component.literal("\uD83C\uDF81");
                        if (vi.getDisplayName().getString().isBlank()) {
                            link.append("神秘礼品");
                        } else {
                            link.append(vi.getDisplayName());
                        }
                        player.sendSystemMessage(link.setStyle(link.getStyle().withClickEvent(click)));
                    }
                });
            }
        }
    }

    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent event){
        String block = BuiltInRegistries.BLOCK.getKey(event.getState().getBlock()).toString();
        if (Config.Restricted_Item.get().contains(block)){
            if (!Config.Restricted_Dimension.get().contains(((Level) event.getLevel()).dimension().location().toString())){
                event.getPlayer().sendSystemMessage(Component.literal("你只能在以下维度破坏 " + block).withColor(-65536));
                for (String s : Config.Restricted_Dimension.get()) {
                    event.getPlayer().sendSystemMessage(Component.literal(s));
                }
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public void onBlockPlace(BlockEvent.EntityPlaceEvent event){
        String block = BuiltInRegistries.BLOCK.getKey(event.getState().getBlock()).toString();
        if (Config.Restricted_Item.get().contains(block)){
            if (!Config.Restricted_Dimension.get().contains(((Level) event.getLevel()).dimension().location().toString())){
                Entity e = event.getEntity();
                if (e instanceof Player){
                    e.sendSystemMessage(Component.literal("你只能在以下维度放置 " + block).withColor(-65536));
                    for (String s : Config.Restricted_Dimension.get()) {
                        e.sendSystemMessage(Component.literal(s));
                    }
                }
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public void onItemUse(UseItemOnBlockEvent event){
        if (event.getUsePhase() == ITEM_AFTER_BLOCK){
            String item = BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem()).toString();
            if (Config.Restricted_Item.get().contains(item)){
                if (!Config.Restricted_Dimension.get().contains(event.getLevel().dimension().location().toString())){
                    event.getPlayer().sendSystemMessage(Component.literal("你只能在以下维度使用 " + item).withColor(-65536));
                    for (String s : Config.Restricted_Dimension.get()) {
                        event.getPlayer().sendSystemMessage(Component.literal(s));
                    }
                    event.setCanceled(true);
                }
            }
        }
    }

    @SubscribeEvent
    public void onEntityJoin(EntityJoinLevelEvent event){
        if (event.getEntity() instanceof TamableAnimal){
            event.getEntity().getPersistentData().putBoolean("apoth.no_pinata", true);
        }
    }
}
