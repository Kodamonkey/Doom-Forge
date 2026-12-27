package dev.doomforge.playtest;

import net.minecraft.client.particle.DustParticle;
import net.minecraft.client.particle.FlyTowardsPositionParticle;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.world.phys.Vec3;

/** How wide the glyphs and the sparks of an aegis look from the camera: half their size over how far they are. */
final class AegisSpecks {
    private final Playtest t;
    double widestGlyph;
    double widestSpark;
    /** Half the size of the largest spark, in blocks, whatever it looks like from here. */
    double largestSpark;
    /** How many there were the last time. */
    int sparks;

    AegisSpecks(Playtest t) {
        this.t = t;
    }

    void forget() {
        widestGlyph = widestSpark = largestSpark = sparks = 0;
    }

    void measure() {
        Vec3 eyes = t.mc.gameRenderer.getMainCamera().getPosition();
        sparks = 0;
        t.mc.particleEngine.iterateParticles(particle -> {
            if (!(particle instanceof SingleQuadParticle quad)) {
                return;
            }
            double size = quad.getQuadSize(1);
            double wide = size / particle.getPos().distanceTo(eyes);
            if (particle instanceof FlyTowardsPositionParticle) {
                widestGlyph = Math.max(widestGlyph, wide);
            } else if (particle instanceof DustParticle && !particle.getClass().getSimpleName().equals("AegisMote")) {
                widestSpark = Math.max(widestSpark, wide);
                largestSpark = Math.max(largestSpark, size);
                sparks++;
            }
        });
    }

    void checkClear() {
        t.check("no glyph covers the view", widestGlyph > 0 && widestGlyph < 0.06, widestGlyph);
        t.check("nor does a spark of what it stops", widestSpark > 0 && widestSpark < 0.05, widestSpark);
    }
}
