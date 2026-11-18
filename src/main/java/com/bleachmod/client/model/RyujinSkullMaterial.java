package com.bleachmod.client.model;

import com.bleachmod.Reference;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.logging.LogUtils;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** A skull-only material. Solar, eye, flame and shaderpack programs stay separate. */
@Mod.EventBusSubscriber(modid=Reference.MOD_ID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class RyujinSkullMaterial {
    private static ShaderInstance shader;
    private RyujinSkullMaterial(){ }
    public static ShaderInstance get(){return shader==null?RyujinSolarShader.get():shader;}
    public static boolean ready(){return shader!=null;}
    public static String status(){return shader==null?"static-fallback":"canonical-alpha-flow";}
    public static void configure(double tick,int owner,float strength){
        if(shader==null)return;
        shader.safeGetUniform("SceneSeconds").set((float)(tick*.05));
        shader.safeGetUniform("FlowStrength").set(strength);
        shader.safeGetUniform("OwnerPhase").set(Math.floorMod(owner,97)*.317F);
    }
    @SubscribeEvent public static void register(RegisterShadersEvent event){
        try{
            event.registerShader(new ShaderInstance(event.getResourceProvider(),Reference.id("ryujin_skull_flow"),
                    DefaultVertexFormat.NEW_ENTITY),loaded->{shader=loaded;
                LogUtils.getLogger().info("Ryujin skull flow material ready: animated RGB, canonical alpha/depth mask");});
        }catch(java.io.IOException|RuntimeException error){
            shader=null;LogUtils.getLogger().warn("Ryujin skull material unavailable; using static v19 material",error);
        }
    }
}
