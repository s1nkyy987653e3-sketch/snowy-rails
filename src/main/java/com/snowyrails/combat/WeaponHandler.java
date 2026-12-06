package com.snowyrails.combat;

import com.snowyrails.item.GunItem;
import com.snowyrails.registry.SRItems;
import com.snowyrails.registry.SRSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Server authoritative hit scan. The client never computes a hit: it only reports the
 * look direction it had when the trigger was pulled.
 */
public final class WeaponHandler {
    private static final double MAX_RANGE = 48.0D;

    private WeaponHandler() {}

    public static void serverShoot(ServerPlayer player, float clientPitch, float clientYaw, boolean aiming) {
        GunItem gun = null;
        if (player.getMainHandItem().getItem() instanceof GunItem main) {
            gun = main;
        } else if (player.getOffhandItem().getItem() instanceof GunItem off) {
            gun = off;
        }
        if (gun == null) return;
        // anti-spam: the cooldown is the server side fire rate
        if (player.getCooldowns().isOnCooldown(gun)) return;
        player.getCooldowns().addCooldown(gun, gun.cooldownTicks());
        if (!gun.hasAmmo(player)) {
            player.playNotifySound(SRSounds.PISTOL_SHOT.get(), SoundSource.PLAYERS, 0.2F, 1.6F);
            return;
        }
        gun.consumeAmmo(player);

        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), gun.shotSound(), SoundSource.PLAYERS, 1.2F,
                gun.isRifle() ? 0.8F : 1.2F);

        Vec3 eye = player.getEyePosition();
        Vec3 dir = direction(clientPitch, clientYaw);
        Vec3 end = eye.add(dir.scale(MAX_RANGE));

        // 1) blocks first
        HitResult blockHit = level.clip(new net.minecraft.world.level.ClipContext(eye, end,
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, player));
        Vec3 stop = blockHit.getType() == HitResult.Type.MISS ? end : blockHit.getLocation();

        // 2) entities along the segment
        AABB area = new AABB(eye, stop).inflate(1.0D);
        EntityHitResult best = null;
        double bestDist = Double.MAX_VALUE;
        List<Entity> candidates = level.getEntities(player, area, e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator());
        for (Entity e : candidates) {
            AABB box = e.getBoundingBox().inflate(e instanceof com.snowyrails.entity.YetiEntity ? 0.4D : 0.15D);
            Optional<Vec3> hit = box.clip(eye, stop);
            if (hit.isEmpty()) continue;
            double d = hit.get().distanceToSqr(eye);
            if (d < bestDist) {
                bestDist = d;
                best = new EntityHitResult(e, hit.get());
            }
        }

        if (best != null && best.getEntity() instanceof LivingEntity target) {
            float dmg = (float) (gun.damage() * (aiming ? 1.0F : 0.85F));
            if (target instanceof com.snowyrails.entity.YetiEntity yeti && gun.isRifle()) dmg *= 1.5F;
            target.hurt(level.damageSources().playerAttack(player), dmg);
            target.invulnerableTime = 0;
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, best.getLocation().x, best.getLocation().y,
                    best.getLocation().z, 6, 0.15, 0.15, 0.15, 0.05);
            player.setLastHurtMob(target);
            if (target instanceof com.snowyrails.entity.RaiderEntity raider) {
                raider.onShotBy(player);
            }
        } else if (blockHit.getType() != HitResult.Type.MISS) {
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, stop.x, stop.y, stop.z,
                    4, 0.1, 0.1, 0.1, 0.02);
        }
    }

    /** Server side raider shot (no packet, straight hit scan). */
    public static void npcShoot(ServerLevel level, LivingEntity shooter, LivingEntity target, double damage) {
        if (target == null || !target.isAlive()) return;
        level.playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(), SRSounds.PISTOL_SHOT.get(),
                SoundSource.HOSTILE, 1.0F, 0.9F);
        target.hurt(level.damageSources().mobProjectile(null, shooter), (float) damage);
    }

    public static Vec3 direction(float pitchDeg, float yawDeg) {
        float xRot = (float) Math.toRadians(pitchDeg);
        float yRot = (float) Math.toRadians(-yawDeg);
        float cosX = net.minecraft.util.Mth.cos(xRot);
        float sinX = net.minecraft.util.Mth.sin(xRot);
        float cosY = net.minecraft.util.Mth.cos(yRot);
        float sinY = net.minecraft.util.Mth.sin(yRot);
        return new Vec3(sinY * cosX, -sinX, cosY * cosX);
    }

    public static boolean isGun(ItemStack s) {
        return s.is(SRItems.PISTOL.get()) || s.is(SRItems.RIFLE.get());
    }
}
