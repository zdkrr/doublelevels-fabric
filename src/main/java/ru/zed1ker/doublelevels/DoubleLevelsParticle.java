package ru.zed1ker.doublelevels;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/** A small emerald-gold mote used by Double Levels progression events. */
public final class DoubleLevelsParticle extends SingleQuadParticle {
    private final SpriteSet sprites;
    private final float startSize;

    private DoubleLevelsParticle(ClientLevel level, double x, double y, double z,
                                 double xd, double yd, double zd, SpriteSet sprites) {
        super(level, x, y, z, xd, yd, zd, sprites.first());
        this.sprites = sprites;
        this.startSize = 0.18f + this.random.nextFloat() * 0.14f;
        this.quadSize = startSize;
        this.lifetime = 22 + this.random.nextInt(16);
        this.gravity = -0.015f;
        this.friction = 0.94f;
        this.hasPhysics = false;
        this.setSpriteFromAge(sprites);
        this.setColor(0.55f, 1.0f, 0.28f);
        this.setAlpha(0.9f);
    }

    @Override
    public void tick() {
        super.tick();
        this.setSpriteFromAge(sprites);
        float life = (this.age + 1.0f) / this.lifetime;
        this.quadSize = startSize * (life < 0.25f ? life / 0.25f : 1.0f - Math.max(0.0f, life - 0.72f) / 0.28f);
        this.yd += 0.0025;
    }

    @Override
    public Layer getLayer() {
        return Layer.TRANSLUCENT;
    }

    public static final class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xd, double yd, double zd, RandomSource random) {
            return new DoubleLevelsParticle(level, x, y, z, xd, yd, zd, sprites);
        }
    }
}
