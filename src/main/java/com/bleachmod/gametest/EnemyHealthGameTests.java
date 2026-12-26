package com.bleachmod.gametest;

import com.bleachmod.registry.ModEntities;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class EnemyHealthGameTests {
    @GameTest(template = "empty")
    public static void trackingStoryEnemiesDoesNotCreateVanillaBossBars(GameTestHelper h) {
        var player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "EnemyHudQA"));
        player.setPos(h.absolutePos(new BlockPos(2, 2, 2)).getCenter());
        checkTracking(h, player, h.spawn(ModEntities.STORY_SHRIEKER.get(), new BlockPos(1, 2, 3)));
        checkTracking(h, player, h.spawn(ModEntities.ACIDWIRE.get(), new BlockPos(3, 2, 3)));
        h.succeed();
    }

    private static void checkTracking(GameTestHelper h, FakePlayer player, Mob boss) {
        boss.startSeenByPlayer(player);
        for (Class<?> type = boss.getClass(); type != Mob.class; type = type.getSuperclass())
            for (var field : type.getDeclaredFields())
                h.assertTrue(!ServerBossEvent.class.isAssignableFrom(field.getType()), "Unexpected vanilla boss bar on " + type.getSimpleName());
        boss.stopSeenByPlayer(player);
        boss.discard();
    }
}
