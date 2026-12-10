package ttv.migami.jeg.client;

import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.FlameParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SmokeParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import ttv.migami.jeg.Reference;
import ttv.migami.jeg.client.particle.BigExplosionParticle;
import ttv.migami.jeg.client.particle.CannonMuzzleFlareParticle;
import ttv.migami.jeg.client.particle.CasingParticle;
import ttv.migami.jeg.client.particle.CustomSmokeParticle;
import ttv.migami.jeg.client.particle.EntityLaserParticle;
import ttv.migami.jeg.client.particle.FlareSmokeParticle;
import ttv.migami.jeg.client.particle.GunMuzzleFlashParticle;
import ttv.migami.jeg.client.particle.LaserParticle;
import ttv.migami.jeg.client.particle.SmallExplosionParticle;
import ttv.migami.jeg.init.ModParticleTypes;

/** Particle providers. Since NeoForge 26.4 these go into a client registry, registered by {@link JustEnoughGunsClient}. */
public final class ParticleFactoryRegistry {
    public static final DependentDeferredRegister.ParticleProviders PARTICLE_PROVIDERS = DependentDeferredRegister.createParticleProviders(Reference.MOD_ID);

    static {
        PARTICLE_PROVIDERS.registerSpriteRegistration(ModParticleTypes.LASER, LaserParticle.Provider::new);
        PARTICLE_PROVIDERS.registerSpriteRegistration(ModParticleTypes.BIG_EXPLOSION, BigExplosionParticle.Provider::new);
        PARTICLE_PROVIDERS.registerSpriteRegistration(ModParticleTypes.SMALL_EXPLOSION, SmallExplosionParticle.Provider::new);
        PARTICLE_PROVIDERS.registerSpriteRegistration(ModParticleTypes.SMOKE, SmokeParticle.Provider::new);
        PARTICLE_PROVIDERS.registerSpriteRegistration(ModParticleTypes.FIRE, FlameParticle.Provider::new);
        PARTICLE_PROVIDERS.registerSpriteRegistration(ModParticleTypes.ENTITY_LASER, EntityLaserParticle.Provider::new);

        PARTICLE_PROVIDERS.registerSpriteRegistration(ModParticleTypes.FLARE_SMOKE, FlareSmokeParticle.SmokeProvider::new);
        PARTICLE_PROVIDERS.registerSpriteRegistration(ModParticleTypes.FLARE, FlareSmokeParticle.RedProvider::new);
        PARTICLE_PROVIDERS.registerSpriteRegistration(ModParticleTypes.BLUE_FLARE, FlareSmokeParticle.BlueProvider::new);
        PARTICLE_PROVIDERS.registerSpriteRegistration(ModParticleTypes.COLORED_FLARE_SMOKE, FlareSmokeParticle.ColoredProvider::new);
        PARTICLE_PROVIDERS.registerSpriteRegistration(ModParticleTypes.CUSTOM_SMOKE, CustomSmokeParticle.Provider::new);

        PARTICLE_PROVIDERS.registerSpriteRegistration(ModParticleTypes.FLAME, FlameParticle.Provider::new);
        PARTICLE_PROVIDERS.registerSpriteRegistration(ModParticleTypes.BLUE_FLAME, FlameParticle.Provider::new);
        PARTICLE_PROVIDERS.registerSpriteRegistration(ModParticleTypes.GUN_MUZZLE_FLASH, GunMuzzleFlashParticle.Provider::new);
        PARTICLE_PROVIDERS.registerSpriteRegistration(ModParticleTypes.CASING_PARTICLE, CasingParticle.Provider::new);
        PARTICLE_PROVIDERS.registerSpriteRegistration(ModParticleTypes.SHELL_PARTICLE, CasingParticle.Provider::new);
        PARTICLE_PROVIDERS.registerSpriteRegistration(ModParticleTypes.SPECTRE_CASING_PARTICLE, CasingParticle.Provider::new);
        PARTICLE_PROVIDERS.registerSpriteRegistration(ModParticleTypes.CANNON_MUZZLE_FLARE, CannonMuzzleFlareParticle.Provider::new);

        // These types have had no client particle since the 26.x line. 26.4 requires a provider for every particle
        // type, so they get one that spawns nothing, as before.
        PARTICLE_PROVIDERS.registerProvider(ModParticleTypes.SONIC_RING, NoParticle::new);
        PARTICLE_PROVIDERS.registerProvider(ModParticleTypes.BIG_SONIC_RING, NoParticle::new);
        PARTICLE_PROVIDERS.registerProvider(ModParticleTypes.CONFETTI, NoParticle::new);
        PARTICLE_PROVIDERS.registerProvider(ModParticleTypes.HIT_MARKER, NoParticle::new);
        PARTICLE_PROVIDERS.registerProvider(ModParticleTypes.POPCORN, NoParticle::new);
    }

    /** Spawns nothing. One instance per particle type: the registry refuses the same provider object twice. */
    private static final class NoParticle implements ParticleProvider<SimpleParticleType> {
        @Override
        public @Nullable Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z,
                                                 double xAux, double yAux, double zAux, RandomSource random) {
            return null;
        }
    }

    private ParticleFactoryRegistry() {}
}
