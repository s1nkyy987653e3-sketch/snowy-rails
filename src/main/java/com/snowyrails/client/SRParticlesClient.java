package com.snowyrails.client;

import com.snowyrails.registry.SRParticles;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Steam (grey plume), AURORA glow (blue pulse) and frost motes (snow dust). */
@Mod.EventBusSubscriber(modid = "snowyrails", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SRParticlesClient {
    private SRParticlesClient() {}

    @SubscribeEvent
    public static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(SRParticles.STEAM.get(), set -> new SteamParticle.Provider());
        event.registerSpriteSet(SRParticles.AURORA_GLOW.get(), set -> new AuroraParticle.Provider());
        event.registerSpriteSet(SRParticles.FROST_MOTE.get(), set -> new FrostParticle.Provider());
    }

    static final class SteamParticle extends net.minecraft.client.particle.TextureSheetParticle {
        SteamParticle(net.minecraft.client.multiplayer.ClientLevel level, double x, double y, double z,
                      double dx, double dy, double dz, net.minecraft.client.multiplayer.ClientLevel ignored) {
            super(level, x, y, z, dx, dy, dz);
            this.setSize(0.22F, 0.22F);
            this.lifetime = 22 + level.random.nextInt(14);
            this.quadSize = 0.16F + level.random.nextFloat() * 0.12F;
            this.gravity = -0.01F;
            this.friction = 0.99F;
            this.setColor(0.86F, 0.90F, 0.93F);
            this.setSprite(com.snowyrails.client.render.ModelParts.sprite("snowyrails:particle/steam"));
        }

        @Override
        public void tick() {
            super.tick();
            this.quadSize *= 1.012F;
            this.alpha = 1.0F - (float) this.age / (float) this.lifetime;
        }

        static final class Provider implements net.minecraft.client.particle.ParticleProvider<net.minecraft.core.particles.SimpleParticleType> {
            @Override
            public net.minecraft.client.particle.Particle createParticle(net.minecraft.core.particles.SimpleParticleType type,
                    net.minecraft.client.multiplayer.ClientLevel level, double x, double y, double z,
                    double dx, double dy, double dz) {
                return new SteamParticle(level, x, y, z, dx, dy, dz, null);
            }
        }

        @Override
        public net.minecraft.client.particle.ParticleRenderType getRenderType() {
            return RENDER_TYPE;
        }
    }

    static final class AuroraParticle extends net.minecraft.client.particle.TextureSheetParticle {
        AuroraParticle(net.minecraft.client.multiplayer.ClientLevel level, double x, double y, double z,
                       double dx, double dy, double dz) {
            super(level, x, y, z, dx, dy, dz);
            this.setSize(0.2F, 0.2F);
            this.lifetime = 26 + level.random.nextInt(16);
            this.quadSize = 0.14F;
            this.gravity = -0.004F;
            this.friction = 0.97F;
            this.setColor(0.38F, 0.68F, 0.95F);
            this.setSprite(com.snowyrails.client.render.ModelParts.sprite("snowyrails:particle/aurora_glow"));
        }

        @Override
        public void tick() {
            super.tick();
            this.alpha = 1.0F - (float) this.age / (float) this.lifetime;
            this.setColor(0.35F + 0.2F * (float) Math.sin(this.age * 0.4F), 0.62F, 0.95F);
        }

        static final class Provider implements net.minecraft.client.particle.ParticleProvider<net.minecraft.core.particles.SimpleParticleType> {
            @Override
            public net.minecraft.client.particle.Particle createParticle(net.minecraft.core.particles.SimpleParticleType type,
                    net.minecraft.client.multiplayer.ClientLevel level, double x, double y, double z,
                    double dx, double dy, double dz) {
                return new AuroraParticle(level, x, y, z, dx, dy, dz);
            }
        }

        @Override
        public net.minecraft.client.particle.ParticleRenderType getRenderType() {
            return RENDER_TYPE;
        }
    }

    static final class FrostParticle extends net.minecraft.client.particle.TextureSheetParticle {
        FrostParticle(net.minecraft.client.multiplayer.ClientLevel level, double x, double y, double z) {
            super(level, x, y, z, 0, -0.02D, 0);
            this.setSize(0.06F, 0.06F);
            this.lifetime = 60;
            this.quadSize = 0.05F;
            this.setColor(0.86F, 0.94F, 1.0F);
            this.setSprite(com.snowyrails.client.render.ModelParts.sprite("snowyrails:particle/frost_mote"));
        }

        static final class Provider implements net.minecraft.client.particle.ParticleProvider<net.minecraft.core.particles.SimpleParticleType> {
            @Override
            public net.minecraft.client.particle.Particle createParticle(net.minecraft.core.particles.SimpleParticleType type,
                    net.minecraft.client.multiplayer.ClientLevel level, double x, double y, double z,
                    double dx, double dy, double dz) {
                return new FrostParticle(level, x, y, z);
            }
        }

        @Override
        public net.minecraft.client.particle.ParticleRenderType getRenderType() {
            return RENDER_TYPE;
        }
    }

    /** Shared render type for the three ad-hoc particle classes above. */
    static net.minecraft.client.particle.ParticleRenderType RENDER_TYPE =
            net.minecraft.client.particle.ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
}
