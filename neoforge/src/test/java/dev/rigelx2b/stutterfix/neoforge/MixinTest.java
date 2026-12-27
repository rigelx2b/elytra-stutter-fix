package dev.rigelx2b.stutterfix.neoforge;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import org.junit.jupiter.api.Test;

/** Runs on NeoForge's loader with the game's real classes, so the mixins are applied as in the game. */
class MixinTest {

    @Test
    void bothHooksApply() {
        assertHook(FireworkRocketEntity.class, "elytraStutterFix$push");
        assertHook(LivingEntity.class, "elytraStutterFix$glide");
    }

    private static void assertHook(Class<?> target, String name) {
        assertTrue(Arrays.stream(target.getDeclaredMethods()).anyMatch(m -> m.getName().contains(name)),
            name + " is missing from " + target.getSimpleName());
    }
}
