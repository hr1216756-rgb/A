package com.exterleo.breathe;

import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/**
 * Particle generik Breathe. Ukuran, umur, warna, gravitasi, mode orientasi, dan perilaku
 * diambil dari ParticleDefs (dibuat otomatis dari addon Bedrock).
 *
 * mode 0 = menghadap kamera, 1 = datar di tanah (xd = arah/yaw), 2 = bidang tegak (xd = yaw, yd = skala).
 * behavior 1 = terbang meliuk, 2 = terbang lurus, 3 = berkedip (kunang-kunang), 4 = berputar.
 */
public class BreatheParticle extends SingleQuadParticle {
    private final SpriteSet sprites;
    private final float baseAlpha;
    private final int mode;
    private final int behavior;
    private final int cycle;
    private float yaw;
    private float spin;

    protected BreatheParticle(ClientLevel level, double x, double y, double z,
                              double vx, double vy, double vz, SpriteSet sprites, int idx) {
        super(level, x, y, z, sprites.first());
        this.sprites = sprites;
        this.mode = ParticleDefs.MODE[idx];
        this.behavior = ParticleDefs.BEHAVIOR[idx];
        this.cycle = ParticleDefs.CYCLE[idx];
        this.lifetime = ParticleDefs.LIFE[idx];
        this.quadSize = ParticleDefs.SIZE[idx];
        this.gravity = ParticleDefs.GRAVITY[idx];
        this.hasPhysics = false;
        if (this.mode == 0) {
            this.xd = vx;
            this.yd = vy;
            this.zd = vz;
        } else {
            this.yaw = (float) vx;
            this.xd = 0;
            this.zd = 0;
            this.yd = 0;
            this.gravity = 0;
            if (this.mode == 2 && vy > 0) this.quadSize = (float) vy;
        }
        if (this.behavior == 4) this.spin = 0.06f;
        if (this.behavior == 3) this.friction = 0.9f;
        int c = ParticleDefs.COLOR[idx];
        this.setColor(((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f);
        this.baseAlpha = ParticleDefs.ALPHA[idx];
        this.setAlpha(this.baseAlpha);
        this.setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.isAlive()) return;
        if (this.cycle > 0) {
            this.setSprite(this.sprites.get(this.age % this.cycle, this.cycle - 1));
        } else {
            this.setSpriteFromAge(this.sprites);
        }
        ThreadLocalRandom r = ThreadLocalRandom.current();
        if (this.behavior == 1 || this.behavior == 3) {
            this.xd += r.nextDouble(-0.012, 0.012);
            this.yd += r.nextDouble(-0.008, 0.008);
            this.zd += r.nextDouble(-0.012, 0.012);
        }
        float t = (float) this.age / (float) this.lifetime;
        float fade = t < 0.15f ? t / 0.15f : (t > 0.7f ? (1f - t) / 0.3f : 1f);
        float a = this.baseAlpha * Math.max(0f, fade);
        if (this.behavior == 3) a *= 0.45f + 0.55f * (float) Math.sin(this.age * 0.25);
        this.setAlpha(a);
    }

    @Override
    public SingleQuadParticle.FacingCameraMode getFacingCameraMode() {
        if (this.mode == 0) return SingleQuadParticle.FacingCameraMode.LOOKAT_XYZ;
        return (q, camera, partial) -> {
            q.rotationY(this.yaw);
            if (this.mode == 1) q.rotateX(-1.5707964f);
            if (this.spin != 0f) q.rotateZ(this.spin * (this.age + partial));
        };
    }

    @Override
    protected SingleQuadParticle.Layer getLayer() {
        return SingleQuadParticle.Layer.TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        private final int idx;

        public Provider(SpriteSet sprites, int idx) {
            this.sprites = sprites;
            this.idx = idx;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xd, double yd, double zd, RandomSource random) {
            return new BreatheParticle(level, x, y, z, xd, yd, zd, this.sprites, this.idx);
        }
    }
}
