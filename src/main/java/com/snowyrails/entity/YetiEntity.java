package com.snowyrails.entity;

import com.snowyrails.combat.DamageSources;
import com.snowyrails.config.SRConfig;
import com.snowyrails.data.RunData;
import com.snowyrails.registry.SREntities;
import com.snowyrails.registry.SRSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/**
 * YETI - 300 HP boss. Immune to knockback, its stop field kills the train speed inside
 * {@code yetiStopFieldRadius}, its attacks are a 3 block paw AoE (10) and a thrown boulder (8).
 */
public class YetiEntity extends Monster {
    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.snowyrails.yeti"), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);

    private int slamCooldown = 0;
    private int boulderCooldown = 80;
    private int groundShake = 0;

    public YetiEntity(EntityType<? extends YetiEntity> type, Level level) {
        super(type, level);
        this.bossEvent.setDarkenScreen(true);
        this.bossEvent.setCreateWorldFog(true);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, SRConfig.yetiHealth())
                .add(Attributes.MOVEMENT_SPEED, 0.24D)
                .add(Attributes.ATTACK_DAMAGE, SRConfig.yetiSlamDamage())
                .add(Attributes.ARMOR, 8.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 64.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0D, true));
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 32.0F));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(0, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (slamCooldown > 0) slamCooldown--;
        if (boulderCooldown > 0) boulderCooldown--;
        if (groundShake > 0) groundShake--;
        bossEvent.setProgress(getHealth() / getMaxHealth());

        if (level().isClientSide()) return;
        LivingEntity target = getTarget();
        if (target == null) return;
        double dist = distanceTo(target);

        // paw slam: 3 blocks, 10 damage, huge knockback
        if (dist < SRConfig.yetiSlamRadius() + 1.2D && slamCooldown <= 0) {
            slamCooldown = 60;
            groundShake = 12;
            slam((ServerLevel) level());
        } else if (dist > 6.0D && boulderCooldown <= 0) {
            boulderCooldown = 100;
            throwBoulder(target);
        }
    }

    private void slam(ServerLevel level) {
        level.playSound(null, blockPosition(), SRSounds.YETI_SLAM.get(), SoundSource.HOSTILE, 1.6F, 0.6F);
        AABB area = this.getBoundingBox().inflate(SRConfig.yetiSlamRadius());
        List<Player> players = level.getEntitiesOfClass(Player.class, area);
        for (Player p : players) {
            p.hurt(DamageSources.yeti(level, this), (float) SRConfig.yetiSlamDamage());
            Vec3 push = p.position().subtract(position()).normalize().scale(1.4D);
            p.push(push.x, 0.6D, push.z);
        }
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION, getX(), getY(), getZ(), 6, 1.5, 0.2, 1.5, 0.0);
    }

    private void throwBoulder(LivingEntity target) {
        if (!(level() instanceof ServerLevel sl)) return;
        BoulderEntity boulder = new BoulderEntity(SREntities.BOULDER.get(), sl);
        boulder.setOwner(this);
        boulder.setPos(getX(), getY() + 2.5D, getZ());
        Vec3 dir = target.getEyePosition().subtract(boulder.position()).normalize().scale(1.1D);
        boulder.setDeltaMovement(dir.x, dir.y + 0.25D, dir.z);
        sl.addFreshEntity(boulder);
        level().playSound(null, blockPosition(), SRSounds.YETI_ROAR.get(), SoundSource.HOSTILE, 1.2F, 0.8F);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && source.getEntity() instanceof Player p) {
            if (getTarget() == null) setTarget(p);
        }
        return hurt;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossEvent.removePlayer(player);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel sl) {
            RunData d = RunData.get(sl);
            if (!d.yetiDead) {
                d.yetiDead = true;
                d.setDirty();
                sl.getServer().getPlayerList().broadcastSystemMessage(
                        Component.translatable("snowyrails.msg.yeti_dead"), false);
                // the depot gate opens
                com.snowyrails.worldgen.DepotBuilder.openDepot(sl, d);
            }
        }
        bossEvent.setProgress(0.0F);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
        // the yeti never gets pushed around
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public int getMaxFallDistance() {
        return 100;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
    }

    /** removes the boss bar on every client (called when the arena resets) */
    public void hideBar() {
        this.bossEvent.removeAllPlayers();
        for (ServerPlayer sp : level().getServer().getPlayerList().getPlayers()) {
            if (sp.distanceToSqr(this) < 300.0D * 300.0D) {
                sp.connection.send(net.minecraft.network.protocol.game.ClientboundBossEventPacket.createRemovePacket(getId()));
            }
        }
    }

    @Nullable
    public static YetiEntity nearest(ServerLevel level, double x, double y, double z, double radius) {
        AABB area = new AABB(x - radius, y - 16, z - radius, x + radius, y + 16, z + radius);
        List<YetiEntity> list = level.getEntitiesOfClass(YetiEntity.class, area, LivingEntity::isAlive);
        return list.isEmpty() ? null : list.get(0);
    }

    public static YetiEntity spawnAt(ServerLevel level, BlockPos pos) {
        YetiEntity yeti = new YetiEntity(SREntities.YETI.get(), level);
        yeti.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180.0F, 0.0F);
        level.addFreshEntity(yeti);
        return yeti;
    }

    @Override
    public boolean isSensitiveToWater() {
        return false;
    }


}
