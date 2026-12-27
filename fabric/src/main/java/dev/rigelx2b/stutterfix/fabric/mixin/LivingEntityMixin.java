package dev.rigelx2b.stutterfix.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.rigelx2b.stutterfix.fabric.ElytraStutterFixFabric;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {

    /** Gives back part of the glide drag while a boost fades. */
    @ModifyExpressionValue(method = "travelFallFlying", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/LivingEntity;updateFallFlyingMovement(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 elytraStutterFix$glide(Vec3 velocity) {
        if ((Object) this != Minecraft.getInstance().player) {
            return velocity;
        }
        double factor = ElytraStutterFixFabric.STATE.glide(velocity.length());
        return factor == 1.0 ? velocity : velocity.scale(factor);
    }
}
