package ttv.migami.jeg.gun;

import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import ttv.migami.jeg.util.MthCompat;

public record GunStats(
        Identifier id,
        @Nullable Identifier ammoItem,
        String reloadType,
        int magazineSize,
        int reloadTime,
        int additionalReloadTime,
        int fireDelay,
        float damage,
        float projectileSpeed,
        int projectileLife,
        boolean gravity,
        boolean flameTrail,
        float spread,
        int projectileAmount,
        @Nullable Identifier fireSound,
        @Nullable Identifier silencedFireSound,
        @Nullable Identifier enchantedFireSound,
        @Nullable Identifier reloadStartSound,
        @Nullable Identifier reloadLoadSound,
        @Nullable Identifier reloadEndSound,
        @Nullable Identifier ejectorPullSound,
        @Nullable Identifier ejectorReleaseSound,
        float projectileSize,
        int trailColor,
        float trailLengthMultiplier
) {
    public static final float STANDARD_BULLET_PROJECTILE_SIZE = 0.05F;

    public boolean usesMagazine() {
        return switch (reloadType) {
            case "jeg:mag_fed", "jeg:magazine" -> true;
            default -> false;
        };
    }

    public boolean isInventoryFed() {
        return "jeg:inventory_fed".equals(reloadType);
    }

    public int totalReloadTime() {
        return Math.max(0, reloadTime + additionalReloadTime);
    }

    public Optional<SoundEvent> fireSoundEvent() {
        return resolveSound(fireSound);
    }

    public Optional<SoundEvent> silencedFireSoundEvent() {
        return resolveSound(silencedFireSound);
    }

    public Optional<SoundEvent> enchantedFireSoundEvent() {
        return resolveSound(enchantedFireSound);
    }

    public Optional<SoundEvent> reloadStartSoundEvent() {
        return resolveSound(reloadStartSound);
    }

    public Optional<SoundEvent> reloadLoadSoundEvent() {
        return resolveSound(reloadLoadSound);
    }

    public Optional<SoundEvent> reloadEndSoundEvent() {
        return resolveSound(reloadEndSound);
    }

    private Optional<SoundEvent> resolveSound(@Nullable Identifier location) {
        if (location == null) {
            return Optional.empty();
        }
        return BuiltInRegistries.SOUND_EVENT.getOptional(location);
    }

    public float clampedProjectileSize() {
        return Math.max(0.01F, projectileSize);
    }

    public float clampedTrailLength() {
        return Math.max(0.1F, trailLengthMultiplier);
    }

    public float recoilKick() {
        float base = Math.max(0.05F, damage / 18.0F);
        if (projectileAmount > 1) {
            base += (projectileAmount - 1) * 0.02F;
        }
        base += MthCompat.clamp(spread / 45.0F, 0.0F, 0.15F);
        return Math.min(0.6F, base);
    }
}
