package com.snowyrails.entity;

import com.snowyrails.combat.DamageSources;
import com.snowyrails.config.SRConfig;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.network.NetworkHooks;

/** The yeti's thrown block of ice: 8 damage, no gravity cheat, shatters on contact. */
public class BoulderEntity extends ThrowableProjectile {
    public BoulderEntity(EntityType<? extends BoulderEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(false);
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected float getGravity() {
        return 0.03F;
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        Entity target = hit.getEntity();
        if (target instanceof Player p) {
            p.hurt(DamageSources.yeti(level(), this.getOwner() == null ? this : this.getOwner()), (float) SRConfig.yetiBoulderDamage());
        } else if (target instanceof LivingEntity le && getOwner() != null) {
            le.hurt(damageSources().thrown(this, getOwner()), (float) SRConfig.yetiBoulderDamage());
        }
        shatter();
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (hit.getType() == HitResult.Type.BLOCK) shatter();
    }

    private void shatter() {
        if (!level().isClientSide()) {
            level().playSound(null, getX(), getY(), getZ(), net.minecraft.sounds.SoundEvents.GLASS_BREAK,
                    net.minecraft.sounds.SoundSource.HOSTILE, 1.2F, 0.7F);
            discard();
        }
        for (int i = 0; i < 14; i++) {
            level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()),
                    getX(), getY(), getZ(), random.nextGaussian() * 0.2, random.nextDouble() * 0.2, random.nextGaussian() * 0.2);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (tickCount > 200) discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
