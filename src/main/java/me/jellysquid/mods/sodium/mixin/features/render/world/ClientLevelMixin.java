package me.jellysquid.mods.sodium.mixin.features.render.world;

import me.jellysquid.mods.sodium.client.util.rand.XoRoShiRoRandom;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.AmbientParticleSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.WritableLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Random;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Optimizes the ambient particle path using the 1.16.5 ClientWorld API.
 */
@Mixin(value = ClientLevel.class, priority = 500)
public abstract class ClientLevelMixin extends Level {
    protected ClientLevelMixin(WritableLevelData levelData, ResourceKey<Level> dimension, DimensionType dimensionType,
                               Supplier<ProfilerFiller> profiler, boolean isClientSide, boolean isDebug, long biomeZoomSeed) {
        super(levelData, dimension, dimensionType, profiler, isClientSide, isDebug, biomeZoomSeed);
    }

    @Shadow
    protected abstract void trySpawnDripParticles(BlockPos pos, BlockState state, ParticleOptions particle, boolean isFaceSturdy);

    @Unique
    private BlockPos.MutableBlockPos embeddium$particlePos;

    @Unique
    private final Consumer<AmbientParticleSettings> embeddium$particleSettingsConsumer = settings -> {
        if (settings.canSpawn(this.random)) {
            BlockPos.MutableBlockPos pos = this.embeddium$particlePos;
            this.addParticle(settings.getOptions(),
                    (double) pos.getX() + this.random.nextDouble(),
                    (double) pos.getY() + this.random.nextDouble(),
                    (double) pos.getZ() + this.random.nextDouble(),
                    0.0D, 0.0D, 0.0D);
        }
    };

    /**
     * @author embeddedt
     * @reason Reuse a lightweight random implementation instead of allocating Random every client tick.
     */
    @Redirect(method = "animateTick", at = @At(value = "NEW", target = "()Ljava/util/Random;"))
    private Random embeddium$createLocalRandom() {
        return new XoRoShiRoRandom();
    }

    /**
     * @author embeddedt
     * @reason Preserve 1.16.5 particle behavior while avoiding a capturing lambda allocation per sampled block.
     */
    @Overwrite
    public void doAnimateTick(int xCenter, int yCenter, int zCenter, int radius, Random random,
                              boolean drawBarriers, BlockPos.MutableBlockPos pos) {
        int x = xCenter + this.random.nextInt(radius) - this.random.nextInt(radius);
        int y = yCenter + this.random.nextInt(radius) - this.random.nextInt(radius);
        int z = zCenter + this.random.nextInt(radius) - this.random.nextInt(radius);

        pos.set(x, y, z);

        BlockState blockState = this.getBlockState(pos);
        blockState.getBlock().animateTick(blockState, this, pos, random);

        FluidState fluidState = this.getFluidState(pos);
        if (!fluidState.isEmpty()) {
            fluidState.animateTick(this, pos, random);
            ParticleOptions dripParticle = fluidState.getDripParticle();
            if (dripParticle != null && this.random.nextInt(10) == 0) {
                boolean isFaceSturdy = blockState.isFaceSturdy(this, pos, Direction.DOWN);
                BlockPos below = pos.below();
                this.trySpawnDripParticles(below, this.getBlockState(below), dripParticle, isFaceSturdy);
            }
        }

        if (drawBarriers && blockState.is(Blocks.BARRIER)) {
            this.addParticle(ParticleTypes.BARRIER,
                    (double) x + 0.5D, (double) y + 0.5D, (double) z + 0.5D,
                    0.0D, 0.0D, 0.0D);
        }

        if (!blockState.isCollisionShapeFullBlock(this, pos)) {
            this.embeddium$particlePos = pos;
            this.getBiome(pos).getAmbientParticle().ifPresent(this.embeddium$particleSettingsConsumer);
        }
    }
}
