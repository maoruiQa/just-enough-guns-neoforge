package ttv.migami.jeg.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import ttv.migami.jeg.Reference;
import ttv.migami.jeg.init.ModScreens;

/**
 * Client-only entry point. NeoForge 26.4 replaced the renderer, menu screen and particle provider registration
 * events with client registries, which have to be registered on the mod bus like any other deferred register.
 */
@Mod(value = Reference.MOD_ID, dist = Dist.CLIENT)
public final class JustEnoughGunsClient {
    public JustEnoughGunsClient(IEventBus modBus) {
        ClientSetup.ENTITY_RENDERERS.register(modBus);
        ClientSetup.BLOCK_ENTITY_RENDERERS.register(modBus);
        ModScreens.MENU_SCREENS.register(modBus);
        ParticleFactoryRegistry.PARTICLE_PROVIDERS.register(modBus);
    }
}
