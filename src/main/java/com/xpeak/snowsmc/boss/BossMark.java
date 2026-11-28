package com.xpeak.snowsmc.boss;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.Iterator;

/** Golpe retardado: se marca el suelo (aviso) y al cabo de unos ticks explota ahi. Asi los ataques grandes se pueden esquivar. */
public class BossMark {
    public final Vec3 pos;
    public int delay;
    public final String type;
    public final float damage;
    public final double radius;

    public BossMark(Vec3 pos, int delay, String type, float damage, double radius) {
        this.pos = pos;
        this.delay = delay;
        this.type = type;
        this.damage = damage;
        this.radius = radius;
    }

    static final DustParticleOptions VOID = new DustParticleOptions(new Vector3f(0.6F, 0.2F, 1.0F), 1.6F);
    static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1.0F, 0.15F, 0.1F), 1.4F);

    static void tick(SnowBoss b) {
        if (!(b.level() instanceof ServerLevel l) || b.marks.isEmpty()) return;
        Iterator<BossMark> it = b.marks.iterator();
        while (it.hasNext()) {
            BossMark m = it.next();
            ParticleOptions warn = m.type.equals("void") || m.type.equals("star") ? VOID : RED;
            if (m.delay % 3 == 0) BossAttacks.ring(l, warn, m.pos.add(0, 0.15D, 0), m.radius, 14);
            if (--m.delay > 0) continue;
            it.remove();
            switch (m.type) {
                case "meteor" -> {
                    for (int i = 0; i < 2; i++) {
                        SmallFireball f = new SmallFireball(l, b, 0, -1, 0);
                        f.setPos(m.pos.x + (b.getRandom().nextDouble() - 0.5D), m.pos.y + 14 + i * 3, m.pos.z + (b.getRandom().nextDouble() - 0.5D));
                        f.setDeltaMovement(0, -1.2D, 0);
                        l.addFreshEntity(f);
                    }
                    l.sendParticles(ParticleTypes.FLAME, m.pos.x, m.pos.y + 1, m.pos.z, 30, 0.8D, 0.6D, 0.8D, 0.05D);
                    strike(b, m, true);
                }
                case "star" -> {
                    l.sendParticles(ParticleTypes.END_ROD, m.pos.x, m.pos.y + 2, m.pos.z, 40, 0.4D, 3.0D, 0.4D, 0.05D);
                    strike(b, m, false);
                }
                default -> {
                    l.sendParticles(m.type.equals("void") ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.LAVA, m.pos.x, m.pos.y + 0.5D, m.pos.z, 30,
                            m.radius * 0.5D, 0.6D, m.radius * 0.5D, 0.1D);
                    l.sendParticles(ParticleTypes.EXPLOSION, m.pos.x, m.pos.y + 0.5D, m.pos.z, 2, 0.3D, 0.2D, 0.3D, 0.0D);
                    strike(b, m, m.type.equals("fire"));
                }
            }
            l.playSound(null, m.pos.x, m.pos.y, m.pos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.8F, 1.3F);
        }
    }

    private static void strike(SnowBoss b, BossMark m, boolean fire) {
        for (LivingEntity e : BossAttacks.foes(b, m.pos, m.radius)) {
            BossAttacks.hit(b, e, m.damage, true);
            if (fire) e.setSecondsOnFire(4);
            e.setDeltaMovement(e.getDeltaMovement().add(0, 0.5D, 0));
            e.hurtMarked = true;
        }
    }
}
