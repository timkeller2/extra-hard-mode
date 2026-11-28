package dev.extrahardmode.feature;

import dev.extrahardmode.world.WorldGate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;

/** Engaged biome bosses spend less time waiting between attacks. */
public final class BossAttackTempo {
    private BossAttackTempo() {}

    public static boolean applies(Mob mob) {
        if (mob == null || !(mob.level() instanceof ServerLevel level)) {
            return false;
        }
        if (!WorldGate.isModuleActive(level, BiomeBosses.ID)) {
            return false;
        }
        return BiomeBosses.isBoss(mob) && BiomeBosses.fighting(mob);
    }

    /** Halve a wait that was just assigned. A countdown is left alone. */
    public static int afterTick(Mob mob, int previous, int current) {
        if (!applies(mob)) {
            return current;
        }
        return BiomeBossesRules.shortenFreshWait(previous, current);
    }

    /**
     * One extra guardian charge tick. Sitting on -1 lets the next tick land on 0,
     * which is when the beam starts.
     */
    public static int guardianCharge(int attackTime) {
        if (attackTime == -1) {
            return attackTime;
        }
        return attackTime + 1;
    }
}
