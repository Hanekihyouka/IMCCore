package haneki.imccore;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.ConfigValue<List<? extends String>> Restricted_Item = BUILDER
            .comment("限制使用的物品或方块。")
            .defineListAllowEmpty("Restricted_Item", List.of("chancecubes:chance_cube", "chancecubes:giant_chance_cube", "chancecubes:compact_giant_chance_cube"), () -> "", Config::validateItemName);

    public static final ModConfigSpec.ConfigValue<List<? extends String>> Restricted_Dimension = BUILDER
            .comment("限制到特定维度。")
            .defineListAllowEmpty("Restricted_Dimension", List.of("resource_world:overworld", "resource_world:nether", "resource_world:end", "resource_world:twilight"), () -> "", (o) -> true);

    public static final ModConfigSpec.IntValue Max_Vaults_Per_Player = BUILDER
            .comment("每名玩家最多可以创建的保险库数量。")
            .defineInRange("Max_Vaults_Per_Player", 10, 1, 1000);

    static final ModConfigSpec SPEC = BUILDER.build();

    private static boolean validateItemName(final Object obj) {
        return obj instanceof String itemName && BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(itemName));
    }
}
