package ttv.migami.jeg.vehicle.entity.base;

import ttv.migami.jeg.util.MthCompat;

public record VehicleInput(
        boolean forward,
        boolean backward,
        boolean left,
        boolean right,
        boolean brake,
        boolean ascend,
        boolean descend,
        boolean fire,
        boolean reload,
        boolean freeLook,
        boolean switchWeapon,
        boolean previousWeapon,
        int weaponSlot,
        boolean seekTarget,
        boolean deployDecoy,
        float mouseX,
        float mouseY,
        boolean aiming,
        boolean toggleHover
) {
    public VehicleInput(boolean forward, boolean backward, boolean left, boolean right, boolean brake, boolean ascend, boolean descend, boolean fire, boolean reload, boolean freeLook, boolean switchWeapon, boolean previousWeapon, int weaponSlot, boolean seekTarget, boolean deployDecoy, float mouseX, float mouseY) {
        this(forward, backward, left, right, brake, ascend, descend, fire, reload, freeLook, switchWeapon, previousWeapon, weaponSlot, seekTarget, deployDecoy, mouseX, mouseY, false);
    }

    public VehicleInput(boolean forward, boolean backward, boolean left, boolean right, boolean brake, boolean ascend, boolean descend, boolean fire, boolean reload, boolean freeLook, boolean switchWeapon, boolean previousWeapon, int weaponSlot, boolean seekTarget, boolean deployDecoy, float mouseX, float mouseY, boolean aiming) {
        this(forward, backward, left, right, brake, ascend, descend, fire, reload, freeLook, switchWeapon, previousWeapon, weaponSlot, seekTarget, deployDecoy, mouseX, mouseY, aiming, false);
    }

    public static final VehicleInput EMPTY = new VehicleInput(false, false, false, false, false, false, false, false, false, false, false, false, -1, false, false, 0.0F, 0.0F);

    public VehicleInput {
        mouseX = Float.isFinite(mouseX) ? ttv.migami.jeg.util.MthCompat.clamp(mouseX, -2000.0F, 2000.0F) : 0.0F;
        mouseY = Float.isFinite(mouseY) ? ttv.migami.jeg.util.MthCompat.clamp(mouseY, -2000.0F, 2000.0F) : 0.0F;
    }

    public int forwardAxis() {
        return (this.forward ? 1 : 0) - (this.backward ? 1 : 0);
    }

    public int strafeAxis() {
        return (this.left ? 1 : 0) - (this.right ? 1 : 0);
    }

    public int verticalAxis() {
        return (this.ascend ? 1 : 0) - (this.descend ? 1 : 0);
    }
}
