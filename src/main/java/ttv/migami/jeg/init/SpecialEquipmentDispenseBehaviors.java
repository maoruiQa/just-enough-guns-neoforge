package ttv.migami.jeg.init;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.phys.Vec3;
import ttv.migami.jeg.Reference;
import ttv.migami.jeg.fabric.compat.neoforge.neoforge.registries.DeferredHolder;
import ttv.migami.jeg.fabric.compat.neoforge.neoforge.registries.DeferredRegister;
import ttv.migami.jeg.entity.PlacedExplosiveEntity;
import ttv.migami.jeg.item.SpecialExplosiveItem;

import java.util.List;
import java.util.Locale;

/**
 * Superb Warfare style dispenser throws for C4 / Claymore / TM-62.
 * <p>
 * Since Minecraft 26.4 dispenser behaviors are data driven: the {@code jeg:special_explosive} type is registered here,
 * {@code data/jeg/dispense_behavior/*.json} uses it, and the items point at those files through {@code Item.Properties#dispensed}.
 */
public final class SpecialEquipmentDispenseBehaviors {
    public static final DeferredRegister<MapCodec<? extends DispenseBehavior>> TYPES =
            DeferredRegister.create(Registries.DISPENSE_BEHAVIOR_TYPE, Reference.MOD_ID);
    public static final DeferredHolder<MapCodec<? extends DispenseBehavior>, MapCodec<ExplosiveDispense>> SPECIAL_EXPLOSIVE =
            TYPES.register("special_explosive", () -> ExplosiveDispense.MAP_CODEC);

    public static final ResourceKey<List<DispenseBehavior>> C4_BOMB = behavior("c4_bomb");
    public static final ResourceKey<List<DispenseBehavior>> CLAYMORE_MINE = behavior("claymore_mine");
    public static final ResourceKey<List<DispenseBehavior>> TM_62 = behavior("tm_62");

    private static final Codec<SpecialExplosiveItem.Kind> KIND_CODEC = Codec.STRING.comapFlatMap(
            name -> {
                for (SpecialExplosiveItem.Kind kind : SpecialExplosiveItem.Kind.values()) {
                    if (kind.name().toLowerCase(Locale.ROOT).equals(name)) {
                        return DataResult.success(kind);
                    }
                }
                return DataResult.error(() -> "Unknown special explosive kind: " + name);
            },
            kind -> kind.name().toLowerCase(Locale.ROOT)
    );

    private SpecialEquipmentDispenseBehaviors() {}

    private static ResourceKey<List<DispenseBehavior>> behavior(String path) {
        return ResourceKey.create(Registries.DISPENSE_BEHAVIOR, Reference.id(path));
    }

    public static final class ExplosiveDispense implements DispenseBehavior {
        public static final MapCodec<ExplosiveDispense> MAP_CODEC = KIND_CODEC.fieldOf("kind").xmap(ExplosiveDispense::new, behavior -> behavior.kind);

        private final SpecialExplosiveItem.Kind kind;

        private ExplosiveDispense(SpecialExplosiveItem.Kind kind) {
            this.kind = kind;
        }

        @Override
        public DispenseBehavior.DispenseResult execute(BlockSource source, ItemStack stack) {
            ServerLevel level = source.level();
            Position position = DispenserBlock.getDispensePosition(source);
            Direction direction = source.state().getValue(DispenserBlock.FACING);
            boolean remote = this.kind == SpecialExplosiveItem.Kind.C4
                    && stack.getOrDefault(ModDataComponents.C4_REMOTE.get(), false);

            PlacedExplosiveEntity entity = new PlacedExplosiveEntity(
                    level, this.kind, null, new Vec3(position.x(), position.y(), position.z()), 0.0F
            );
            if (this.kind == SpecialExplosiveItem.Kind.C4) {
                entity.setRemote(remote);
            }

            double pX = direction.getStepX();
            double pY = direction.getStepY() + (this.kind == SpecialExplosiveItem.Kind.TM_62 ? 0.0D : 0.1D);
            double pZ = direction.getStepZ();
            double speed = this.kind == SpecialExplosiveItem.Kind.TM_62 ? 0.2D : 0.05D;
            if (this.kind == SpecialExplosiveItem.Kind.CLAYMORE) {
                speed = 0.05D;
            }
            Vec3 motion = new Vec3(pX, pY, pZ).normalize().scale(speed);
            entity.setDeltaMovement(motion);
            double horizontal = motion.horizontalDistance();
            entity.setYRot((float) (Mth.atan2(motion.x, motion.z) * (180.0D / Math.PI)));
            entity.setXRot((float) (Mth.atan2(motion.y, horizontal) * (180.0D / Math.PI)));
            entity.yRotO = entity.getYRot();
            entity.xRotO = entity.getXRot();
            level.addFreshEntity(entity);
            stack.shrink(1);
            return DispenseBehavior.DispenseResult.success(stack);
        }

        @Override
        public MapCodec<ExplosiveDispense> codec() {
            return SPECIAL_EXPLOSIVE.get();
        }
    }
}
