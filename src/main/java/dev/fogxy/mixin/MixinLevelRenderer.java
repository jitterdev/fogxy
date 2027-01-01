package dev.fogxy.mixin;

import dev.fogxy.fog.FogFrontier;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public class MixinLevelRenderer {
    //? if >=26.2 {
    /*@Inject(method = "render", at = @At("HEAD"))
    *///?} else {
    @Inject(method = "renderLevel", at = @At("HEAD"))
    //?}
    private void fogxy$tickFrontier(CallbackInfo ci) {
        FogFrontier.tick();
    }

    //? if >=26.2 {
    /*@Inject(method = "resetLevelRenderData", at = @At("HEAD"))
    private void fogxy$reset(CallbackInfo ci) {
        FogFrontier.reset();
    }
    *///?} else {
    @Inject(method = "setLevel", at = @At("HEAD"))
    private void fogxy$reset(CallbackInfo ci) {
        FogFrontier.reset();
    }
    //?}

    //? if >=1.21.8 && <1.21.10 {
    /*@Inject(method = "addMainPass", at = @At("HEAD"))
    private void fogxy$captureSky(
            com.mojang.blaze3d.framegraph.FrameGraphBuilder frame,
            net.minecraft.client.renderer.culling.Frustum frustum,
            net.minecraft.client.Camera camera,
            org.joml.Matrix4f matrix,
            com.mojang.blaze3d.buffers.GpuBufferSlice fog,
            boolean bl,
            boolean bl2,
            net.minecraft.client.DeltaTracker deltaTracker,
            net.minecraft.util.profiling.ProfilerFiller profiler,
            CallbackInfo ci) {
        FogFrontier.addSkyCapturePass(frame);
    }
    *///?} elif >=1.21.10 && <26.1.2 {
    /*@Inject(method = "addMainPass", at = @At("HEAD"))
    private void fogxy$captureSky(
            com.mojang.blaze3d.framegraph.FrameGraphBuilder frame,
            net.minecraft.client.renderer.culling.Frustum frustum,
            org.joml.Matrix4f matrix,
            com.mojang.blaze3d.buffers.GpuBufferSlice fog,
            boolean bl,
            net.minecraft.client.renderer.state.LevelRenderState state,
            net.minecraft.client.DeltaTracker deltaTracker,
            net.minecraft.util.profiling.ProfilerFiller profiler,
            CallbackInfo ci) {
        FogFrontier.addSkyCapturePass(frame);
    }
    *///?} elif >=26.1.2 && <26.2 {
    /*@Inject(method = "addMainPass", at = @At("HEAD"))
    private void fogxy$captureSky(
            com.mojang.blaze3d.framegraph.FrameGraphBuilder frame,
            net.minecraft.client.renderer.culling.Frustum frustum,
            org.joml.Matrix4fc matrix,
            com.mojang.blaze3d.buffers.GpuBufferSlice fog,
            boolean bl,
            net.minecraft.client.renderer.state.level.LevelRenderState state,
            net.minecraft.client.DeltaTracker deltaTracker,
            net.minecraft.util.profiling.ProfilerFiller profiler,
            net.minecraft.client.renderer.chunk.ChunkSectionsToRender chunks,
            CallbackInfo ci) {
        FogFrontier.addSkyCapturePass(frame);
    }
    *///?} elif >=26.2 {
    /*@Inject(method = "addMainPass", at = @At("HEAD"))
    private void fogxy$captureSky(
            com.mojang.blaze3d.framegraph.FrameGraphBuilder frame,
            net.minecraft.client.renderer.feature.FeatureRenderDispatcher.PreparedFrame features,
            com.mojang.blaze3d.buffers.GpuBufferSlice fog,
            net.minecraft.client.renderer.state.level.LevelRenderState state,
            net.minecraft.util.profiling.ProfilerFiller profiler,
            net.minecraft.client.renderer.chunk.ChunkSectionsToRender chunks,
            CallbackInfo ci) {
        FogFrontier.addSkyCapturePass(frame);
    }
    *///?} else {
    @Inject(method = "renderSky", at = @At("RETURN"))
    private void fogxy$captureSky(CallbackInfo ci) {
        FogFrontier.captureSky();
    }
    //?}
}
