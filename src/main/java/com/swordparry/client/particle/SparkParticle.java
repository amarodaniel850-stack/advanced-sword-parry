package com.swordparry.client.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.swordparry.config.ParryConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Chispa alargada: el quad se estira y se orienta segun su velocidad en pantalla,
 * tiene gravedad propia, se encoge y se desvanece progresivamente.
 */
public class SparkParticle extends TextureSheetParticle {
    // buffers reutilizados: el render ocurre siempre en el hilo de render, sin asignaciones por frame
    private static final float[] SX = {-1.0F, -1.0F, 1.0F, 1.0F};
    private static final float[] SY = {-1.0F, 1.0F, 1.0F, -1.0F};
    private static final Vector3f[] QUAD = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
    private static final Quaternionf ROT = new Quaternionf();

    private final float baseSize;
    private final float drag;
    private final float stretch;

    protected SparkParticle(ClientLevel level, double x, double y, double z, double xs, double ys, double zs,
                            SpriteSet sprites, float size, int life, float gravity, float speed,
                            float drag, float stretch) {
        super(level, x, y, z);
        this.pickSprite(sprites);

        Vec3 dir = new Vec3(xs, ys, zs);
        if (dir.lengthSqr() < 1.0E-6D) {
            dir = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian());
        }
        dir = dir.normalize();
        double s = speed * (0.55D + random.nextDouble() * 0.9D);
        this.xd = dir.x * s;
        this.yd = dir.y * s + 0.04D;
        this.zd = dir.z * s;

        this.baseSize = size * (0.8F + random.nextFloat() * 0.4F);
        this.quadSize = this.baseSize;
        this.lifetime = life + random.nextInt(3);
        this.gravity = gravity;
        this.drag = drag;
        this.stretch = stretch;
        this.hasPhysics = false;
        this.setColor(1.0F, 1.0F, 1.0F);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 0xF000F0; // brillo maximo, son chispas
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }
        this.yd -= 0.04D * this.gravity;
        this.move(this.xd, this.yd, this.zd);
        this.xd *= this.drag;
        this.yd *= this.drag;
        this.zd *= this.drag;
        float t = (float) this.age / (float) this.lifetime;
        this.alpha = 1.0F - t * t;
        this.quadSize = this.baseSize * (1.0F - 0.55F * t);
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        Vec3 cam = camera.getPosition();
        float px = (float) (Mth.lerp(partialTick, this.xo, this.x) - cam.x());
        float py = (float) (Mth.lerp(partialTick, this.yo, this.y) - cam.y());
        float pz = (float) (Mth.lerp(partialTick, this.zo, this.z) - cam.z());

        // velocidad proyectada en pantalla -> angulo del trazo
        Vector3f left = camera.getLeftVector();
        Vector3f up = camera.getUpVector();
        float vx = (float) this.xd;
        float vy = (float) this.yd;
        float vz = (float) this.zd;
        float sx = -(vx * left.x() + vy * left.y() + vz * left.z());
        float sy = vx * up.x() + vy * up.y() + vz * up.z();
        float speed = Mth.sqrt(vx * vx + vy * vy + vz * vz);
        float angle = (sx * sx + sy * sy > 1.0E-10F) ? (float) Mth.atan2(sy, sx) : 0.0F;

        ROT.set(camera.rotation());
        ROT.rotateZ(angle);

        float halfLen = this.quadSize * this.stretch * (1.0F + Math.min(1.2F, speed * 4.0F));
        float halfThick = this.quadSize * 0.45F;

        Vector3f[] v = QUAD;
        for (int i = 0; i < 4; i++) {
            v[i].set(SX[i] * halfLen, SY[i] * halfThick, 0.0F);
            v[i].rotate(ROT);
            v[i].add(px, py, pz);
        }

        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();
        int light = this.getLightColor(partialTick);

        buffer.vertex(v[0].x(), v[0].y(), v[0].z()).uv(u1, v1).color(this.rCol, this.gCol, this.bCol, this.alpha).uv2(light).endVertex();
        buffer.vertex(v[1].x(), v[1].y(), v[1].z()).uv(u1, v0).color(this.rCol, this.gCol, this.bCol, this.alpha).uv2(light).endVertex();
        buffer.vertex(v[2].x(), v[2].y(), v[2].z()).uv(u0, v0).color(this.rCol, this.gCol, this.bCol, this.alpha).uv2(light).endVertex();
        buffer.vertex(v[3].x(), v[3].y(), v[3].z()).uv(u0, v1).color(this.rCol, this.gCol, this.bCol, this.alpha).uv2(light).endVertex();
    }

    /** Chispas doradas: pequenas, rapidas y de vida corta. */
    public static class GoldProvider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public GoldProvider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xs, double ys, double zs) {
            float gravity = ParryConfig.CLIENT.goldSparkGravity.get().floatValue();
            return new SparkParticle(level, x, y, z, xs, ys, zs, sprites, 0.10F, 8, gravity, 0.30F, 0.80F, 1.0F);
        }
    }

    /** Chispas anaranjadas: algo mas grandes, movimiento radial y desvanecimiento mas largo. */
    public static class OrangeProvider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public OrangeProvider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xs, double ys, double zs) {
            float gravity = ParryConfig.CLIENT.orangeSparkGravity.get().floatValue();
            return new SparkParticle(level, x, y, z, xs, ys, zs, sprites, 0.14F, 12, gravity, 0.17F, 0.84F, 0.9F);
        }
    }
}
