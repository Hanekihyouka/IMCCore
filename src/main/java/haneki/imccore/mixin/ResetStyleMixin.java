package haneki.imccore.mixin;

import haneki.imccore.text.CustomFormatting;
import haneki.imccore.text.ICustomStyle;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Style.class)
public class ResetStyleMixin implements ICustomStyle {

    @Shadow
    @Final
    @Nullable TextColor color;
    @Shadow
    @Final
    @Nullable Boolean bold;
    @Shadow
    @Final
    @Nullable Boolean italic;
    @Shadow
    @Final
    @Nullable Boolean strikethrough;
    @Shadow
    @Final
    @Nullable Boolean underlined;
    @Shadow
    @Final
    @Nullable Boolean obfuscated;
    @Shadow
    @Final
    @Nullable ClickEvent clickEvent;
    @Shadow
    @Final
    @Nullable HoverEvent hoverEvent;
    @Shadow
    @Final
    @Nullable String insertion;
    @Shadow
    @Final
    @Nullable ResourceLocation font;


    @Invoker("<init>")
    static Style create(
            @Nullable TextColor color,
            @Nullable Boolean bold,
            @Nullable Boolean italic,
            @Nullable Boolean underlined,
            @Nullable Boolean strikethrough,
            @Nullable Boolean obfuscated,
            @Nullable ClickEvent clickEvent,
            @Nullable HoverEvent hoverEvent,
            @Nullable String insertion,
            @Nullable ResourceLocation font
    ) {
        throw new AssertionError();
    }


    /**
     * @author Faewulf
     * @reason Reset case makes no sense!
     */
    @Override
    @Unique
    public Style ItemRename$withCustomFormatting(CustomFormatting... formattings) {
        TextColor textColor = this.color;
        Boolean boolean_ = this.bold;
        Boolean boolean2 = this.italic;
        Boolean boolean3 = this.strikethrough;
        Boolean boolean4 = this.underlined;
        Boolean boolean5 = this.obfuscated;

        for (CustomFormatting formatting : formattings) {

            // For default Formatting
            if (formatting.isFormatting()) {
                switch (formatting.getFormatting()) {
                    case OBFUSCATED:
                        boolean5 = true;
                        break;
                    case BOLD:
                        boolean_ = true;
                        break;
                    case STRIKETHROUGH:
                        boolean3 = true;
                        break;
                    case UNDERLINE:
                        boolean4 = true;
                        break;
                    case ITALIC:
                        boolean2 = true;
                        break;
                    case RESET: {
                        boolean_ = false;
                        boolean2 = false;
                        boolean3 = false;
                        boolean4 = false;
                        boolean5 = false;
                        textColor = null;
                    }
                    default:
                        textColor = TextColor.fromLegacyFormat(formatting.getFormatting());
                }
            } else if (formatting.isCustomColor()) {
                textColor = TextColor.fromRgb(formatting.getCustomColorCode());
            }
        }

        return create(textColor, boolean_, boolean2, boolean4, boolean3, boolean5, this.clickEvent, this.hoverEvent, this.insertion, this.font);
    }

}
