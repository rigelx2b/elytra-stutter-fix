package dev.rigelx2b.stutterfix.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.rigelx2b.stutterfix.fabric.ElytraStutterFixFabric;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FireworkRocketEntity.class)
abstract class FireworkRocketEntityMixin {

    /** Adds the boost to the push an attached rocket gives the local player. */
    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/LivingEntity;addDeltaMovement(DDD)V"))
    private void elytraStutterFix$push(LivingEntity flyer, double x, double y, double z, Operation<Void> original) {
        if (flyer == Minecraft.getInstance().player) {
            double extra = ElytraStutterFixFabric.STATE.rocketPush(((FireworkRocketEntity) (Object) this).getId());
            if (extra != 0.0) {
                Vec3 look = flyer.getLookAngle();
                original.call(flyer, x + look.x * extra, y + look.y * extra, z + look.z * extra);
                return;
            }
        }
        original.call(flyer, x, y, z);
    }
}
