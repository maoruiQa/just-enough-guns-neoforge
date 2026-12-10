package ttv.migami.jeg.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import ttv.migami.jeg.init.ModDamageTypes;
import ttv.migami.jeg.vehicle.ai.EnemyVehicleCombat;

/** Retain native block drops/hooks while matching SW's weak block blast ray power. */
@Mixin(ServerExplosion.class)
public abstract class VehicleExplosionMixin {
    @Shadow @Final private DamageSource damageSource;

    /**
     * Caps explosion knockback after NeoForge's explosion knockback event, so the capped vector is both applied to the entity
     * and sent to hit players. This must not redirect the push call itself: other mods (Carpet on Fabric) redirect that
     * call, and two redirects on one call fail to apply and crash the game.
     */
    @ModifyExpressionValue(method = "hurtEntities(Ljava/util/List;)V", at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/event/EventHooks;getExplosionKnockback(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/ServerExplosion;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Ljava/util/List;)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 jeg$limitImpulse(Vec3 impulse, @Local Entity entity) {
        return EnemyVehicleCombat.limitImpulse(entity, this.damageSource, impulse);
    }

    @ModifyConstant(method = "calculateExplodedPositions", constant = @Constant(floatValue = .7F))
    private float jeg$vehicleBlastBase(float original) {
        return this.damageSource.is(ModDamageTypes.CUSTOM_EXPLOSION) ? .2F : original;
    }

    @ModifyConstant(method = "calculateExplodedPositions", constant = @Constant(floatValue = .6F))
    private float jeg$vehicleBlastVariation(float original) {
        return this.damageSource.is(ModDamageTypes.CUSTOM_EXPLOSION) ? .15F : original;
    }
}
