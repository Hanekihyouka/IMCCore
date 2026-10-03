package haneki.imccore.mixin.ftbranks;

import dev.ftb.mods.ftbranks.FTBRanks;
import dev.ftb.mods.ftbranks.PlayerNameFormatting;
import dev.ftb.mods.ftbranks.api.FTBRanksAPI;
import dev.ftb.mods.ftbranks.impl.decorate.TextComponentParser;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.Team;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(PlayerNameFormatting.class)
public class PlayerNameFormattingMixin {
    /**
     * @author haneki
     * @reason we need more parser placeholder
     */
    @Overwrite
    public static Component formatPlayerName(Player player, Component originalName) {

        if (!(player instanceof ServerPlayer serverPlayer)) return originalName;

        String format = FTBRanksAPI.getPermissionValue(serverPlayer, "ftbranks.name_format").asString().orElse("");

        if (!format.isEmpty()) {
            try {
                return TextComponentParser.parse(format, s -> {
                    switch (s) {
                        case "name":
                            return originalName;
                        case "team":
                            Team team = FTBTeamsAPI.api().getManager().getTeamForPlayer((ServerPlayer) player).get();
                            return team.isPartyTeam() ? team.getColoredName() : Component.empty();
                        default:
                            return null;
                    }
                });
            } catch (Exception ex) {
                String s = "Error parsing " + format + ": " + ex;
                FTBRanks.LOGGER.error(s);
                return originalName;
            }
        } else {
            return originalName;
        }
    }

}
