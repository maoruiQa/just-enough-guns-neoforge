package ttv.migami.jeg.init;

import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import ttv.migami.jeg.Reference;
import ttv.migami.jeg.client.screen.AttachmentScreen;
import ttv.migami.jeg.client.screen.MagazineLoaderScreen;
import ttv.migami.jeg.vehicle.client.screen.VehicleAssemblingScreen;
import ttv.migami.jeg.vehicle.client.screen.VehicleChargingStationScreen;
import ttv.migami.jeg.vehicle.client.screen.VehicleScreen;

/** Menu screens. Since NeoForge 26.4 these go into a client registry, registered by {@link ttv.migami.jeg.client.JustEnoughGunsClient}. */
public final class ModScreens {
    public static final DependentDeferredRegister.MenuScreen MENU_SCREENS = DependentDeferredRegister.createMenuScreens(Reference.MOD_ID);

    static {
        MENU_SCREENS.registerScreen(ModMenuTypes.ATTACHMENT_MENU, AttachmentScreen::new);
        MENU_SCREENS.registerScreen(ModMenuTypes.VEHICLE_MENU, VehicleScreen::new);
        MENU_SCREENS.registerScreen(ModMenuTypes.VEHICLE_ASSEMBLING_MENU, VehicleAssemblingScreen::new);
        MENU_SCREENS.registerScreen(ModMenuTypes.VEHICLE_CHARGING_STATION_MENU, VehicleChargingStationScreen::new);
        MENU_SCREENS.registerScreen(ModMenuTypes.MAGAZINE_LOADER_MENU, MagazineLoaderScreen::new);
    }

    private ModScreens() {}
}
