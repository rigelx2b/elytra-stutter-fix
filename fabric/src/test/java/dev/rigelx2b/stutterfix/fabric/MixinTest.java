package dev.rigelx2b.stutterfix.fabric;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.rigelx2b.stutterfix.Protocol;
import dev.rigelx2b.stutterfix.client.BoostPayload;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import net.minecraft.SharedConstants;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Runs on Fabric Loader with the game's real classes, so the mixins are applied as in the game. */
class MixinTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void bothHooksApply() {
        assertHook(FireworkRocketEntity.class, "elytraStutterFix$push");
        assertHook(LivingEntity.class, "elytraStutterFix$glide");
    }

    private static void assertHook(Class<?> target, String name) {
        assertTrue(Arrays.stream(target.getDeclaredMethods()).anyMatch(m -> m.getName().contains(name)),
            name + " is missing from " + target.getSimpleName());
    }

    @Test
    void payloadIsTheProtocolsBytes() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        BoostPayload.CODEC.encode(buf, new BoostPayload(Protocol.hello()));
        assertEquals(3, buf.readableBytes());
        assertArrayEquals(Protocol.hello(), BoostPayload.CODEC.decode(buf).bytes());
        assertEquals("elytra_stutter_fix:main", BoostPayload.TYPE.id().toString());
    }
}
