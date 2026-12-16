package me.jellysquid.mods.sodium.mixin.core.matrix;

import com.mojang.math.Transformation;
import net.minecraftforge.client.extensions.IForgeTransformationMatrix;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Bridges the MCP name used by the 1.16.5 runtime to Forge's Transformation API.
 *
 * <p>In the Forge userdev runtime, vanilla BlockMath can retain the SRG invocations for
 * composition and inversion, while Transformation exposes those operations as Forge interface
 * default methods.
 */
@Mixin(value = Transformation.class, remap = false)
public abstract class TransformationMixin {
    @Unique(silent = true)
    public Transformation func_227985_a_(Transformation transformation) {
        return (Transformation) ((IForgeTransformationMatrix) (Object) this).compose(transformation);
    }

    @Unique(silent = true)
    public Transformation func_227987_b_() {
        return (Transformation) ((IForgeTransformationMatrix) (Object) this).inverse();
    }
}
