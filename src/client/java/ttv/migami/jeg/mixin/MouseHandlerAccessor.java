package ttv.migami.jeg.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 26.4 dropped the public cursor position getters from {@link MouseHandler}. */
@Mixin(MouseHandler.class)
public interface MouseHandlerAccessor {
    @Accessor("xpos")
    double jeg$getXpos();

    @Accessor("ypos")
    double jeg$getYpos();
}
