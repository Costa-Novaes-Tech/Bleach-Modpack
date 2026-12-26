package com.bleachmod.server.events;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

/**
 * Ensures one stationary Shunpo mentor (Yoruichi) is stationed at a delimited Overworld post
 * for Shinigami players who have not yet mastered Shunpo.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class ShunpoMentorEvents {
    private ShunpoMentorEvents() {}

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END
                || !(event.player instanceof ServerPlayer player)
                || player instanceof net.minecraftforge.common.util.FakePlayer
                || player.tickCount % 40 != 0
                || player.level().dimension() != Level.OVERWORLD) {
            return;
        }
        var data = PlayerCapability.get(player).orElse(null);
        if (data == null
                || !data.getStatus().hasCreatedCharacter()
                || !"shinigami".equals(data.getCharacter().getRace())
                || data.getSkills().getLevel("shunpo") >= 1) {
            return;
        }
        placeMentor(player);
    }

    /** Places Yoruichi in the 12..24 block ring around the player unless one is near (public for the GameTests). */
    public static void placeMentor(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        boolean mentorNearby = !level.getEntitiesOfClass(
                QuestNpcEntity.class,
                player.getBoundingBox().inflate(96.0D),
                npc -> "yoruichi".equals(npc.getNpcId())
        ).isEmpty();
        if (mentorNearby) {
            return;
        }

        RegistryObject<EntityType<QuestNpcEntity>> mentorType = ModEntities.questNpcs().get("yoruichi");
        if (mentorType == null || !mentorType.isPresent()) {
            return;
        }

        for (int radius = 12; radius <= 24; radius += 4) {
            for (int angle = 0; angle < 360; angle += 45) {
                BlockPos horizontal = player.blockPosition().offset(
                        (int) Math.round(Math.cos(Math.toRadians(angle)) * radius),
                        0,
                        (int) Math.round(Math.sin(Math.toRadians(angle)) * radius)
                );
                if (!level.hasChunkAt(horizontal)) {
                    continue;
                }
                BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, horizontal);
                if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                        || Math.abs(pos.getY() - player.getY()) > 12
                        || QuestNpcEntity.crowded(level, pos)) {
                    continue;
                }
                QuestNpcEntity mentor = mentorType.get().create(level);
                if (mentor == null) {
                    return;
                }
                mentor.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
                if (!level.getWorldBorder().isWithinBounds(mentor.getBoundingBox())
                        || !level.noCollision(mentor)
                        || level.containsAnyLiquid(mentor.getBoundingBox())) {
                    mentor.discard();
                    continue;
                }
                mentor.setPersistenceRequired();
                if (level.addFreshEntity(mentor)) {
                    return;
                }
            }
        }
    }
}
