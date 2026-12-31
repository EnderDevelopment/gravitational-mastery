package com.example.gravitypower;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The gravity control superpower item.
 * Right click: gravity launch. The player is flung upwards and nearby enemies
 * are pulled into the sky. Grants a slow fall for 15 seconds so the power is safe.
 * Sneak + right click: gravity slam. All entities within 8 blocks are crushed
 * towards the player and take damage scaled by their height above the ground.
 */
public class GravitonCoreItem extends Item {
    private static final double LAUNCH_STRENGTH = 2.5;
    private static final double LAUNCH_RADIUS = 6.0;
    private static final double SLAM_RADIUS = 8.0;
    private static final float SLAM_DAMAGE = 10.0F;
    private static final int SLOW_FALL_DURATION = 300;

    public GravitonCoreItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        ServerLevel serverLevel = (ServerLevel) level;
        if (player.isShiftKeyDown()) {
            gravitySlam(serverLevel, player);
        } else {
            gravityLaunch(serverLevel, player);
        }
        player.swing(hand, SwingAnimation.DEFAULT, true);
        player.getCooldowns().addCooldown(stack, 100);
        return InteractionResult.SUCCESS_SERVER;
    }

    private void gravityLaunch(ServerLevel level, Player player) {
        level.playSound(null, player.blockPosition(),
                SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 1.0F, 0.6F);

        // Fling the player skywards and keep them safe on the way down.
        player.setDeltaMovement(0.0D, LAUNCH_STRENGTH, 0.0D);
        player.fallDistance = 0.0D;
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                net.minecraft.world.effect.MobEffects.SLOW_FALLING, SLOW_FALL_DURATION, 0));
        player.sendSystemMessage(Component.literal("Gravity launch! You float gently back down."));

        // Nearby living entities are pulled up with the player.
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(LAUNCH_RADIUS),
                entity -> entity != player && entity.isAlive());
        for (LivingEntity target : targets) {
            Vec3 away = target.position().subtract(player.position());
            if (away.lengthSqr() < 1.0E-4D) {
                away = new Vec3(0.0D, 1.0D, 0.0D);
            }
            target.setDeltaMovement(away.normalize().scale(0.8D).add(0.0D, LAUNCH_STRENGTH, 0.0D));
            target.fallDistance = 0.0D;
            target.syncVelocity = true;
        }
    }

    private void gravitySlam(ServerLevel level, Player player) {
        level.playSound(null, player.blockPosition(),
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0F, 1.4F);

        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(SLAM_RADIUS),
                entity -> entity != player && entity.isAlive());
        for (LivingEntity target : targets) {
            // Pull the target towards the player, then crush them with extra damage.
            Vec3 pull = player.position().subtract(target.position());
            if (pull.lengthSqr() > 1.0E-4D) {
                target.setDeltaMovement(pull.normalize().scale(1.5D).add(0.0D, 0.4D, 0.0D));
                net.minecraft.world.entity.Entity targetEntity = target;
                targetEntity.syncVelocity = true;
            }
            double distance = Math.sqrt(target.distanceToSqr(player));
            float damage = Math.max(2.0F, SLAM_DAMAGE - (float) distance);
            target.hurt(level.damageSources().indirectMagic(player, player), damage);
        }
        player.sendSystemMessage(Component.literal("Gravity slam! " + targets.size() + " entity(s) crushed."));
    }
}
