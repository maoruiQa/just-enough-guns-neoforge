package ttv.migami.jeg.client;

import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ttv.migami.jeg.Reference;
import ttv.migami.jeg.client.render.entity.BulletRenderer;
import ttv.migami.jeg.client.render.entity.GhoulRenderer;
import ttv.migami.jeg.client.render.entity.PhantomGunnerGeoRenderer;
import ttv.migami.jeg.client.render.entity.RaidEntityRenderer;
import ttv.migami.jeg.client.render.entity.TerrorPhantomGeoRenderer;
import ttv.migami.jeg.init.ModBlockEntities;
import ttv.migami.jeg.init.ModDataComponents;
import ttv.migami.jeg.init.ModEntities;
import ttv.migami.jeg.init.ModItems;
import ttv.migami.jeg.vehicle.client.render.A10Renderer;
import ttv.migami.jeg.vehicle.client.render.Ah6Renderer;
import ttv.migami.jeg.vehicle.client.render.Bmp2Renderer;
import ttv.migami.jeg.vehicle.client.render.Hpj11Renderer;
import ttv.migami.jeg.vehicle.client.render.LaserTowerRenderer;
import ttv.migami.jeg.vehicle.client.render.Lav150Renderer;
import ttv.migami.jeg.vehicle.client.render.Mi28Renderer;
import ttv.migami.jeg.vehicle.client.render.SpeedboatRenderer;
import ttv.migami.jeg.vehicle.client.render.Tom6Renderer;
import ttv.migami.jeg.vehicle.client.render.TruckRenderer;
import ttv.migami.jeg.vehicle.client.render.VehicleDecoyRenderer;
import ttv.migami.jeg.vehicle.client.render.VehicleGeoRenderer;
import ttv.migami.jeg.client.render.entity.DroneGeoRenderer;
import ttv.migami.jeg.client.render.entity.SpecialExplosiveGeoRenderer;
import ttv.migami.jeg.vehicle.client.render.VehicleMissileRenderer;
import ttv.migami.jeg.vehicle.client.render.WaveforceTowerRenderer;
import ttv.migami.jeg.vehicle.client.render.block.VehicleAssemblingTableBlockEntityRenderer;

@EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class ClientSetup {
    private static final Logger LOGGER = LogManager.getLogger(Reference.MOD_ID + ".ClientSetup");

    private ClientSetup() {}

    /** Entity renderers. Since NeoForge 26.4 these go into a client registry, registered by {@link JustEnoughGunsClient}. */
    public static final DependentDeferredRegister.EntityRenderers ENTITY_RENDERERS = DependentDeferredRegister.createEntityRenderers(Reference.MOD_ID);
    /** Block entity renderers, registered by {@link JustEnoughGunsClient}. */
    public static final DependentDeferredRegister.BlockEntityRenderers BLOCK_ENTITY_RENDERERS = DependentDeferredRegister.createBlockEntityRenderers(Reference.MOD_ID);

    static {
        BLOCK_ENTITY_RENDERERS.registerRenderer(ModBlockEntities.VEHICLE_ASSEMBLING_TABLE, VehicleAssemblingTableBlockEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntities.GHOUL, GhoulRenderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntities.BULLET, BulletRenderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntities.GRENADE, context -> new ThrownItemRenderer<>(context, 1.0F, true));
        ENTITY_RENDERERS.registerRenderer(ModEntities.STUN_GRENADE, context -> new ThrownItemRenderer<>(context, 1.0F, true));
        ENTITY_RENDERERS.registerRenderer(ModEntities.SMOKE_GRENADE, context -> new ThrownItemRenderer<>(context, 1.0F, true));
        ENTITY_RENDERERS.registerRenderer(ModEntities.MOLOTOV_COCKTAIL, context -> new ThrownItemRenderer<>(context, 1.0F, true));
        ENTITY_RENDERERS.registerRenderer(ModEntities.WATER_BOMB, context -> new ThrownItemRenderer<>(context, 1.0F, true));
        ENTITY_RENDERERS.registerRenderer(ModEntities.PHANTOM_GUNNER, PhantomGunnerGeoRenderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntities.PHANTOM_GUNNER_MINION, PhantomGunnerGeoRenderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntities.TERROR_PHANTOM, TerrorPhantomGeoRenderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntities.TERROR_PHANTOM_GUARDIAN, TerrorPhantomGeoRenderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntities.RAID_ENTITY, RaidEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntities.TEST_WHEEL_VEHICLE, VehicleGeoRenderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntities.LIGHT_COMBAT_VEHICLE, VehicleGeoRenderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntities.TEST_HELICOPTER, VehicleGeoRenderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntities.TEST_BOAT, VehicleGeoRenderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntities.TEST_ARTILLERY, VehicleGeoRenderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntities.TEST_AIRCRAFT, VehicleGeoRenderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntities.TRUCK, TruckRenderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntities.LAV150, Lav150Renderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntities.SPEEDBOAT, SpeedboatRenderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntities.AH6, Ah6Renderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntities.A10, A10Renderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntities.BMP2, Bmp2Renderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntities.MI28, Mi28Renderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntities.TOM6, Tom6Renderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntities.LASER_TOWER, LaserTowerRenderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntities.HPJ11, Hpj11Renderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntities.WAVEFORCE_TOWER, WaveforceTowerRenderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntities.VEHICLE_DECOY, VehicleDecoyRenderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntities.VEHICLE_MISSILE, VehicleMissileRenderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntities.PLACED_EXPLOSIVE, SpecialExplosiveGeoRenderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntities.DRONE, DroneGeoRenderer::new);
    }

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        try {
            LOGGER.debug("Registering client extensions for gun items");

            int registeredCount = 0;
            for (var holder : ModItems.GUNS.values()) {
                event.registerItem(new GunItemClientExtensions(holder.get()), holder.get());
                registeredCount++;
            }

            LOGGER.debug("Successfully registered {} gun item client extensions", registeredCount);
        } catch (Exception e) {
            LOGGER.error("Failed to register client extensions", e);
            throw e;
        }
    }


    // NOTE: In NeoForge 1.21+, RegisterColorHandlersEvent.Item was replaced with RegisterColorHandlersEvent.ItemTintSources
    // This requires creating custom ItemTintSource implementations which is more complex.
    // Color data component and tooltip display are functional, visual rendering is disabled for now.
    // TODO: Implement ItemTintSource for dynamic color rendering in future update
}
