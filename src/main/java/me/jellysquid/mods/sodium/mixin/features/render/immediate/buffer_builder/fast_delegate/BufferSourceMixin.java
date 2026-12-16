package me.jellysquid.mods.sodium.mixin.features.render.immediate.buffer_builder.fast_delegate;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import me.jellysquid.mods.sodium.client.render.vertex.buffer.ExtendedBufferBuilder;
import me.jellysquid.mods.sodium.client.render.vertex.buffer.SodiumBufferBuilder;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

// The core mixin that actually causes a SodiumBufferBuilder to be injected into render paths
@Mixin(MultiBufferSource.BufferSource.class)
public abstract class BufferSourceMixin {
    // Use a fastutil set to minimize allocation overhead when adding builders
    @Shadow
    @Final
    @Mutable
    protected final Set<BufferBuilder> startedBuffers = new ReferenceOpenHashSet<>();

    @Shadow
    @Final
    protected Map<RenderType, BufferBuilder> fixedBuffers;

    @Shadow
    protected Optional<RenderType> lastState;

    @Shadow
    public abstract void endBatch(RenderType type);

    @ModifyReturnValue(method = "getBuffer", at = @At("RETURN"))
    private VertexConsumer useFasterVertexConsumer(VertexConsumer vertexConsumer) {
        if (vertexConsumer instanceof ExtendedBufferBuilder bufferBuilder) {
            SodiumBufferBuilder replacement = bufferBuilder.sodium$getDelegate();
            if (replacement != null) {
                return replacement;
            }
        }
        return vertexConsumer;
    }

    /**
     * Vanilla's no-argument {@code endBatch()} flushes the shared builder from inside a lambda that compares the
     * result of {@code getBuffer()} against the shared builder with {@code ==}. Because {@code getBuffer()} now
     * returns the faster delegate, that comparison would never succeed and the last batch would not be drawn.
     *
     * <p>This used to patch that lambda by its SRG/synthetic name (silently failing with {@code require = 0} when the
     * name did not match). Instead, flush the pending batch ourselves right at the start of {@code endBatch()}; the
     * vanilla lambda then sees an empty {@code lastState} and does nothing.
     */
    @Inject(method = "endBatch()V", at = @At("HEAD"))
    private void embeddium$flushLastBatch(CallbackInfo ci) {
        Optional<RenderType> last = this.lastState;
        if (last.isPresent() && !this.fixedBuffers.containsKey(last.get())) {
            this.endBatch(last.get());
        }
    }
}
