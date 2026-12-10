package ttv.migami.jeg.vehicle.entity.base;

import java.util.HashMap;
import java.util.HashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import com.mojang.math.Axis;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoveSimulationType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4d;
import org.joml.Vector4d;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import ttv.migami.jeg.advancement.GameplayActions;
import ttv.migami.jeg.network.NetworkHandler;
import ttv.migami.jeg.Reference;
import ttv.migami.jeg.entity.BulletEntity;
import ttv.migami.jeg.faction.GunnerFriendlyFireEvents;
import ttv.migami.jeg.gun.BallisticProtection;
import ttv.migami.jeg.gun.GunStats;
import ttv.migami.jeg.init.ModDamageTypes;
import ttv.migami.jeg.init.ModItems;
import ttv.migami.jeg.init.ModParticleTypes;
import ttv.migami.jeg.init.ModSounds;
import ttv.migami.jeg.item.RepairToolItem;
import ttv.migami.jeg.particle.CannonMuzzleFlareOption;
import ttv.migami.jeg.util.MthCompat;
import ttv.migami.jeg.vehicle.block.entity.VehicleContainerBlockEntity;
import ttv.migami.jeg.vehicle.ai.EnemyVehicleController;
import ttv.migami.jeg.vehicle.data.DefaultVehicleData;
import ttv.migami.jeg.vehicle.data.VehiclePartArmorProfile;
import ttv.migami.jeg.vehicle.data.VehicleData;
import ttv.migami.jeg.vehicle.data.VehicleDataManager;
import ttv.migami.jeg.vehicle.data.subdata.CameraPos;
import ttv.migami.jeg.vehicle.data.subdata.CollisionLevel;
import ttv.migami.jeg.vehicle.data.subdata.DismountInfo;
import ttv.migami.jeg.vehicle.data.subdata.EngineInfo;
import ttv.migami.jeg.vehicle.data.subdata.OBBInfo;
import ttv.migami.jeg.vehicle.data.subdata.VehicleDamageProfile;
import ttv.migami.jeg.vehicle.util.VehiclePartHit;
import ttv.migami.jeg.util.SwStyleExplosion;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.core.particles.ParticleTypes;
import ttv.migami.jeg.vehicle.data.subdata.SeatInfo;
import ttv.migami.jeg.vehicle.data.subdata.SeekInfo;
import ttv.migami.jeg.vehicle.data.subdata.VehicleContainerType;
import ttv.migami.jeg.vehicle.data.subdata.VehicleWeaponInfo;
import ttv.migami.jeg.vehicle.data.subdata.VehicleType;
import ttv.migami.jeg.vehicle.menu.VehicleMenu;
import ttv.migami.jeg.vehicle.projectile.VehicleDecoyEntity;
import ttv.migami.jeg.vehicle.projectile.VehicleMissileEntity;
import ttv.migami.jeg.vehicle.util.VehicleSoundHelper;
import ttv.migami.jeg.vehicle.util.VehicleGeometry;
import ttv.migami.jeg.vehicle.util.VehicleMissileProfile;
import ttv.migami.jeg.vehicle.util.VehicleWeaponStats;

public class VehicleEntity extends Entity implements MenuProvider, GeoEntity {
    private static final double CLIENT_RESYNC_DISTANCE_SQR = 4.0D;
    private static final double CLIENT_RESYNC_HORIZONTAL_MOTION_DELTA_SQR = 0.16D;
    private static final float CLIENT_RESYNC_YAW_DELTA = 12.0F;
    private static final float CLIENT_RESYNC_PITCH_DELTA = 12.0F;
    private static final int MOVING_DRIVER_STATE_SYNC_INTERVAL = 2;
    private static final int UNMANNED_AIRBORNE_STATE_SYNC_INTERVAL = 1;
    private static final int REMOTE_VEHICLE_NETWORK_LERP_STEPS = 10;
    private static final double VEHICLE_IDLE_FALL_SPEED_THRESHOLD = 1.0E-4D;
    private static final double VEHICLE_IDLE_SYNC_MOTION_THRESHOLD_SQR = 1.0E-4D;
    private static final double VEHICLE_IDLE_SYNC_Y_DELTA = 1.0E-3D;
    private static final float OTHER_VEHICLE_COLLISION_LENGTH_SCALE = 1.2F;
    private static final float SPEEDBOAT_COLLISION_LENGTH_SCALE = 1.2F;
    private static final double SPEEDBOAT_COLLISION_FORWARD_SHIFT = 0.15D;
    private static final double BOAT_WATER_PROBE_BELOW = 0.2D;
    private static final double BOAT_WATER_PROBE_ABOVE = 0.35D;
    private static final int BOAT_WATERBORNE_MEMORY_TICKS = 8;
    private static final double SPEEDBOAT_BOW_BLOCK_PROBE_DISTANCE = 0.35D;
    private static final double SPEEDBOAT_BOW_BLOCK_PROBE_HALF_WIDTH = 0.95D;
    private static final double SPEEDBOAT_BOW_BLOCK_PROBE_LOW_Y = 0.35D;
    private static final double SPEEDBOAT_BOW_BLOCK_PROBE_HIGH_Y = 0.9D;
    private static final double SPEEDBOAT_WATER_CRUISE_SPEED = 40.0D / 72.0D;
    private static final int DISMOUNT_LERP_SUPPRESSION_TICKS = 20;
    private static final int DISMOUNT_FOLLOWUP_SYNC_TICKS = 40;
    private static final double OBB_ENTITY_COLLISION_EPSILON = 1.0E-4D;
    private static final Set<String> RADAR_WARNING_VEHICLES = Set.of("lav150", "bmp2", "ah6", "mi28", "speedboat");

    private static final EntityDataAccessor<String> DATA_VEHICLE_ID = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> DATA_LEFT_WHEEL_HEALTH = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_RIGHT_WHEEL_HEALTH = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_ENGINE_HEALTH = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_SUB_ENGINE_HEALTH = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_TURRET_HEALTH = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_HOVER_MODE = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_AIMING_SEATS = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_HEALTH = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_ENERGY = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_RIFLE_AMMO = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SELECTED_WEAPON = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_SELECTED_WEAPONS_BY_SEAT = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DATA_WEAPON_AMMO_BY_SLOT = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DATA_WEAPON_RESERVE_AMMO_BY_SLOT = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_SELECTED_WEAPON_AMMO = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SELECTED_WEAPON_RESERVE_AMMO = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SELECTED_WEAPON_RELOADING = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_SELECTED_WEAPON_RELOAD_TICKS = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_RELOADING_WEAPON = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FLARE_AMMO = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_DECOY_COOLDOWN = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_MISSILE_LOCKED = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_MISSILE_LOCK_TARGET = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_MISSILE_SEEK_TICKS = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_WARNING_MESSAGE = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_WARNING_UNTIL_TICK = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_LEFT_WHEEL_DAMAGED = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_RIGHT_WHEEL_DAMAGED = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_ENGINE_DAMAGED = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_SUB_ENGINE_DAMAGED = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_TURRET_DAMAGED = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_TURRET_YAW = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_TURRET_PITCH = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_PROPELLER_ROT = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_PROPELLER_SPEED = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_ROLL = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_WEAPON_FIRING = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_ACTIVE_FIRE_WEAPON = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
    private static final Identifier RIFLE_AMMO = Reference.id("rifle_ammo");
    private static final Identifier FLARE_AMMO = Reference.id("flare");
    private static final int FLARE_DECOY_COOLDOWN_TICKS = 400;
    private static final int LAND_DECOY_COOLDOWN_TICKS = 500;
    private static final int FLARE_BURST_LAST_DELAY_TICKS = 48;
    private static final int FLARE_BURST_INTERVAL_TICKS = 6;
    private static final int REDSTONE_ENERGY_VALUE = 20;
    private static final int ENERGY_RECHARGE_INTERVAL = 20;
    private static final int VEHICLE_WARNING_DISPLAY_TICKS = 60;
    private static final int VEHICLE_WARNING_SOUND_INTERVAL_TICKS = 10;
    private static final int RAM_DAMAGE_COOLDOWN_TICKS = 10;
    private static final String TAG_VEHICLE_ID = "VehicleDataId";
    private static final String TAG_HEALTH = "Health";
    private static final String TAG_ENERGY = "Energy";
    private static final String TAG_ITEMS = "Items";
    private static final String TAG_REPAIR_COOLDOWN = "RepairCooldown";
    private static final String TAG_SELECTED_WEAPON = "SelectedWeapon";
    private static final String TAG_SELECTED_WEAPONS = "SelectedWeapons";
    private static final String TAG_LOADED_WEAPON_AMMO = "LoadedWeaponAmmo";
    private static final String TAG_LOADED_WEAPON_SLOT = "WeaponSlot";
    private static final String TAG_LOADED_WEAPON_COUNT = "LoadedAmmo";
    private static final String TAG_DECOY_COOLDOWN = "DecoyCooldown";
    private static final String TAG_SEAT_ASSIGNMENTS = "SeatAssignments";
    private static final String TAG_SEAT_PASSENGER = "Passenger";
    private static final String TAG_SEAT_INDEX = "Seat";
    private static final String TAG_LEFT_WHEEL_HEALTH = "LeftWheelHealth";
    private static final String TAG_RIGHT_WHEEL_HEALTH = "RightWheelHealth";
    private static final String TAG_ENGINE_HEALTH = "EngineHealth";
    private static final String TAG_SUB_ENGINE_HEALTH = "SubEngineHealth";
    private static final String TAG_TURRET_HEALTH = "TurretHealth";
    private static final String TAG_PERSISTENT_DATA = "PersistentData";
    private static final String GECKO_CONTROLLER = "Vehicle";
    private static final Map<String, String> VEHICLE_IDLE_ANIMATIONS = Map.of(
            "lav150", "animation.lav_150.idle",
            "speedboat", "animation.speedboat.idle",
            "laser_tower", "animation.lt.idle",
            "waveforce_tower", "animation.waveforce_tower.idle"
    );
    private static final float PART_MAX_HEALTH = VehicleDamageProfile.PART_MAX_HEALTH;
    private static final float REPAIR_KIT_HULL_REPAIR = 12.0F;
    private static final float REPAIR_KIT_PART_REPAIR = 5.0F;
    private static final double RAM_DAMAGE_MIN_SPEED = 0.18D;
    private static final double VEHICLE_COLLISION_MIN_RELATIVE_SPEED = 0.25D;
    private static final double VEHICLE_IMPACT_FEEDBACK_MIN_SPEED = 0.3D;
    private static final int VEHICLE_IMPACT_SOUND_COOLDOWN_TICKS = 4;
    private static final int VEHICLE_IMPACT_DAMAGE_COOLDOWN_TICKS = 10;
    private static final double VEHICLE_HORIZONTAL_IMPACT_DAMAGE_THRESHOLD = 0.25D;
    private static final double VEHICLE_VERTICAL_IMPACT_DAMAGE_THRESHOLD = 0.45D;
    private static final double VEHICLE_HORIZONTAL_IMPACT_DAMAGE_LIGHT_END = 0.45D;
    private static final double VEHICLE_HORIZONTAL_IMPACT_LIGHT_DAMAGE_SCALE = 8.0D;
    private static final double VEHICLE_HORIZONTAL_IMPACT_HEAVY_DAMAGE_SCALE = 120.0D;
    private static final double VEHICLE_IMPACT_DAMAGE_MIN_MULTIPLIER = 0.25D;
    private static final double VEHICLE_IMPACT_MULTIPLIER_DROP_REFERENCE = 7.5D;
    private static final double VEHICLE_IMPACT_MULTIPLIER_HORIZONTAL_REFERENCE = 0.38D;
    private static final double VEHICLE_IMPACT_MULTIPLIER_VERTICAL_REFERENCE = 0.55D;
    private static final int LAND_VEHICLE_FALL_DAMAGE_AIRBORNE_TICKS = 14;
    private static final double LAND_VEHICLE_FALL_DAMAGE_MIN_VERTICAL_SPEED = 0.18D;
    private static final double VEHICLE_FALL_IMPACT_SAFE_DROP = 6.0D;
    private static final double VEHICLE_FALL_IMPACT_LIGHT_DROP_END = 10.0D;
    private static final double VEHICLE_FALL_IMPACT_LIGHT_DAMAGE_SCALE = 0.8D;
    private static final double VEHICLE_FALL_IMPACT_HEAVY_LINEAR_SCALE = 1.25D;
    private static final double VEHICLE_FALL_IMPACT_HEAVY_CURVE_SCALE = 0.5D;
    private static final double VEHICLE_FALL_IMPACT_SPEED_DAMAGE_SCALE = 7.5D;
    private static final double AIR_VEHICLE_CONTROLLED_FULL_DROP_SPEED = 1.2D;
    private static final double HELICOPTER_FATAL_IMPACT_SPEED = 1.2D;
    private static final double AIR_VEHICLE_UNCONTROLLED_IMPACT_DAMAGE_THRESHOLD = LAND_VEHICLE_FALL_DAMAGE_MIN_VERTICAL_SPEED;
    private static final double AIR_VEHICLE_UNCONTROLLED_FULL_DROP_SPEED = 0.35D;
    private static final double HELICOPTER_SAFE_DESCENT_SPEED = 0.35D;
    private static final double HELICOPTER_MAX_DESCENT_SPEED = 1.05D;
    private static final double HELICOPTER_FORCED_DESCENT_ACCELERATION = 0.035D * 0.70D;
    private static final double HELICOPTER_VERTICAL_IMPACT_MAX_DAMAGE_RATIO = 0.70D;
    private static final float HELICOPTER_DESCENT_ROTOR_SPEED = 0.035F;
    private static final double HELICOPTER_DANGEROUS_DESCENT_WARNING_MIN_ALTITUDE = 8.0D;
    private static final float HELICOPTER_DANGEROUS_DESCENT_WARNING_VOLUME = 14.0F;
    private static final double LAND_VEHICLE_BODY_IMPACT_MIN_SPEED = 0.22D;
    private static final double LAND_VEHICLE_BODY_IMPACT_MAX_MOVED_RATIO = 0.75D;
    private static final double LAND_VEHICLE_BODY_IMPACT_PROBE_DISTANCE = 0.65D;
    private static final double AI_HELICOPTER_SPAWN_ENGINE_POWER = 0.095D;
    private static final double AI_HELICOPTER_SPAWN_UPWARD_SPEED = 0.16D;
    private static final float AI_HELICOPTER_SPAWN_ROTOR_SPEED = 0.09F;
    private static final double VEHICLE_ENTITY_COLLISION_SEARCH_EXPANSION = 0.45D;
    private static final double VEHICLE_ENTITY_COLLISION_DAMPING = 0.45D;
    private static final double VEHICLE_EXPLOSION_KNOCKBACK_REFERENCE_MASS = 16.0D;
    private static final double VEHICLE_EXPLOSION_KNOCKBACK_MIN_SCALE = 0.04D;
    private static final double VEHICLE_EXPLOSION_KNOCKBACK_MAX_SCALE = 0.22D;
    private static final float VEHICLE_COLLISION_SELF_DAMAGE_MULTIPLIER = 0.65F;
    private static final double HELICOPTER_ALTITUDE_LIMIT = 160.0D;
    private static final double HELICOPTER_ALTITUDE_SOFT_ZONE = 12.0D;
    private static final double AIRCRAFT_IDLE_DESCENT_ACCELERATION = 0.03D;
    private static final double AIRCRAFT_FORCED_DESCENT_ACCELERATION = HELICOPTER_FORCED_DESCENT_ACCELERATION;
    private static final double AIRCRAFT_MAX_DESCENT_SPEED = HELICOPTER_MAX_DESCENT_SPEED;
    private static final float HELICOPTER_ROTOR_GROUND_DAMAGE = 1.0F;
    private static final float HELICOPTER_ROTOR_DAMAGE_MIN_SPEED = 0.02F;
    private static final double HELICOPTER_ROTOR_CONTACT_SAMPLE_RADIUS = 0.55D;
    private static final double DEFAULT_SEEK_RANGE = 64.0D;
    private static final double DEFAULT_SEEK_MIN_DOT = 0.985D;
    private static final int DEFAULT_SEEK_TIME_TICKS = 10;
    private static final double GRAVITY = 0.08D;

    private final SimpleContainer inventory = new SimpleContainer(VehicleMenu.MAX_VEHICLE_SLOT_COUNT);
    private final AnimatableInstanceCache geckoCache = GeckoLibUtil.createInstanceCache(this);
    private final CompoundTag persistentData = new CompoundTag();
    private final Map<UUID, Integer> seatAssignments = new HashMap<>();
    private final Map<UUID, Integer> recentDismountSeatAssignments = new HashMap<>();
    private final Set<UUID> preservedSeatAssignments = new HashSet<>();
    private final List<ServerPlayer> pendingSeatSyncPlayers = new ArrayList<>();
    private final Map<Integer, Integer> loadedAmmoByWeaponSlot = new HashMap<>();
    private final Map<Integer, Integer> selectedWeaponSlotBySeat = new HashMap<>();
    private final Map<Integer, AiWeaponControl> aiWeaponControlBySeat = new HashMap<>();
    private final Map<Integer, Integer> aiFireCooldownByWeaponSlot = new HashMap<>();
    private VehicleInput input = VehicleInput.EMPTY;
    private int repairCooldown;
    private int fireCooldown;
    private int activeReloadWeaponSlot = -1;
    @Nullable private ServerPlayer activeReloadPlayer;
    private int activeReloadTicks;
    private int decoyCooldown;
    private int energyRechargeTick;
    private int ramDamageCooldown;
    private int unsupportedVehicleTicks;
    private double airborneStartY = Double.NaN;
    private double airborneMaxY = Double.NaN;
    @Nullable
    private OBBInfo.Part pendingHitPart;
    private int lastVehicleImpactSoundTick = Integer.MIN_VALUE;
    private int lastVehicleStrikeSoundTick = -VEHICLE_IMPACT_SOUND_COOLDOWN_TICKS;
    private Direction.Axis horizontalImpactAxisThisMove;
    private boolean verticalImpactFeedbackThisMove;
    private double pendingSpeedboatBowImpactSpeed;
    private int weaponControllerId = -1;
    private boolean weaponFireInput;
    private int seekControllerId = -1;
    private boolean seekInput;
    private int pendingFlareBurstTicks = -1;
    private double wheelSteering;
    private double enginePower;
    private double lastTickSpeed;
    private double lastTickHorizontalSpeed;
    private double lastTickVerticalSpeed;
    private String lastVehicleWarningSoundKey = "";
    private int lastVehicleWarningSoundTick = Integer.MIN_VALUE;
    private int boatWaterborneTicks;
    private float desiredTurretYaw;
    private float desiredTurretPitch;
    private boolean hasTurretTarget;
    private double rudder;
    private double swVelocity;
    private float turretYawO;
    private float turretPitchO;
    /** Local visual rotor angle (not entity-data). Advanced every tick from synced propeller speed. */
    private float propellerRot;
    private float propellerRotO;
    private float rollO;
    private final float[] swMotionAnimation = new float[8];
    private double swRudderO;
    private int holdTick;
    private int holdPowerTick;
    private boolean engineStart;
    private boolean engineStartOver;
    /** Client: after unmanned coast, remount must adopt residual rotor once before predicting. */
    private boolean clientHeliResidualResync;
    /** Client-only SW-style smoothing for remote vehicle state packets. */
    private int remoteVehicleNetworkLerpSteps;
    private boolean remoteVehicleNetworkHasTarget;
    private double remoteVehicleNetworkLerpX;
    private double remoteVehicleNetworkLerpY;
    private double remoteVehicleNetworkLerpZ;
    private float remoteVehicleNetworkLerpYRot;
    private float remoteVehicleNetworkLerpXRot;
    private Vec3 preExplosionKnockbackVelocity;
    private int preExplosionKnockbackTick = -1;
    private float destroyRot;
    private int dismountLerpSuppressionTicks;
    private UUID recentDismountSyncPlayerId;
    private int recentDismountSyncTicks;
    private UUID lastDamageAttacker;
    private boolean crashDamage;
    private boolean destroying;
    private float leftWheelHealth = PART_MAX_HEALTH;
    private float rightWheelHealth = PART_MAX_HEALTH;
    private float engineHealth = PART_MAX_HEALTH;
    private float subEngineHealth = PART_MAX_HEALTH;
    private float turretHealth = PART_MAX_HEALTH;

    private record BlockCollisionBounds(double centerX, double minY, double maxY, double centerZ, double halfWidth, double halfLength) {}

    private record LocalBounds(double minX, double maxX, double minY, double maxY, double minZ, double maxZ) {}

    private record ObbCollisionCorrection(Vec3 movement, double depth) {}

    private record AiWeaponControl(int entityId, boolean fire, boolean seek) {}

    public VehicleEntity(EntityType<? extends VehicleEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    public CompoundTag getPersistentData() {
        return this.persistentData;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(
                GECKO_CONTROLLER,
                0,
                state -> {
                    state.setAndContinue(RawAnimation.begin().thenLoop(this.idleAnimationName()));
                    return PlayState.CONTINUE;
                }
        ));
    }

    private boolean usesSwVehicleGeometry() {
        return switch (this.vehicleDataId().getPath()) {
            case "speedboat", "bmp2", "lav150", "ah6", "mi28" -> true;
            default -> false;
        };
    }

    @Override
    protected AABB makeBoundingBox(Vec3 position) {
        if (this.usesSwVehicleGeometry()) {
            return super.makeBoundingBox(position);
        }
        BlockCollisionBounds bounds = this.blockCollisionBounds();
        if (bounds != null) {
            double yaw = Math.toRadians(this.getYRot());
            double absSin = Math.abs(Math.sin(yaw));
            double absCos = Math.abs(Math.cos(yaw));
            double extentX = bounds.halfWidth() * absCos + bounds.halfLength() * absSin;
            double extentZ = bounds.halfWidth() * absSin + bounds.halfLength() * absCos;
            Vec3 offset = this.rotateLocalOffset(bounds.centerX(), 0.0D, bounds.centerZ(), 1.0F);
            double centerX = position.x + offset.x;
            double centerZ = position.z + offset.z;
            return new AABB(centerX - extentX, position.y + bounds.minY(), centerZ - extentZ, centerX + extentX, position.y + bounds.maxY(), centerZ + extentZ);
        }
        double scale = this.collisionLengthScale();
        double offsetZ = this.collisionCenterOffsetZ();
        if (Math.abs(scale - 1.0D) < 1.0E-6D && Math.abs(offsetZ) < 1.0E-6D) {
            return super.makeBoundingBox(position);
        }
        var dimensions = super.getDimensions(this.getPose());
        double halfWidth = dimensions.width() * 0.5D;
        double halfLength = halfWidth * scale;
        double yaw = Math.toRadians(this.getYRot());
        double absSin = Math.abs(Math.sin(yaw));
        double absCos = Math.abs(Math.cos(yaw));
        double extentX = halfWidth * absCos + halfLength * absSin;
        double extentZ = halfWidth * absSin + halfLength * absCos;
        Vec3 offset = this.rotateLocalOffset(0.0D, 0.0D, offsetZ, 1.0F);
        double centerX = position.x + offset.x;
        double centerZ = position.z + offset.z;
        return new AABB(centerX - extentX, position.y, centerZ - extentZ, centerX + extentX, position.y + dimensions.height(), centerZ + extentZ);
    }

    @Override
    public void refreshDimensions() {
        super.refreshDimensions();
        this.updateVehicleBoundingBox();
    }

    private void updateVehicleBoundingBox() {
        this.setBoundingBox(this.makeBoundingBox(this.position()));
    }

    private boolean setVehicleYawIfUnblocked(float yaw) {
        if (!this.usesObbBlockCollisionBounds()) {
            this.setYRot(yaw);
            this.updateVehicleBoundingBox();
            return true;
        }
        float previousYaw = this.getYRot();
        AABB previousBox = this.getBoundingBox();
        boolean wasBlocked = this.intersectsBlockCollision(previousBox);
        this.setYRot(yaw);
        this.updateVehicleBoundingBox();
        if (!wasBlocked && this.intersectsBlockCollision(this.getBoundingBox())) {
            this.setYRot(previousYaw);
            this.setBoundingBox(previousBox);
            return false;
        }
        return true;
    }

    public float turnAiVehicleYawToward(float desiredYaw, float maxStep) {
        float yawDiff = Mth.wrapDegrees(desiredYaw - this.getYRot());
        if (Math.abs(yawDiff) < 0.001F) {
            return 0.0F;
        }
        float step = MthCompat.clamp(yawDiff, -Math.abs(maxStep), Math.abs(maxStep));
        if (this.setVehicleYawIfUnblocked(this.getYRot() + step)) {
            return Mth.wrapDegrees(desiredYaw - this.getYRot());
        }
        return yawDiff;
    }

    private float collisionLengthScale() {
        if (this.isSpeedboatVehicle()) {
            return SPEEDBOAT_COLLISION_LENGTH_SCALE;
        }
        return OTHER_VEHICLE_COLLISION_LENGTH_SCALE;
    }

    @Nullable
    private BlockCollisionBounds blockCollisionBounds() {
        if (!this.usesObbBlockCollisionBounds()) {
            return null;
        }
        var boxes = this.vehicleData().defaults().obb().boxes();
        if (boxes.isEmpty()) {
            return null;
        }
        double minX = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY;
        double maxZ = Double.NEGATIVE_INFINITY;
        for (OBBInfo.Box box : boxes) {
            minX = Math.min(minX, box.x() - box.halfWidth());
            maxX = Math.max(maxX, box.x() + box.halfWidth());
            minY = Math.min(minY, box.y() - box.halfHeight());
            maxY = Math.max(maxY, box.y() + box.halfHeight());
            minZ = Math.min(minZ, box.z() - box.halfDepth());
            maxZ = Math.max(maxZ, box.z() + box.halfDepth());
        }
        return new BlockCollisionBounds(
                (minX + maxX) * 0.5D,
                minY,
                maxY,
                (minZ + maxZ) * 0.5D,
                Math.max((maxX - minX) * 0.5D, this.getBbWidth() * 0.5D),
                Math.max((maxZ - minZ) * 0.5D, this.getBbWidth() * 0.5D)
        );
    }

    private boolean usesObbBlockCollisionBounds() {
        return !OBBInfo.DEFAULT.equals(this.vehicleData().defaults().obb());
    }

    private boolean usesCustomObbEntityCollision() {
        return switch (this.vehicleDataId().getPath()) {
            case "lav150", "bmp2", "speedboat", "ah6", "mi28", "truck" -> true;
            default -> false;
        };
    }

    private String idleAnimationName() {
        String path = this.vehicleDataId().getPath();
        return VEHICLE_IDLE_ANIMATIONS.getOrDefault(path, "idle");
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geckoCache;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_VEHICLE_ID, DefaultVehicleData.TEST_WHEEL.id().toString());
        builder.define(DATA_LEFT_WHEEL_HEALTH, PART_MAX_HEALTH);
        builder.define(DATA_RIGHT_WHEEL_HEALTH, PART_MAX_HEALTH);
        builder.define(DATA_ENGINE_HEALTH, PART_MAX_HEALTH);
        builder.define(DATA_SUB_ENGINE_HEALTH, PART_MAX_HEALTH);
        builder.define(DATA_TURRET_HEALTH, PART_MAX_HEALTH);
        builder.define(DATA_AIMING_SEATS, 0);
        builder.define(DATA_HOVER_MODE, false);
        builder.define(DATA_HEALTH, DefaultVehicleData.TEST_WHEEL.maxHealth());
        builder.define(DATA_ENERGY, DefaultVehicleData.TEST_WHEEL.maxEnergy());
        builder.define(DATA_RIFLE_AMMO, 0);
        builder.define(DATA_SELECTED_WEAPON, 0);
        builder.define(DATA_SELECTED_WEAPONS_BY_SEAT, "");
        builder.define(DATA_WEAPON_AMMO_BY_SLOT, "");
        builder.define(DATA_WEAPON_RESERVE_AMMO_BY_SLOT, "");
        builder.define(DATA_SELECTED_WEAPON_AMMO, 0);
        builder.define(DATA_SELECTED_WEAPON_RESERVE_AMMO, 0);
        builder.define(DATA_SELECTED_WEAPON_RELOADING, false);
        builder.define(DATA_SELECTED_WEAPON_RELOAD_TICKS, 0);
        builder.define(DATA_RELOADING_WEAPON, -1);
        builder.define(DATA_FLARE_AMMO, 0);
        builder.define(DATA_DECOY_COOLDOWN, 0);
        builder.define(DATA_MISSILE_LOCKED, false);
        builder.define(DATA_MISSILE_LOCK_TARGET, -1);
        builder.define(DATA_MISSILE_SEEK_TICKS, 0);
        builder.define(DATA_WARNING_MESSAGE, "");
        builder.define(DATA_WARNING_UNTIL_TICK, 0);
        builder.define(DATA_LEFT_WHEEL_DAMAGED, false);
        builder.define(DATA_RIGHT_WHEEL_DAMAGED, false);
        builder.define(DATA_ENGINE_DAMAGED, false);
        builder.define(DATA_SUB_ENGINE_DAMAGED, false);
        builder.define(DATA_TURRET_DAMAGED, false);
        builder.define(DATA_TURRET_YAW, 0.0F);
        builder.define(DATA_TURRET_PITCH, 0.0F);
        builder.define(DATA_PROPELLER_ROT, 0.0F);
        builder.define(DATA_PROPELLER_SPEED, 0.0F);
        builder.define(DATA_ROLL, 0.0F);
        builder.define(DATA_WEAPON_FIRING, false);
        builder.define(DATA_ACTIVE_FIRE_WEAPON, -1);
    }

    public VehicleData vehicleData() {
        return VehicleDataManager.get(Identifier.parse(this.entityData.get(DATA_VEHICLE_ID)));
    }

    public Identifier vehicleDataId() {
        return this.vehicleData().id();
    }

    protected void setVehicleData(Identifier id) {
        VehicleData data = VehicleDataManager.get(id);
        this.entityData.set(DATA_VEHICLE_ID, data.id().toString());
        this.entityData.set(DATA_HEALTH, data.defaults().maxHealth());
        this.entityData.set(DATA_ENERGY, data.defaults().maxEnergy());
        this.refreshDimensions();
    }

    public float vehicleHealth() {
        return this.entityData.get(DATA_HEALTH);
    }

    public float maxVehicleHealth() {
        return this.vehicleData().defaults().maxHealth();
    }

    public boolean repairWithTool(float hullAmount, float partAmount) {
        return this.repairWithTool(null, hullAmount, partAmount);
    }

    public boolean repairWithTool(@Nullable Player actor, float hullAmount, float partAmount) {
        if (this.level().isClientSide() || this.isRemoved() || hullAmount < 0.0F || partAmount < 0.0F
                || !Float.isFinite(hullAmount) || !Float.isFinite(partAmount) || (hullAmount == 0.0F && partAmount == 0.0F)) {
            return false;
        }
        boolean hullRepaired = hullAmount > 0.0F && this.vehicleHealth() < this.maxVehicleHealth();
        if (hullRepaired) {
            this.entityData.set(DATA_HEALTH, Math.min(this.maxVehicleHealth(), this.vehicleHealth() + hullAmount));
        }
        boolean partsRepaired = partAmount > 0.0F && this.repairParts(partAmount, true);
        boolean repaired = hullRepaired || partsRepaired;
        if (hullRepaired) {
            GameplayActions.action(actor, "vehicle_hull_repair", this.vehicleDataId());
        }
        if (partsRepaired) {
            GameplayActions.action(actor, "vehicle_component_repair", this.vehicleDataId());
        }
        if (repaired) {
            this.repairCooldown = 0;
            this.resetRecoveredLowHealthState();
            this.syncVelocity = true;
        }
        return repaired;
    }

    public boolean hurtWithRepairTool(DamageSource source, float amount) {
        return this.hurtVehicleIgnoringArmor(source, amount);
    }

    public int vehicleEnergy() {
        return this.entityData.get(DATA_ENERGY);
    }

    public int maxVehicleEnergy() {
        return this.vehicleData().defaults().maxEnergy();
    }

    public boolean consumeEnergy(int amount) {
        if (amount <= 0) {
            return true;
        }
        int current = this.vehicleEnergy();
        if (current < amount) {
            return false;
        }
        this.entityData.set(DATA_ENERGY, current - amount);
        return true;
    }

    public boolean addEnergy(int amount) {
        if (amount <= 0 || this.maxVehicleEnergy() <= 0) {
            return false;
        }
        int current = this.vehicleEnergy();
        if (current >= this.maxVehicleEnergy()) {
            return false;
        }
        this.entityData.set(DATA_ENERGY, Math.min(this.maxVehicleEnergy(), current + amount));
        return true;
    }

    public void setAiVehicleInput(VehicleInput input) {
        if (!this.level().isClientSide()) {
            this.input = input == null ? VehicleInput.EMPTY : input;
        }
    }

    public void setAiWeaponControl(LivingEntity controller, boolean fire, boolean seek) {
        if (this.level().isClientSide()) {
            return;
        }
        if (controller != null && controller.getVehicle() == this) {
            this.weaponControllerId = controller.getId();
            this.seekControllerId = controller.getId();
            this.weaponFireInput = fire;
            this.seekInput = seek;
        } else {
            this.weaponControllerId = -1;
            this.seekControllerId = -1;
            this.weaponFireInput = false;
            this.seekInput = false;
            this.aiWeaponControlBySeat.clear();
            this.entityData.set(DATA_WEAPON_FIRING, false);
        }
    }

    public void setAiWeaponControlForSeat(int seatIndex, LivingEntity controller, boolean fire, boolean seek) {
        if (this.level().isClientSide()) {
            return;
        }
        if (controller != null && controller.getVehicle() == this && this.getSeatIndex(controller) == seatIndex) {
            this.aiWeaponControlBySeat.put(seatIndex, new AiWeaponControl(controller.getId(), fire, seek));
        } else {
            this.aiWeaponControlBySeat.remove(seatIndex);
        }
    }

    public void setAiTurretAim(float yaw, float pitch) {
        if (this.level().isClientSide()) {
            return;
        }
        if (this.usesSwControls()) {
            var turret = this.vehicleData().defaults().turret();
            this.desiredTurretYaw = Mth.wrapDegrees(yaw);
            this.desiredTurretPitch = MthCompat.clamp(pitch, -turret.maxPitch(), -turret.minPitch());
            this.hasTurretTarget = turret.enabled();
            return;
        }
        this.entityData.set(DATA_TURRET_YAW, Mth.wrapDegrees(yaw));
        this.entityData.set(DATA_TURRET_PITCH, pitch);
    }

    public boolean selectAiWeaponForSeat(int seatIndex, int slot) {
        if (this.level().isClientSide() || !this.hasVehicleWeapons()) {
            return false;
        }
        var weapons = this.vehicleData().defaults().weapons();
        if (seatIndex < 0 || slot < 0 || slot >= weapons.size() || !weapons.get(slot).usableBySeat(seatIndex)) {
            return false;
        }
        if (slot == this.selectedVehicleWeaponIndexForSeat(seatIndex)) {
            this.entityData.set(DATA_SELECTED_WEAPON, slot);
            this.syncSelectedWeaponAmmoState();
            return true;
        }
        this.cancelWeaponReload();
        this.entityData.set(DATA_SELECTED_WEAPON, slot);
        this.setSelectedWeaponSlotForSeat(seatIndex, slot);
        this.syncSelectedWeaponAmmoState();
        return true;
    }

    public void addAmmoForAi(Identifier ammoId, int count) {
        if (this.level().isClientSide() || count <= 0) {
            return;
        }
        Item ammo = this.resolveAmmoItem(ammoId);
        if (ammo == null) {
            return;
        }
        int remaining = count;
        while (remaining > 0) {
            int toInsert = Math.min(remaining, ammo.getDefaultMaxStackSize());
            ItemStack stack = new ItemStack(ammo, toInsert);
            ItemStack leftover = this.inventory.addItem(stack);
            remaining -= toInsert - leftover.getCount();
            if (!leftover.isEmpty()) {
                break;
            }
        }
        this.inventory.setChanged();
        this.syncSelectedWeaponAmmoState();
    }

    public void reloadAiVehicleWeapons() {
        if (this.level().isClientSide() || !this.hasVehicleWeapons()) {
            return;
        }
        var weapons = this.vehicleData().defaults().weapons();
        for (int slot = 0; slot < weapons.size(); slot++) {
            if (!this.usesSharedVehicleReloadSystem(slot)) {
                continue;
            }
            VehicleWeaponInfo weapon = weapons.get(slot);
            GunStats stats = VehicleWeaponStats.get(weapon.weaponId());
            int magazineSize = stats == null ? 0 : Math.max(0, stats.magazineSize());
            int loaded = this.weaponLoadedAmmo(slot);
            int reserve = this.countAmmo(weapon.ammoId());
            int transfer = Math.min(Math.max(0, magazineSize - loaded), reserve);
            if (transfer > 0 && this.consumeAmmo(weapon.ammoId(), transfer)) {
                this.setWeaponLoadedAmmo(slot, loaded + transfer);
            }
        }
        this.syncSelectedWeaponAmmoState();
    }

    public Vec3 aiWeaponMuzzlePosition(int weaponSlot) {
        var weapons = this.vehicleData().defaults().weapons();
        if (weaponSlot < 0 || weaponSlot >= weapons.size()) {
            return this.position().add(0.0D, 1.0D, 0.0D);
        }
        VehicleWeaponInfo weapon = weapons.get(weaponSlot);
        if (this.usesSwControls()) return this.weaponMuzzlePosition(weapon, this.getViewVector(1), 1.25D, 0.95D);
        Vec3 articulatedMuzzle = this.articulatedWeaponMuzzlePosition(weapon);
        if (articulatedMuzzle != null) {
            return articulatedMuzzle;
        }
        return this.weaponMuzzlePosition(weapon, this.horizontalDirection(this.getYRot()), 1.25D, 0.95D);
    }

    public Vec3 vehicleHudShootDirection(Entity shooter, float partialTick) {
        if (this.usesSwControls()) {
            VehicleWeaponInfo weapon = this.selectedWeapon(shooter);
            if (weapon != null) {
                if (weapon.hudDirectionVector() != null) return this.swTransformDirection(weapon.hudTransform(), weapon.hudDirectionVector(), partialTick);
                if ("default".equalsIgnoreCase(weapon.hudDirection())) {
                    return "default".equalsIgnoreCase(weapon.viewDirection()) ? this.getViewVector(partialTick) : this.swDirection(weapon.viewDirection(), shooter, partialTick);
                }
                return this.swDirection(weapon.hudDirection(), shooter, partialTick);
            }
        }
        if (!(shooter instanceof LivingEntity living) || shooter.getVehicle() != this) {
            return shooter.getLookAngle();
        }
        VehicleWeaponInfo weapon = this.selectedWeapon(shooter);
        if (weapon == null || !this.canUseSelectedWeapon(living, weapon)) {
            return shooter.getLookAngle();
        }
        Vec3 articulated = this.articulatedWeaponAimDirection(living);
        if (articulated != null) {
            return articulated;
        }
        if (this.isAh6Vehicle() && "vehicle_70mm_rocket".equals(weapon.weaponId().getPath())) {
            return this.rotateLocalDirectionWithPose(0.0D, 0.018D, 1.0D, partialTick).normalize();
        }
        return Vec3.directionFromRotation(this.weaponPitch(living), living.getYRot()).normalize();
    }

    public Vec3 vehicleHudShootPos(Entity shooter, float partialTick) {
        if (this.usesSwControls()) {
            VehicleWeaponInfo weapon = this.selectedWeapon(shooter);
            if (weapon != null) {
                Vec3 local = weapon.hudPosition();
                if (local == null && weapon.hasMuzzle()) local = new Vec3(weapon.muzzleX(), weapon.muzzleY(), weapon.muzzleZ());
                if (local != null) return this.swPosition(weapon.hudTransform(), local, partialTick);
            }
        }
        if (!(shooter instanceof LivingEntity living) || shooter.getVehicle() != this) {
            return shooter.getEyePosition(partialTick);
        }
        VehicleWeaponInfo weapon = this.selectedWeapon(shooter);
        if (weapon == null || !this.canUseSelectedWeapon(living, weapon)) {
            return shooter.getEyePosition(partialTick);
        }
        String weaponPath = weapon.weaponId().getPath();
        Vec3 localHudPos = null;
        if (this.isAh6Vehicle()) {
            localHudPos = new Vec3(0.0D, 0.62D, 0.8D);
        } else if (this.isMi28Vehicle()) {
            if ("vehicle_80mm_rocket".equals(weaponPath)) {
                localHudPos = new Vec3(0.0D, 0.62D, 0.8D);
            } else if ("vehicle_9m120_driver_missile".equals(weaponPath)) {
                localHudPos = new Vec3(0.0D, 3.5625D, 2.25D);
            } else if (weapon.guided()) {
                localHudPos = new Vec3(0.0D, 1.0625D, 5.625D);
            }
        }
        if (localHudPos != null) {
            return this.interpolatedVehiclePosition(partialTick).add(this.rotateLocalOffset(localHudPos.x, localHudPos.y, localHudPos.z, partialTick));
        }
        return this.weaponMuzzlePosition(weapon, this.vehicleHudShootDirection(shooter, partialTick), 1.25D, 0.95D);
    }
    public int vehicleRifleAmmo() {
        return this.entityData.get(DATA_RIFLE_AMMO);
    }

    public int selectedVehicleWeaponAmmo() {
        return this.hasVehicleWeapons() ? this.entityData.get(DATA_SELECTED_WEAPON_AMMO) : 0;
    }

    public int selectedVehicleWeaponAmmo(Entity passenger) {
        int slot = this.selectedVehicleWeaponIndex(passenger);
        return slot < 0 ? 0 : this.weaponAmmoFromSyncedData(slot);
    }

    public int selectedVehicleWeaponReserveAmmo() {
        return this.hasVehicleWeapons() ? this.entityData.get(DATA_SELECTED_WEAPON_RESERVE_AMMO) : 0;
    }

    public int selectedVehicleWeaponReserveAmmo(Entity passenger) {
        int slot = this.selectedVehicleWeaponIndex(passenger);
        return slot < 0 ? 0 : this.weaponReserveAmmoFromSyncedData(slot);
    }

    public boolean selectedVehicleWeaponReloading() {
        return this.hasVehicleWeapons() && this.entityData.get(DATA_SELECTED_WEAPON_RELOADING);
    }

    public boolean selectedVehicleWeaponReloading(Entity passenger) {
        int slot = this.selectedVehicleWeaponIndex(passenger);
        return slot >= 0 && this.entityData.get(DATA_RELOADING_WEAPON) == slot;
    }

    public int selectedVehicleWeaponReloadTicks() {
        return this.hasVehicleWeapons() ? this.entityData.get(DATA_SELECTED_WEAPON_RELOAD_TICKS) : 0;
    }

    public int selectedVehicleWeaponReloadTicks(Entity passenger) {
        return this.selectedVehicleWeaponReloading(passenger) ? this.entityData.get(DATA_SELECTED_WEAPON_RELOAD_TICKS) : 0;
    }

    public int vehicleFlareAmmo() {
        if (this.hasBuiltInDecoy()) {
            return this.decoyCooldown == 0 ? 1 : 0;
        }
        return this.entityData.get(DATA_FLARE_AMMO);
    }

    public int vehicleDecoyCooldown() {
        return this.entityData.get(DATA_DECOY_COOLDOWN);
    }

    @Nullable
    public Identifier selectedVehicleWeaponId() {
        VehicleWeaponInfo weapon = this.selectedWeapon();
        return weapon == null ? null : weapon.weaponId();
    }

    @Nullable
    public Identifier selectedVehicleWeaponId(Entity passenger) {
        VehicleWeaponInfo weapon = this.selectedWeapon(passenger);
        return weapon == null ? null : weapon.weaponId();
    }

    public int selectedVehicleWeaponIndex() {
        var weapons = this.vehicleData().defaults().weapons();
        if (!this.hasVehicleWeapons() || weapons.isEmpty()) {
            return -1;
        }
        return MthCompat.clamp(this.entityData.get(DATA_SELECTED_WEAPON), 0, weapons.size() - 1);
    }

    public int selectedVehicleWeaponIndex(Entity passenger) {
        int fallbackIndex = this.getPassengers().indexOf(passenger);
        if (fallbackIndex < 0) {
            return this.selectedVehicleWeaponIndex();
        }
        return this.selectedVehicleWeaponIndexForSeat(this.seatIndexForPassenger(passenger, fallbackIndex));
    }

    public boolean isSelectedVehicleWeaponGuided() {
        VehicleWeaponInfo weapon = this.selectedWeapon();
        return weapon != null && weapon.guided();
    }

    public boolean isSelectedVehicleWeaponGuided(Entity passenger) {
        VehicleWeaponInfo weapon = this.selectedWeapon(passenger);
        return weapon != null && weapon.guided();
    }

    public boolean isSelectedVehicleWeaponLockOn() {
        VehicleWeaponInfo weapon = this.selectedWeapon();
        return weapon != null && weapon.guided() && VehicleMissileProfile.get(weapon.weaponId()).usesLockOn();
    }

    public boolean isSelectedVehicleWeaponLockOn(Entity passenger) {
        VehicleWeaponInfo weapon = this.selectedWeapon(passenger);
        return weapon != null && weapon.guided() && VehicleMissileProfile.get(weapon.weaponId()).usesLockOn();
    }

    public boolean canPassengerUseVehicleWeapon(Entity passenger, int weaponIndex) {
        var weapons = this.vehicleData().defaults().weapons();
        if (!this.hasVehicleWeapons() || weaponIndex < 0 || weaponIndex >= weapons.size()) {
            return false;
        }
        int fallbackIndex = this.getPassengers().indexOf(passenger);
        return fallbackIndex >= 0 && weapons.get(weaponIndex).usableBySeat(this.seatIndexForPassenger(passenger, fallbackIndex));
    }

    public boolean canPassengerUseSelectedVehicleWeapon(Entity passenger) {
        return this.canPassengerUseVehicleWeapon(passenger, this.selectedVehicleWeaponIndex(passenger));
    }

    public int vehicleWeaponIndexForDisplaySlot(Entity passenger, int displaySlot) {
        if (displaySlot < 0) {
            return -1;
        }
        int usableSlot = 0;
        var weapons = this.vehicleData().defaults().weapons();
        for (int index = 0; index < weapons.size(); index++) {
            if (this.canPassengerUseVehicleWeapon(passenger, index)) {
                if (usableSlot == displaySlot) {
                    return index;
                }
                usableSlot++;
            }
        }
        return -1;
    }

    public boolean hasMissileLock() {
        return this.entityData.get(DATA_MISSILE_LOCKED);
    }

    public int missileLockTargetId() {
        return this.entityData.get(DATA_MISSILE_LOCK_TARGET);
    }

    public int missileSeekTicks() {
        return this.entityData.get(DATA_MISSILE_SEEK_TICKS);
    }

    public int missileSeekTime() {
        SeekInfo seek = this.vehicleData().defaults().seek();
        return seek.time() > 0 ? seek.time() : DEFAULT_SEEK_TIME_TICKS;
    }

    public double missileSeekRange() {
        return this.seekRange();
    }

    public double missileSeekMinDot() {
        return this.seekMinDot();
    }

    public boolean isValidMissileSeekCandidate(LivingEntity shooter, Entity candidate, VehicleMissileProfile profile) {
        if (shooter == null || candidate == null || !candidate.isAlive() || candidate == this || candidate == shooter) {
            return false;
        }
        if (candidate instanceof VehicleDecoyEntity decoy) {
            if (decoy.isSmokeDecoy()) {
                return false;
            }
        } else if (!profile.canLock(candidate, shooter, this)) {
            return false;
        }
        Vec3 eye = shooter.getEyePosition();
        Vec3 direction = shooter.getViewVector(1.0F).normalize();
        if (direction.lengthSqr() < 1.0E-4D) {
            return false;
        }
        Vec3 targetCenter = candidate instanceof LivingEntity living
                ? living.getEyePosition()
                : candidate.position().add(0.0D, candidate.getBbHeight() * 0.5D, 0.0D);
        Vec3 toTarget = targetCenter.subtract(eye);
        double distance = toTarget.length();
        double range = this.seekRange();
        if (distance <= 0.0D || distance > range) {
            return false;
        }
        if (toTarget.normalize().dot(direction) < this.seekMinDot()) {
            return false;
        }
        return this.canSeeMissileTarget(eye, targetCenter, candidate);
    }

    public String activeWarningMessageKey() {
        String key = this.entityData.get(DATA_WARNING_MESSAGE);
        if (key.isEmpty() || this.tickCount > this.entityData.get(DATA_WARNING_UNTIL_TICK)) {
            return "";
        }
        return key;
    }

    public boolean isLeftWheelDamaged() {
        return this.entityData.get(DATA_LEFT_WHEEL_DAMAGED);
    }

    public boolean isRightWheelDamaged() {
        return this.entityData.get(DATA_RIGHT_WHEEL_DAMAGED);
    }

    public boolean isEngineDamaged() {
        return this.entityData.get(DATA_ENGINE_DAMAGED);
    }

    public boolean isSubEngineDamaged() {
        return this.entityData.get(DATA_SUB_ENGINE_DAMAGED);
    }

    public boolean isTurretDamaged() {
        return this.entityData.get(DATA_TURRET_DAMAGED);
    }

    public float turretYaw() {
        return this.entityData.get(DATA_TURRET_YAW);
    }

    public float turretPitch() {
        return this.entityData.get(DATA_TURRET_PITCH);
    }

    public float turretYaw(float partialTick) {
        return Mth.rotLerp(partialTick, this.turretYawO, this.turretYaw());
    }

    public float turretPitch(float partialTick) {
        return Mth.lerp(partialTick, this.turretPitchO, this.turretPitch());
    }

    public float propellerRot() {
        return this.propellerRot;
    }

    public float propellerRot(float partialTick) {
        return Mth.lerp(partialTick, this.propellerRotO, this.propellerRot);
    }

    public float propellerSpeed() {
        return this.entityData.get(DATA_PROPELLER_SPEED);
    }

    public void primeAiHelicopterSpawnHover() {
        if (this.vehicleData().defaults().vehicleType() != VehicleType.HELICOPTER) {
            return;
        }
        this.engineStart = true;
        this.engineStartOver = true;
        double hover = this.usesSwControls() ? 0.06D / this.vehicleData().defaults().engine().liftSpeed() : AI_HELICOPTER_SPAWN_ENGINE_POWER;
        this.enginePower = Math.max(this.enginePower, hover);
        this.entityData.set(DATA_PROPELLER_SPEED, Math.max(this.propellerSpeed(), this.usesSwControls() ? (float) hover : AI_HELICOPTER_SPAWN_ROTOR_SPEED));
        Vec3 motion = this.getDeltaMovement();
        this.setDeltaMovement(motion.x, Math.max(motion.y, AI_HELICOPTER_SPAWN_UPWARD_SPEED), motion.z);
        this.syncVelocity = true;
        this.needsSync = true;
    }

    public float roll() {
        return this.entityData.get(DATA_ROLL);
    }

    public float roll(float partialTick) {
        return Mth.rotLerp(partialTick, this.rollO, this.roll());
    }

    public boolean isWeaponFiring() {
        return this.entityData.get(DATA_WEAPON_FIRING);
    }

    @Nullable
    public SoundEvent activeVehicleFireSound() {
        VehicleWeaponInfo weapon = this.activeFireWeapon();
        if (weapon == null) {
            return null;
        }
        GunStats stats = VehicleWeaponStats.get(weapon.weaponId());
        return stats == null ? null : VehicleSoundHelper.fireSound(this, weapon, stats);
    }

    @Nullable
    public SoundEvent activeVehicleFireSound(Entity passenger) {
        VehicleWeaponInfo weapon = this.selectedWeapon(passenger);
        Identifier weaponId = weapon == null ? null : weapon.weaponId();
        if (weapon == null || weaponId == null) {
            return null;
        }
        GunStats stats = VehicleWeaponStats.get(weaponId);
        return stats == null ? null : VehicleSoundHelper.fireSound(this, weapon, stats);
    }

    @Nullable
    private VehicleWeaponInfo activeFireWeapon() {
        var weapons = this.vehicleData().defaults().weapons();
        int activeSlot = this.entityData.get(DATA_ACTIVE_FIRE_WEAPON);
        if (activeSlot >= 0 && activeSlot < weapons.size()) {
            return weapons.get(activeSlot);
        }
        return null;
    }

    private void setRoll(float roll) {
        this.entityData.set(DATA_ROLL, Mth.wrapDegrees(roll));
    }

    public boolean hasBuiltInDecoy() {
        return this.vehicleData().defaults().hasDecoy();
    }

    @Override
    public float maxUpStep() {
        return this.vehicleData().defaults().upStep();
    }

    public boolean isFreeLookInputDown() {
        return this.vehicleData().defaults().allowFreeCam() && this.input.freeLook();
    }

    public SimpleContainer vehicleInventory() {
        return this.inventory;
    }

    public boolean hasVehicleWeapons() {
        return !this.isTruckVehicle() && !this.vehicleData().defaults().weapons().isEmpty();
    }

    public boolean isTruckVehicle() {
        return "truck".equals(this.vehicleDataId().getPath());
    }

    public boolean isSpeedboatVehicle() {
        return "speedboat".equals(this.vehicleDataId().getPath());
    }

    public boolean isAh6Vehicle() {
        return "ah6".equals(this.vehicleDataId().getPath());
    }

    public boolean isMi28Vehicle() {
        return "mi28".equals(this.vehicleDataId().getPath());
    }

    public double collisionCenterOffsetZ() {
        if (this.isSpeedboatVehicle()) {
            return SPEEDBOAT_COLLISION_FORWARD_SHIFT;
        }
        return 0.0D;
    }

    public boolean hasFocusedDriverSightHud() {
        if (!this.hasVehicleWeapons()) {
            return false;
        }
        var seats = this.vehicleData().defaults().seats();
        if (seats.isEmpty()) {
            return false;
        }
        SeatInfo seat = seats.getFirst();
        return seat.driver() && this.usesArticulatedSeatTransform(seat);
    }

    public boolean hasFocusedSightHud(Entity passenger) {
        if (!(passenger instanceof LivingEntity living) || passenger.getVehicle() != this || !this.hasVehicleWeapons()) {
            return false;
        }
        int fallbackIndex = this.getPassengers().indexOf(passenger);
        if (fallbackIndex < 0) {
            return false;
        }
        int seatIndex = this.seatIndexForPassenger(passenger, fallbackIndex);
        SeatInfo seat = this.seatForPassenger(seatIndex);
        if (!this.hasWeaponUsableBySeat(seatIndex)) {
            return false;
        }
        return this.usesArticulatedSeatTransform(seat)
                || this.vehicleData().defaults().vehicleType() == VehicleType.HELICOPTER;
    }

    public boolean guidedWeaponsUseArticulatedTurret() {
        return this.vehicleData().defaults().turret().guidedUsesTurret();
    }

    public boolean hasDrivingInput() {
        return !this.level().isClientSide() && this.getControllingPassenger() instanceof Player
                && (this.input.forwardAxis() != 0 || this.input.strafeAxis() != 0 || this.input.verticalAxis() != 0);
    }

    public void processInput(ServerPlayer player, VehicleInput input) {
        if (player.getVehicle() != this) {
            return;
        }
        int previousWeapon = this.selectedVehicleWeaponIndex(player);
        if (this.hasVehicleWeapons()) {
            if (input.switchWeapon() && this.selectWeaponFor(player, 1)) {
                this.weaponControllerId = player.getId();
            }
            if (input.previousWeapon() && this.selectWeaponFor(player, -1)) {
                this.weaponControllerId = player.getId();
            }
            if (input.weaponSlot() >= 0 && input.weaponSlot() < this.vehicleData().defaults().weapons().size() && this.selectWeaponSlot(player, input.weaponSlot())) {
                this.weaponControllerId = player.getId();
            }
        }
        this.selectFallbackWeaponFor(player, input);
        if (this.selectedVehicleWeaponIndex(player) != previousWeapon) {
            GameplayActions.action(player, "weapon_change", this.vehicleDataId());
        }
        VehicleWeaponInfo selectedWeapon = this.selectedWeapon(player);
        boolean canUseSelectedWeapon = selectedWeapon != null && this.canUseSelectedWeapon(player, selectedWeapon);
        int aimSeat = this.getSeatIndex(player);
        if (aimSeat >= 0 && aimSeat < 31) {
            int mask = this.entityData.get(DATA_AIMING_SEATS);
            mask = input.aiming() && canUseSelectedWeapon ? mask | (1 << aimSeat) : mask & ~(1 << aimSeat);
            this.entityData.set(DATA_AIMING_SEATS, mask);
        }
        if (selectedWeapon != null && !this.isFreeLookInput(input) && canUseSelectedWeapon) {
            this.updateTurretTarget(player);
        }
        if (input.reload() && canUseSelectedWeapon) {
            this.startWeaponReload(player);
        }
        if (input.deployDecoy() && (!this.usesSwControls() || player == this.getControllingPassenger())) {
            this.tryDeployDecoy(player);
        }
        if (canUseSelectedWeapon && input.seekTarget()) {
            this.seekControllerId = player.getId();
            this.seekInput = true;
        } else if (this.seekControllerId == player.getId()) {
            this.seekInput = false;
        }
        if (canUseSelectedWeapon && input.fire()) {
            this.weaponControllerId = player.getId();
            this.weaponFireInput = true;
        } else if (this.weaponControllerId == player.getId()) {
            this.weaponFireInput = false;
        }
        if (player == this.getControllingPassenger()) {
            this.applyDriverInput(input);
        }
    }

    private void applyDriverInput(VehicleInput input) {
        this.input = input;
        if (input.toggleHover() && this.canHover()) {
            this.entityData.set(DATA_HOVER_MODE, !this.hoverMode());
        }
    }

    public boolean hoverMode() {
        return this.entityData.get(DATA_HOVER_MODE);
    }

    public boolean canHover() {
        return this.usesSwControls() && this.vehicleData().defaults().vehicleType() == VehicleType.HELICOPTER
                && this.getControllingPassenger() != null && !this.onGround() && this.engineStartOver
                && !this.isLowHealthDecayActive() && this.vehicleHealth() > 0.1F * this.maxVehicleHealth()
                && !this.isEngineDamaged() && !this.isSubEngineDamaged()
                && this.hasEngineEnergy(this.vehicleData().defaults().engine(), true)
                && (this.maxVehicleEnergy() <= 0 || this.vehicleEnergy() > 0);
    }

    public void processClientInput(Player player, VehicleInput input) {
        if (!this.level().isClientSide() || player.getVehicle() != this) {
            return;
        }
        if (this.hasVehicleWeapons()) {
            if (input.switchWeapon()) {
                this.selectWeaponFor(player, 1);
            }
            if (input.previousWeapon()) {
                this.selectWeaponFor(player, -1);
            }
            if (input.weaponSlot() >= 0 && input.weaponSlot() < this.vehicleData().defaults().weapons().size()) {
                this.selectWeaponSlot(player, input.weaponSlot());
            }
        }
        this.selectFallbackWeaponFor(player, input);
        VehicleWeaponInfo selectedWeapon = this.selectedWeapon(player);
        if (selectedWeapon != null && !this.isFreeLookInput(input) && this.canUseSelectedWeapon(player, selectedWeapon)) {
            this.updateTurretTarget(player);
        }
        if (player == this.getControllingPassenger()) {
            this.applyDriverInput(input);
        }
    }

    public void refreshClientTurretAim(Entity passenger) {
        if (!this.level().isClientSide()
                || !(passenger instanceof LivingEntity living)
                || passenger.getVehicle() != this
                || !this.hasVehicleWeapons()
                || clientFreeLookDown()) {
            return;
        }
        VehicleWeaponInfo selectedWeapon = this.selectedWeapon(living);
        if (selectedWeapon != null && this.canUseSelectedWeapon(living, selectedWeapon)) {
            this.updateTurretTarget(living);
        }
    }

    private boolean isFreeLookInput(VehicleInput input) {
        return this.vehicleData().defaults().allowFreeCam() && input.freeLook();
    }

    private float turretYawFromPlayer(LivingEntity player) {
        return Mth.wrapDegrees(this.getYRot() - player.getYRot());
    }

    private boolean shouldAlignDriverView(int seatIndex) {
        VehicleType type = this.vehicleData().defaults().vehicleType();
        if ((type != VehicleType.HELICOPTER && type != VehicleType.AIRCRAFT)
                || seatIndex < 0
                || seatIndex >= this.vehicleData().defaults().seats().size()) {
            return false;
        }
        return this.vehicleData().defaults().seats().get(seatIndex).driver();
    }

    private void alignPassengerViewToVehicle(Entity passenger, int seatIndex) {
        if (!(passenger instanceof LivingEntity living) || !this.shouldAlignDriverView(seatIndex)) {
            return;
        }
        float yaw = this.getYRot();
        float pitch = this.getXRot();
        living.setYRot(yaw);
        living.yRotO = yaw;
        living.setYHeadRot(yaw);
        living.yHeadRotO = yaw;
        living.yBodyRot = yaw;
        living.yBodyRotO = yaw;
        living.setXRot(pitch);
        living.xRotO = pitch;
        if (this.level().isClientSide() && living == localClientPlayer()) {
            syncClientMousePosition();
        }
    }

    public void changeSeat(ServerPlayer player) {
        if (player.getVehicle() != this) {
            return;
        }
        int seatCount = this.vehicleData().defaults().seats().size();
        if (seatCount < 2) {
            return;
        }
        int fallbackIndex = this.getPassengers().indexOf(player);
        int currentSeat = this.seatIndexForPassenger(player, fallbackIndex);
        for (int offset = 1; offset < seatCount; offset++) {
            int nextSeat = (currentSeat + offset) % seatCount;
            if (!this.isSeatOccupied(nextSeat, player)) {
                this.seatAssignments.put(player.getUUID(), nextSeat);
                this.entityData.set(DATA_AIMING_SEATS, this.entityData.get(DATA_AIMING_SEATS) & ~(1 << currentSeat));
                this.input = VehicleInput.EMPTY;
                this.alignPassengerViewToVehicle(player, nextSeat);
                this.syncSeatAssignments();
                GameplayActions.action(player, "seat_change", this.vehicleDataId());
                return;
            }
        }
    }

    @Override
    public void tick() {
        this.sendPendingSeatSyncs();
        this.turretYawO = this.turretYaw();
        this.turretPitchO = this.turretPitch();
        this.propellerRotO = this.propellerRot;
        this.rollO = this.roll();
        System.arraycopy(this.swMotionAnimation, 0, this.swMotionAnimation, 4, 4);
        this.swRudderO = this.rudder;
        this.updateLastTickMovementSpeed();
        super.tick();
        this.tickRemoteVehicleNetworkLerp();
        if (this.level().isClientSide() && this.dismountLerpSuppressionTicks > 0) {
            this.dismountLerpSuppressionTicks--;
        }
        this.tickDamageEffects();
        this.applyPassengerYaw();
        this.tickSwTurret();
        if (!this.level().isClientSide()) {
            int occupied = 0;
            for (Entity passenger : this.getPassengers()) {
                int seat = this.getSeatIndex(passenger);
                if (seat >= 0 && seat < 31) occupied |= 1 << seat;
            }
            this.entityData.set(DATA_AIMING_SEATS, this.entityData.get(DATA_AIMING_SEATS) & occupied);
        }
        if (!this.level().isClientSide()) {
            this.clearStaleDriverInput();
            this.tickServerMovement();
            this.tickHelicopterRotorGroundDamage();
            this.tickRammingDamage();
            this.tickVehicleEntityCollisionResolution();
            this.tickMissileLock();
            this.tickWeaponReload();
            this.tickServerWeapon();
            this.tickDecoyCooldown();
            this.tickPendingFlareDecoys();
            this.tickInventoryEnergyRecharge();
            this.tickAutoRepair();
            this.tickRecentDismountStateSync();
            this.tickDriverStateSync();
            this.entityData.set(DATA_RIFLE_AMMO, this.countRifleAmmo());
            this.syncSelectedWeaponAmmoState();
            this.tickSwWeaponWarnings();
            this.entityData.set(DATA_FLARE_AMMO, this.countAmmo(FLARE_AMMO));
            this.entityData.set(DATA_DECOY_COOLDOWN, this.decoyCooldown);
        } else if (this.shouldRunClientPrediction()) {
            // One-shot: adopt residual rotor on remount, then let local input drive power again.
            if (this.clientHeliResidualResync) {
                this.syncClientEngineResidualFromRotor();
                this.clientHeliResidualResync = false;
            }
            VehicleType type = this.vehicleData().defaults().vehicleType();
            if (type == VehicleType.BOAT) {
                this.tickClientPredictedBoatMovement();
            } else if (type == VehicleType.HELICOPTER) {
                this.tickClientPredictedHelicopterMovement();
            } else {
                this.tickClientPredictedLandMovement();
            }
        } else if (this.level().isClientSide() && this.getControllingPassenger() == null) {
            // No pilot: keep local engine residual glued to synced propeller speed.
            this.syncClientEngineResidualFromRotor();
            this.clientHeliResidualResync = true;
        }
        if (this.usesSwControls() && this.level().isClientSide() && !this.shouldRunClientPrediction()) this.animateSwWheels(this.vehicleData().defaults().engine(), this.getDeltaMovement(), "bmp2".equals(this.vehicleDataId().getPath()));
        // Always advance visual rotor from synced speed so unmanned / remote clients still spin down.
        this.tickPropellerVisual();
        this.tickObbEntityCollisionSupport();
    }

    @Override
    public void move(MoverType type, Vec3 pos) {
        this.horizontalImpactAxisThisMove = null;
        this.verticalImpactFeedbackThisMove = false;
        boolean wasVerticallySupported = this.onGround() || this.verticalCollisionBelow;
        int unsupportedTicksBeforeMove = this.unsupportedVehicleTicks;
        Vec3 before = this.position();
        Vec3 velocityBeforeMove = this.getDeltaMovement();
        super.move(type, pos);
        Vec3 actualMovement = this.position().subtract(before);
        actualMovement = this.stopAtVehicleEntityImpact(before, pos, actualMovement, velocityBeforeMove);
        this.applyVehicleCollisionFeedback(pos, actualMovement, wasVerticallySupported);
        this.applyVehicleImpactDamage(pos, actualMovement, wasVerticallySupported, unsupportedTicksBeforeMove);
        if (!this.onGround() && !this.verticalCollisionBelow && unsupportedTicksBeforeMove == 0 && Double.isNaN(this.airborneStartY)) {
            this.airborneStartY = before.y();
            this.airborneMaxY = Math.max(before.y(), this.getY());
        }
        this.updateVehicleSupportTicks();
    }

    private void applyVehicleCollisionFeedback(Vec3 requestedMovement, Vec3 actualMovement, boolean wasVerticallySupported) {
        if (this.vehicleData().defaults().collisionLevel() == CollisionLevel.NONE) {
            this.pendingSpeedboatBowImpactSpeed = 0.0D;
            return;
        }
        Vec3 blocked = requestedMovement.subtract(actualMovement);
        boolean landBodyImpact = this.vehicleData().defaults().vehicleType() == VehicleType.LAND
                && requestedMovement.horizontalDistance() >= VEHICLE_IMPACT_FEEDBACK_MIN_SPEED
                && this.isLandVehicleBodyImpact(requestedMovement, actualMovement);
        boolean horizontalImpact = (this.horizontalCollision
                && requestedMovement.horizontalDistance() >= VEHICLE_IMPACT_FEEDBACK_MIN_SPEED
                && blocked.horizontalDistanceSqr() > 1.0E-8D)
                || landBodyImpact
                || this.pendingSpeedboatBowImpactSpeed >= VEHICLE_IMPACT_FEEDBACK_MIN_SPEED;
        boolean verticalImpact = this.verticalCollision && !wasVerticallySupported
                && Math.abs(blocked.y) >= VEHICLE_VERTICAL_IMPACT_DAMAGE_THRESHOLD
                && Math.abs(requestedMovement.y) >= VEHICLE_IMPACT_FEEDBACK_MIN_SPEED;
        this.pendingSpeedboatBowImpactSpeed = 0.0D;
        if (!horizontalImpact && !verticalImpact) {
            return;
        }
        Vec3 impactDirection = blocked.horizontalDistanceSqr() > 1.0E-8D ? blocked : this.horizontalDirection(this.getYRot());
        this.horizontalImpactAxisThisMove = horizontalImpact ? this.horizontalImpactBounceDirection(impactDirection).getAxis() : null;
        this.verticalImpactFeedbackThisMove = verticalImpact;
        if (horizontalImpact) {
            this.enginePower *= 0.8D;
            if (this.vehicleData().defaults().vehicleType() != VehicleType.LAND
                    && this.vehicleData().defaults().vehicleType() != VehicleType.BOAT) {
                this.bounceHorizontal(this.horizontalImpactBounceDirection(impactDirection));
            }
        }
        if (verticalImpact && this.vehicleData().defaults().vehicleType() != VehicleType.LAND
                && this.vehicleData().defaults().vehicleType() != VehicleType.BOAT) {
            this.bounceVertical(Direction.UP);
        }
        this.needsSync = true;
        this.syncVelocity = true;
        this.playVehicleStrikeSound();
    }

    private Direction horizontalImpactBounceDirection(Vec3 blockedMovement) {
        return Math.abs(blockedMovement.x) >= Math.abs(blockedMovement.z) ? Direction.EAST : Direction.SOUTH;
    }

    private void resetAirborneImpactTracking() {
        this.unsupportedVehicleTicks = 0;
        this.airborneStartY = Double.NaN;
        this.airborneMaxY = Double.NaN;
    }

    private void updateLastTickMovementSpeed() {
        Vec3 movement = this.getDeltaMovement();
        this.lastTickHorizontalSpeed = new Vec3(movement.x, 0.0D, movement.z).length();
        this.lastTickVerticalSpeed = movement.y + 0.06D;
        this.lastTickSpeed = new Vec3(movement.x, this.lastTickVerticalSpeed, movement.z).length();
    }

    private void applyVehicleImpactDamage(Vec3 requestedMovement, Vec3 actualMovement, boolean wasVerticallySupported, int unsupportedTicksBeforeMove) {
        if (this.level().isClientSide()
                || (this.vehicleData().defaults().collisionLevel() == CollisionLevel.NONE
                    && !this.vehicleData().defaults().damageProfile().superbWarfare())) {
            return;
        }
        VehicleType vehicleType = this.vehicleData().defaults().vehicleType();
        boolean truckLanding = this.isTruckVehicle() && this.verticalCollision && !wasVerticallySupported
                && requestedMovement.y() < -LAND_VEHICLE_FALL_DAMAGE_MIN_VERTICAL_SPEED;
        if (truckLanding) {
            // Landing damages the chassis; weapon armor must not make a civilian truck fall-proof.
            float damage = VehicleDamageProfile.truckFallDamage(this.currentAirborneDropDistance(), this.maxVehicleHealth());
            if (damage > 0.0F) this.hurtVehicleIgnoringArmor(this.vehicleStrikeDamageSource(), damage);
        }
        if (this.ramDamageCooldown > 0) {
            return;
        }
        if (!this.vehicleData().defaults().damageProfile().superbWarfare()
                && (vehicleType == VehicleType.HELICOPTER || vehicleType == VehicleType.AIRCRAFT)) {
            this.applyAirVehicleImpactDamage(vehicleType, requestedMovement);
            return;
        }
        if (this.vehicleData().defaults().damageProfile().superbWarfare()) {
            float damage = VehicleDamageProfile.impactDamage(this.lastTickSpeed, this.lastTickVerticalSpeed, this.roll(),
                    this.horizontalCollision, this.verticalCollision && !truckLanding, vehicleType == VehicleType.HELICOPTER,
                    vehicleType == VehicleType.AIRCRAFT && (Math.abs(this.roll()) > 20 || Math.abs(this.getXRot()) > 30));
            if (damage > 0.0F) this.hurtVehicleStrikeWithArmor(this.vehicleStrikeDamageSource(), damage);
            if (this.horizontalCollision) this.ramDamageCooldown = 4;
            return;
        }
        boolean landVehicle = vehicleType == VehicleType.LAND;
        boolean supportedAfterMove = this.onGround() || this.verticalCollisionBelow;
        int fallAirborneTicks = landVehicle ? LAND_VEHICLE_FALL_DAMAGE_AIRBORNE_TICKS : 8;
        double trackedFallDistance = this.currentAirborneDropDistance();
        boolean hadTrackedFall = unsupportedTicksBeforeMove >= fallAirborneTicks || trackedFallDistance > VEHICLE_FALL_IMPACT_SAFE_DROP;
        boolean downwardImpact = requestedMovement.y < -LAND_VEHICLE_FALL_DAMAGE_MIN_VERTICAL_SPEED
                || this.verticalCollision && requestedMovement.y < actualMovement.y - LAND_VEHICLE_FALL_DAMAGE_MIN_VERTICAL_SPEED;
        boolean landedAfterFall = hadTrackedFall
                && supportedAfterMove
                && downwardImpact;
        double fallDistance = landedAfterFall ? trackedFallDistance : 0.0D;
        Vec3 requestedHorizontal = new Vec3(requestedMovement.x(), 0.0D, requestedMovement.z());
        boolean landBodyImpact = landVehicle && this.isLandVehicleBodyImpact(requestedMovement, actualMovement);
        double horizontalImpactSpeed = this.horizontalCollision
                ? requestedHorizontal.subtract(actualMovement.x(), 0.0D, actualMovement.z()).horizontalDistance()
                : 0.0D;
        if (landBodyImpact) {
            horizontalImpactSpeed = Math.max(horizontalImpactSpeed, requestedHorizontal.length());
        }
        if (landVehicle && unsupportedTicksBeforeMove > 0 && !landBodyImpact) {
            horizontalImpactSpeed = 0.0D;
        }
        double verticalImpactSpeed = this.verticalCollision && !wasVerticallySupported ? Math.abs(requestedMovement.y() - actualMovement.y()) : 0.0D;
        if (landedAfterFall) {
            double fallDurationBonus = Math.max(0, unsupportedTicksBeforeMove - fallAirborneTicks) * 0.015D;
            verticalImpactSpeed = Math.max(verticalImpactSpeed, Math.abs(requestedMovement.y) + fallDurationBonus);
        }
        if (landVehicle && (unsupportedTicksBeforeMove < LAND_VEHICLE_FALL_DAMAGE_AIRBORNE_TICKS || fallDistance <= VEHICLE_FALL_IMPACT_SAFE_DROP) && !landedAfterFall) {
            verticalImpactSpeed = 0.0D;
        }
        float damage = this.vehicleImpactDamage(horizontalImpactSpeed, verticalImpactSpeed, fallDistance);
        if (damage <= 0.0F) {
            return;
        }
        DamageSource source = this.vehicleStrikeDamageSource();
        if (!this.hurtVehicleStrikeWithArmor(source, damage)) {
            return;
        }
        this.ramDamageCooldown = VEHICLE_IMPACT_DAMAGE_COOLDOWN_TICKS;
        this.needsSync = true;
    }

    private void applyAirVehicleImpactDamage(VehicleType vehicleType, Vec3 requestedMovement) {
        if (!this.verticalCollision && !this.horizontalCollision) {
            return;
        }
        float damageAmount = this.airVehicleImpactDamage(vehicleType);
        if (damageAmount <= 0.0F) {
            return;
        }
        this.resetAirborneImpactTracking();
        this.ramDamageCooldown = VEHICLE_IMPACT_DAMAGE_COOLDOWN_TICKS;
        this.needsSync = true;

        DamageSource source = this.vehicleStrikeDamageSource();
        if (vehicleType == VehicleType.HELICOPTER && this.lastTickSpeed >= HELICOPTER_FATAL_IMPACT_SPEED) {
            this.hurtVehicleIgnoringArmor(source, Math.max(damageAmount, this.maxVehicleHealth() + 1.0F));
            return;
        }
        this.hurtVehicleStrikeWithArmor(source, damageAmount);
    }

    private float airVehicleImpactDamage(VehicleType vehicleType) {
        double horizontalImpactSpeed = this.horizontalCollision ? this.lastTickHorizontalSpeed : 0.0D;
        double verticalImpactSpeed = this.verticalCollision ? Math.abs(this.lastTickVerticalSpeed) : 0.0D;
        if (vehicleType == VehicleType.HELICOPTER) {
            return (float) (this.vehicleImpactDamage(horizontalImpactSpeed, 0.0D, 0.0D)
                    + this.helicopterVerticalImpactDamage(verticalImpactSpeed));
        }
        double fallDistance = this.verticalCollision ? this.airVehicleEffectiveFallDistance(verticalImpactSpeed) : 0.0D;
        return this.vehicleImpactDamage(horizontalImpactSpeed, verticalImpactSpeed, fallDistance);
    }

    private double helicopterVerticalImpactDamage(double verticalImpactSpeed) {
        if (verticalImpactSpeed <= HELICOPTER_SAFE_DESCENT_SPEED) {
            return 0.0D;
        }
        double speedRange = HELICOPTER_MAX_DESCENT_SPEED - HELICOPTER_SAFE_DESCENT_SPEED;
        double t = speedRange <= 0.0D ? 1.0D : MthCompat.clamp((verticalImpactSpeed - HELICOPTER_SAFE_DESCENT_SPEED) / speedRange, 0.0D, 1.0D);
        return this.maxVehicleHealth() * HELICOPTER_VERTICAL_IMPACT_MAX_DAMAGE_RATIO * t * t;
    }

    private double airVehicleEffectiveFallDistance(double verticalImpactSpeed) {
        boolean uncontrolled = this.getControllingPassenger() == null;
        double damageThreshold = uncontrolled ? AIR_VEHICLE_UNCONTROLLED_IMPACT_DAMAGE_THRESHOLD : VEHICLE_VERTICAL_IMPACT_DAMAGE_THRESHOLD;
        if (verticalImpactSpeed <= damageThreshold) {
            return 0.0D;
        }
        double trackedFallDistance = this.currentAirborneDropDistance();
        if (trackedFallDistance <= VEHICLE_FALL_IMPACT_SAFE_DROP) {
            return trackedFallDistance;
        }
        double fullDropSpeed = uncontrolled ? AIR_VEHICLE_UNCONTROLLED_FULL_DROP_SPEED : AIR_VEHICLE_CONTROLLED_FULL_DROP_SPEED;
        double speedRange = fullDropSpeed - damageThreshold;
        double speedFactor = speedRange <= 0.0D ? 1.0D : MthCompat.clamp((verticalImpactSpeed - damageThreshold) / speedRange, 0.0D, 1.0D);
        return VEHICLE_FALL_IMPACT_SAFE_DROP + (trackedFallDistance - VEHICLE_FALL_IMPACT_SAFE_DROP) * speedFactor;
    }

    private Vec3 stopAtVehicleEntityImpact(Vec3 before, Vec3 requestedMovement, Vec3 actualMovement, Vec3 velocityBeforeMove) {
        if (this.level().isClientSide()
                || this.noPhysics
                || this.isRemoved()
                || this.vehicleData().defaults().collisionLevel() == CollisionLevel.NONE
                || requestedMovement.lengthSqr() <= 1.0E-8D) {
            return actualMovement;
        }
        AABB currentBox = VehicleGeometry.bounds(this);
        AABB previousBox = currentBox.move(before.subtract(this.position()));
        AABB sweptBox = this.sweptVehicleEntityCollisionBox(previousBox, currentBox);
        for (VehicleEntity target : this.level().getEntitiesOfClass(VehicleEntity.class, sweptBox.inflate(10.0D))) {
            if (target == this || target.isRemoved() || target.noPhysics
                    || target.vehicleData().defaults().collisionLevel() == CollisionLevel.NONE) {
                continue;
            }
            AABB targetBox = VehicleGeometry.bounds(target);
            boolean alreadyBroadlyOverlapping = previousBox.intersects(targetBox);
            if ((alreadyBroadlyOverlapping && !this.isMovingTowardVehicleImpact(target, requestedMovement))
                    || (!sweptBox.intersects(targetBox) || !this.vehicleEntityCollisionIntersects(target))) {
                continue;
            }
            double relativeSpeed = this.vehicleRelativeCollisionSpeed(target, velocityBeforeMove, target.getDeltaMovement());
            this.setPos(before.x(), before.y(), before.z());
            this.setDeltaMovement(Vec3.ZERO);
            target.setDeltaMovement(Vec3.ZERO);
            if (relativeSpeed >= VEHICLE_IMPACT_FEEDBACK_MIN_SPEED) {
                this.playVehicleStrikeSound();
                this.enginePower *= 0.8D;
                target.enginePower *= 0.8D;
            }
            this.needsSync = true;
            target.needsSync = true;
            this.syncVelocity = true;
            target.syncVelocity = true;
            NetworkHandler.broadcastForcedVehicleState(this);
            NetworkHandler.broadcastForcedVehicleState(target);
            this.damageVehicleEntityCollision(target, relativeSpeed);
            return Vec3.ZERO;
        }
        return actualMovement;
    }

    private AABB sweptVehicleEntityCollisionBox(AABB previousBox, AABB currentBox) {
        return new AABB(
                Math.min(previousBox.minX, currentBox.minX),
                Math.min(previousBox.minY, currentBox.minY),
                Math.min(previousBox.minZ, currentBox.minZ),
                Math.max(previousBox.maxX, currentBox.maxX),
                Math.max(previousBox.maxY, currentBox.maxY),
                Math.max(previousBox.maxZ, currentBox.maxZ));
    }

    private boolean isMovingTowardVehicleImpact(VehicleEntity target, Vec3 requestedMovement) {
        Vec3 toTarget = target.position().subtract(this.position());
        VehicleType type = this.vehicleData().defaults().vehicleType();
        VehicleType targetType = target.vehicleData().defaults().vehicleType();
        if (type == VehicleType.HELICOPTER || type == VehicleType.AIRCRAFT || targetType == VehicleType.HELICOPTER || targetType == VehicleType.AIRCRAFT) {
            return requestedMovement.dot(toTarget) > 0.0D;
        }
        return new Vec3(requestedMovement.x, 0.0D, requestedMovement.z).dot(new Vec3(toTarget.x, 0.0D, toTarget.z)) > 0.0D;
    }

    private void updateVehicleSupportTicks() {
        if (this.onGround() || this.verticalCollisionBelow) {
            this.resetAirborneImpactTracking();
        } else {
            if (Double.isNaN(this.airborneStartY)) {
                this.airborneStartY = this.getY();
                this.airborneMaxY = this.getY();
            } else {
                this.airborneMaxY = Math.max(this.airborneMaxY, this.getY());
            }
            this.unsupportedVehicleTicks = Math.min(this.unsupportedVehicleTicks + 1, 100);
        }
    }

    private double currentAirborneDropDistance() {
        double startY = Double.isNaN(this.airborneStartY) ? this.yo : this.airborneStartY;
        double maxY = Double.isNaN(this.airborneMaxY) ? startY : Math.max(this.airborneMaxY, startY);
        return Math.max(0.0D, maxY - this.getY());
    }

    private boolean isLandVehicleBodyImpact(Vec3 requestedMovement, Vec3 actualMovement) {
        Vec3 requestedHorizontal = new Vec3(requestedMovement.x(), 0.0D, requestedMovement.z());
        double requestedSpeed = requestedHorizontal.length();
        if (requestedSpeed < LAND_VEHICLE_BODY_IMPACT_MIN_SPEED) {
            return false;
        }
        double actualSpeed = new Vec3(actualMovement.x(), 0.0D, actualMovement.z()).length();
        if (actualSpeed / requestedSpeed > LAND_VEHICLE_BODY_IMPACT_MAX_MOVED_RATIO) {
            return false;
        }
        AABB box = this.getBoundingBox();
        double height = box.getYsize();
        double lowerOffset = MthCompat.clamp(height * 0.45D, 0.75D, 1.35D);
        double upperInset = MthCompat.clamp(height * 0.10D, 0.05D, 0.25D);
        double minY = Math.min(box.minY + lowerOffset, box.maxY - 0.15D);
        double maxY = Math.max(minY + 0.15D, box.maxY - upperInset);
        AABB bodyProbe = new AABB(box.minX, minY, box.minZ, box.maxX, Math.min(maxY, box.maxY), box.maxZ)
                .move(requestedHorizontal.normalize().scale(LAND_VEHICLE_BODY_IMPACT_PROBE_DISTANCE));
        return this.intersectsBlockCollision(bodyProbe);
    }

    private float vehicleImpactDamage(double horizontalImpactSpeed, double verticalImpactSpeed) {
        return this.vehicleImpactDamage(horizontalImpactSpeed, verticalImpactSpeed, 0.0D);
    }

    private float vehicleImpactDamage(double horizontalImpactSpeed, double verticalImpactSpeed, double fallDistance) {
        double horizontalDamage = this.horizontalImpactDamage(horizontalImpactSpeed);
        double verticalDamage = this.fallImpactDamage(fallDistance, verticalImpactSpeed);
        if (horizontalDamage <= 0.0D && verticalDamage <= 0.0D) {
            return 0.0F;
        }
        double damage = horizontalDamage + verticalDamage;
        return (float) (damage * this.vehicleCollisionWeight() * this.vehicleImpactDamageMultiplier(horizontalImpactSpeed, verticalImpactSpeed, fallDistance));
    }

    private double vehicleImpactDamageMultiplier(double horizontalImpactSpeed, double verticalImpactSpeed, double fallDistance) {
        double severity = Math.max(0.0D, fallDistance) / VEHICLE_IMPACT_MULTIPLIER_DROP_REFERENCE
                + Math.max(0.0D, horizontalImpactSpeed) / VEHICLE_IMPACT_MULTIPLIER_HORIZONTAL_REFERENCE
                + Math.max(0.0D, verticalImpactSpeed) / VEHICLE_IMPACT_MULTIPLIER_VERTICAL_REFERENCE;
        double curve = 1.0D - Math.exp(-severity);
        return VEHICLE_IMPACT_DAMAGE_MIN_MULTIPLIER + (1.0D - VEHICLE_IMPACT_DAMAGE_MIN_MULTIPLIER) * curve;
    }

    private double horizontalImpactDamage(double horizontalImpactSpeed) {
        if (horizontalImpactSpeed <= VEHICLE_HORIZONTAL_IMPACT_DAMAGE_THRESHOLD) {
            return 0.0D;
        }
        double lightImpact = Math.min(horizontalImpactSpeed, VEHICLE_HORIZONTAL_IMPACT_DAMAGE_LIGHT_END) - VEHICLE_HORIZONTAL_IMPACT_DAMAGE_THRESHOLD;
        double damage = lightImpact * VEHICLE_HORIZONTAL_IMPACT_LIGHT_DAMAGE_SCALE;
        if (horizontalImpactSpeed > VEHICLE_HORIZONTAL_IMPACT_DAMAGE_LIGHT_END) {
            double heavyImpact = horizontalImpactSpeed - VEHICLE_HORIZONTAL_IMPACT_DAMAGE_LIGHT_END;
            damage += heavyImpact * heavyImpact * VEHICLE_HORIZONTAL_IMPACT_HEAVY_DAMAGE_SCALE;
        }
        return damage;
    }

    private double fallImpactDamage(double fallDistance, double verticalImpactSpeed) {
        if (fallDistance <= VEHICLE_FALL_IMPACT_SAFE_DROP) {
            return 0.0D;
        }
        double lightDrop = Math.min(fallDistance, VEHICLE_FALL_IMPACT_LIGHT_DROP_END) - VEHICLE_FALL_IMPACT_SAFE_DROP;
        double damage = lightDrop * VEHICLE_FALL_IMPACT_LIGHT_DAMAGE_SCALE;
        if (fallDistance > VEHICLE_FALL_IMPACT_LIGHT_DROP_END) {
            double heavyDrop = fallDistance - VEHICLE_FALL_IMPACT_LIGHT_DROP_END;
            damage += heavyDrop * VEHICLE_FALL_IMPACT_HEAVY_LINEAR_SCALE
                    + Math.pow(heavyDrop, 1.25D) * VEHICLE_FALL_IMPACT_HEAVY_CURVE_SCALE;
        }
        double verticalImpact = Math.max(0.0D, verticalImpactSpeed - VEHICLE_VERTICAL_IMPACT_DAMAGE_THRESHOLD);
        damage += verticalImpact * verticalImpact * VEHICLE_FALL_IMPACT_SPEED_DAMAGE_SCALE;
        return damage;
    }

    private double vehicleCollisionWeight() {
        return switch (this.vehicleData().defaults().collisionLevel()) {
            case LIGHT -> 0.75D;
            case MEDIUM -> 1.0D;
            case HEAVY -> 1.25D;
            case NONE -> 0.0D;
        };
    }

    private Direction impactBounceDirection(Vec3 movement) {
        double x = Math.abs(movement.x());
        double y = Math.abs(movement.y());
        double z = Math.abs(movement.z());
        if (y >= x && y >= z) {
            return movement.y() < 0.0D ? Direction.UP : Direction.DOWN;
        }
        if (x >= z) {
            return movement.x() < 0.0D ? Direction.EAST : Direction.WEST;
        }
        return movement.z() < 0.0D ? Direction.SOUTH : Direction.NORTH;
    }

    private DamageSource vehicleStrikeDamageSource() {
        Entity attacker = this.getControllingPassenger();
        return ModDamageTypes.causeVehicleStrikeDamage(this.level().registryAccess(), this, attacker == null ? this : attacker);
    }

    private void playVehicleStrikeSound() {
        if (this.level().isClientSide() || this.tickCount - this.lastVehicleStrikeSoundTick < VEHICLE_IMPACT_SOUND_COOLDOWN_TICKS) {
            return;
        }
        this.lastVehicleStrikeSoundTick = this.tickCount;
        var holder = ModSounds.ALL.get(Reference.id("vehicle_strike"));
        SoundEvent sound = holder == null ? SoundEvents.ANVIL_LAND : holder.get();
        this.level().playSound(null, this, sound, this.getSoundSource(), 1.0F, 1.0F);
    }

    private void playVehicleDamageSound(boolean penetrated) {
        this.playVehicleMetalHitSound(SoundSource.PLAYERS, penetrated ? 0.85F : 1.2F);
    }

    private void playVehicleMetalHitSound(SoundSource source, float pitch) {
        if (this.tickCount == this.lastVehicleImpactSoundTick) {
            return;
        }
        this.lastVehicleImpactSoundTick = this.tickCount;
        var holder = ModSounds.ALL.get(Reference.id("block.hit.metal"));
        SoundEvent sound = holder == null ? SoundEvents.ANVIL_LAND : holder.get();
        this.level().playSound(null, this, sound, source, 1.0F, pitch);
    }

    private void bounceHorizontal(Direction direction) {
        if (direction.getAxis() == Direction.Axis.X) {
            this.setDeltaMovement(this.getDeltaMovement().multiply(0.8D, 0.99D, 0.99D));
        } else if (direction.getAxis() == Direction.Axis.Z) {
            this.setDeltaMovement(this.getDeltaMovement().multiply(0.99D, 0.99D, 0.8D));
        }
    }

    private void bounceVertical(Direction direction) {
        if (direction.getAxis() == Direction.Axis.Y) {
            this.setDeltaMovement(this.getDeltaMovement().multiply(0.9D, -0.8D, 0.9D));
        }
    }

    private void tickRecentDismountStateSync() {
        if (this.level().isClientSide() || this.recentDismountSyncTicks <= 0 || this.recentDismountSyncPlayerId == null) {
            return;
        }
        this.recentDismountSyncTicks--;
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            this.recentDismountSyncPlayerId = null;
            return;
        }
        ServerPlayer player = serverLevel.getServer().getPlayerList().getPlayer(this.recentDismountSyncPlayerId);
        if (player == null || player.level() != this.level()) {
            this.recentDismountSyncPlayerId = null;
            this.recentDismountSyncTicks = 0;
            return;
        }
        NetworkHandler.broadcastForcedVehicleState(this);
        if (this.recentDismountSyncTicks <= 0) {
            this.recentDismountSyncPlayerId = null;
        }
    }

    private void tickDriverStateSync() {
        int syncInterval = this.authoritativeVehicleStateSyncInterval(true);
        if (syncInterval > 0 && this.tickCount % syncInterval == 0) {
            NetworkHandler.broadcastVehicleState(this);
        }
    }

    public boolean isEnemyAiVehicle() {
        return this.entityTags().contains(EnemyVehicleController.ENEMY_VEHICLE_TAG);
    }

    private int authoritativeVehicleStateSyncInterval(boolean serverSide) {
        VehicleType type = this.vehicleData().defaults().vehicleType();
        if (type != VehicleType.LAND && type != VehicleType.BOAT && type != VehicleType.HELICOPTER) {
            return 0;
        }
        Entity controllingPassenger = this.getControllingPassenger();
        if ((serverSide ? controllingPassenger instanceof ServerPlayer : controllingPassenger != null) || this.isEnemyAiVehicle()) {
            return MOVING_DRIVER_STATE_SYNC_INTERVAL;
        }
        if (controllingPassenger == null && this.shouldSyncUnmannedPredictedState()) {
            return UNMANNED_AIRBORNE_STATE_SYNC_INTERVAL;
        }
        return 0;
    }
    private boolean shouldSyncUnmannedPredictedState() {
        if (this.getControllingPassenger() != null) {
            return false;
        }
        Vec3 motion = this.getDeltaMovement();
        return !this.onGround()
                || Math.abs(motion.y) > VEHICLE_IDLE_FALL_SPEED_THRESHOLD
                || motion.horizontalDistanceSqr() > VEHICLE_IDLE_SYNC_MOTION_THRESHOLD_SQR
                || Math.abs(this.getY() - this.yo) > VEHICLE_IDLE_SYNC_Y_DELTA;
    }

    private boolean shouldRunClientPrediction() {
        return this.dismountLerpSuppressionTicks <= 0
                && this.isLocalInstanceAuthoritative()
                && clientVehicleStateMatches(this.getId());
    }

    private void clearStaleDriverInput() {
        if (this.getControllingPassenger() == null) {
            if (!this.level().isClientSide() && this.getPassengers().isEmpty()) {
                this.clearControlState(false);
                this.recentDismountSyncPlayerId = null;
                this.recentDismountSyncTicks = 0;
            } else {
                this.clearDriverControlState(false);
            }
        }
    }

    /**
     * Helicopters/aircraft keep residual engine power and rotor state after the pilot leaves
     * so blades and sound can coast down (SuperbWarfare-aligned). Land/boat still hard-stop.
     */
    private boolean shouldPreserveEngineStateOnControlClear() {
        VehicleType type = this.vehicleData().defaults().vehicleType();
        return type == VehicleType.HELICOPTER || type == VehicleType.AIRCRAFT;
    }

    private void clearControlState(boolean stopHorizontalMotion) {
        this.entityData.set(DATA_HOVER_MODE, false);
        this.input = VehicleInput.EMPTY;
        this.hasTurretTarget = false;
        this.entityData.set(DATA_AIMING_SEATS, 0);
        this.weaponFireInput = false;
        this.seekInput = false;
        this.weaponControllerId = -1;
        this.seekControllerId = -1;
        this.entityData.set(DATA_WEAPON_FIRING, false);
        this.entityData.set(DATA_ACTIVE_FIRE_WEAPON, -1);
        this.wheelSteering = 0.0D;
        this.holdTick = 0;
        this.holdPowerTick = 0;
        if (!this.shouldPreserveEngineStateOnControlClear()) {
            this.enginePower = 0.0D;
            this.engineStart = false;
            this.engineStartOver = false;
            this.destroyRot = 0.0F;
        }
        this.cancelWeaponReload();
        if (stopHorizontalMotion && !this.shouldPreserveEngineStateOnControlClear()) {
            Vec3 motion = this.getDeltaMovement();
            this.setDeltaMovement(0.0D, motion.y, 0.0D);
            this.needsSync = true;
        }
    }

    private void clearDriverControlState(boolean stopHorizontalMotion) {
        this.entityData.set(DATA_HOVER_MODE, false);
        this.input = VehicleInput.EMPTY;
        this.wheelSteering = 0.0D;
        this.holdTick = 0;
        this.holdPowerTick = 0;
        if (!this.shouldPreserveEngineStateOnControlClear()) {
            this.enginePower = 0.0D;
            this.engineStart = false;
            this.engineStartOver = false;
            this.destroyRot = 0.0F;
        }
        if (stopHorizontalMotion && !this.shouldPreserveEngineStateOnControlClear()) {
            Vec3 motion = this.getDeltaMovement();
            this.setDeltaMovement(0.0D, motion.y, 0.0D);
            this.needsSync = true;
        }
    }

    public void clearClientControlState() {
        this.clearControlState(true);
        // Leave-time local power is not networked; snap to current residual rotor so remount is clean.
        this.syncClientEngineResidualFromRotor();
        this.clientHeliResidualResync = true;
    }

    /**
     * enginePower / engineStart* are local (not entity-data). After dismount the client stops
     * predicting, so a preserved leave-time power would freeze until remount and then re-spool
     * the rotors. Keep the local residual aligned with the synced propeller speed instead.
     */
    private void syncClientEngineResidualFromRotor() {
        if (!this.level().isClientSide() || !this.shouldPreserveEngineStateOnControlClear()) {
            return;
        }
        float speed = this.propellerSpeed();
        if (speed <= 0.005F) {
            this.enginePower = 0.0D;
            this.engineStart = false;
            this.engineStartOver = false;
            this.holdPowerTick = 0;
            this.holdTick = 0;
            return;
        }
        // Authoritative residual is the synced rotor speed (server coasts this after leave).
        this.enginePower = speed;
        // Match server spool threshold so idle hold does not re-arm on remount.
        if (this.enginePower < 0.04D) {
            this.engineStartOver = false;
        }
        if (this.enginePower < 0.0004D) {
            this.engineStart = false;
            this.engineStartOver = false;
        }
    }

    /**
     * Advances local visual rotor angle from the (synced) propeller speed.
     * Runs on every side every tick so unmanned vehicles and remote viewers still show spin-down.
     */
    private void tickPropellerVisual() {
        float speed = this.propellerSpeed();
        // Ignore micro residuals so a fully shut-down heli does not "twitch" a few turns.
        if (Math.abs(speed) > 0.005F) {
            this.propellerRot += 30.0F * speed;
        }
    }

    public void applySeatAssignments(Map<UUID, Integer> assignments) {
        this.seatAssignments.clear();
        int seatCount = this.vehicleData().defaults().seats().size();
        for (Map.Entry<UUID, Integer> assignment : assignments.entrySet()) {
            int seatIndex = assignment.getValue();
            if (seatIndex >= 0 && seatIndex < seatCount) {
                this.seatAssignments.put(assignment.getKey(), seatIndex);
            }
        }
        Entity localPlayer = localClientPlayer();
        if (this.level().isClientSide() && localPlayer != null && localPlayer.getVehicle() == this) {
            int fallbackIndex = this.getPassengers().indexOf(localPlayer);
            int seatIndex = this.seatIndexForPassenger(localPlayer, fallbackIndex);
            this.alignPassengerViewToVehicle(localPlayer, seatIndex);
        }
    }

    public Map<UUID, Integer> seatAssignmentsSnapshot() {
        return new HashMap<>(this.seatAssignments);
    }

    public void forgetSeatAssignment(Entity passenger) {
        this.preservedSeatAssignments.remove(passenger.getUUID());
        this.seatAssignments.remove(passenger.getUUID());
        this.syncSeatAssignments();
    }

    public void preserveSeatAssignment(Entity passenger) {
        if (this.seatAssignments.containsKey(passenger.getUUID())) {
            this.preservedSeatAssignments.add(passenger.getUUID());
        }
    }

    public void rememberSeatAssignment(Entity passenger, int seatIndex) {
        int seatCount = this.vehicleData().defaults().seats().size();
        if (seatIndex < 0 || seatIndex >= seatCount || this.isSeatOccupied(seatIndex, passenger)) {
            return;
        }
        this.seatAssignments.put(passenger.getUUID(), seatIndex);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        // Without the seats the client falls back to passenger order, e.g. a gunner sees the pilot's weapon and no reload
        // readout. Sent next tick: a payload sent now can reach the client before the spawn packet and be dropped.
        this.pendingSeatSyncPlayers.add(player);
    }

    private void sendPendingSeatSyncs() {
        if (this.pendingSeatSyncPlayers.isEmpty() || this.level().isClientSide()) {
            return;
        }
        for (ServerPlayer player : this.pendingSeatSyncPlayers) {
            NetworkHandler.sendVehicleSeatAssignments(this, player);
        }
        this.pendingSeatSyncPlayers.clear();
    }

    private void syncSeatAssignments() {
        if (!this.level().isClientSide()) {
            NetworkHandler.broadcastVehicleSeatAssignments(this);
        }
    }

    public void syncAuthoritativeState(double x, double y, double z, double motionX, double motionY, double motionZ, float yaw, float pitch, boolean forceApply) {
        if (!this.shouldApplyAuthoritativeState(x, y, z, motionX, motionY, motionZ, yaw, pitch, forceApply)) {
            return;
        }
        if (this.level().isClientSide() && !forceApply && !this.shouldRunClientPrediction()) {
            VehicleType type = this.vehicleData().defaults().vehicleType();
            if (type != VehicleType.LAND && type != VehicleType.BOAT && type != VehicleType.HELICOPTER) {
                int lerpSteps = this.authoritativeVehicleStateSyncInterval(false);
                this.stepTowards(lerpSteps > 0 ? lerpSteps : MOVING_DRIVER_STATE_SYNC_INTERVAL, x, y, z, yaw, pitch);
                return;
            }
            if (this.getInterpolation() != null) this.getInterpolation().cancel();
            double targetDeltaX = x - this.getX();
            double targetDeltaY = y - this.getY();
            double targetDeltaZ = z - this.getZ();
            double motionLengthSqr = motionX * motionX + motionY * motionY + motionZ * motionZ;
            if (this.remoteVehicleNetworkHasTarget && motionLengthSqr > 1.0E-6D
                    && targetDeltaX * motionX + targetDeltaY * motionY + targetDeltaZ * motionZ < -1.0E-5D) {
                super.lerpMotion(new Vec3(motionX, motionY, motionZ));
                return;
            }
            this.remoteVehicleNetworkLerpX = x;
            this.remoteVehicleNetworkLerpY = y;
            this.remoteVehicleNetworkLerpZ = z;
            this.remoteVehicleNetworkLerpYRot = yaw;
            this.remoteVehicleNetworkLerpXRot = pitch;
            this.remoteVehicleNetworkLerpSteps = REMOTE_VEHICLE_NETWORK_LERP_STEPS;
            this.remoteVehicleNetworkHasTarget = true;
            super.lerpMotion(new Vec3(motionX, motionY, motionZ));
            return;
        }
        this.remoteVehicleNetworkLerpSteps = 0;
        this.remoteVehicleNetworkHasTarget = false;
        if (this.level().isClientSide() && this.getInterpolation() != null) this.getInterpolation().cancel();
        super.setPos(x, y, z);
        this.setDeltaMovement(motionX, motionY, motionZ);
        this.setYRot(yaw);
        this.setXRot(pitch);
        this.updateVehicleBoundingBox();
        this.yRotO = yaw;
        this.xRotO = pitch;
        this.xo = x;
        this.yo = y;
        this.zo = z;
        if (forceApply && this.usesSwControls()) this.snapControlInterpolation();
        this.needsSync = true;
        if (forceApply && this.level().isClientSide() && !this.isLocalInstanceAuthoritative()) {
            this.dismountLerpSuppressionTicks = DISMOUNT_LERP_SUPPRESSION_TICKS;
            if (clientVehicleId() == this.getId() && !this.isLocalInstanceAuthoritative()) {
                clearClientVehicleState();
                this.clearControlState(false);
            }
        }
    }

    private void tickRemoteVehicleNetworkLerp() {
        if (!this.level().isClientSide()) {
            return;
        }
        if (this.shouldRunClientPrediction()) {
            if (this.getInterpolation() != null) this.getInterpolation().cancel();
            this.remoteVehicleNetworkLerpSteps = 0;
            this.remoteVehicleNetworkHasTarget = false;
            return;
        }
        if (this.remoteVehicleNetworkLerpSteps <= 0) {
            return;
        }
        double x = this.getX() + (this.remoteVehicleNetworkLerpX - this.getX()) / (double) this.remoteVehicleNetworkLerpSteps;
        double y = this.getY() + (this.remoteVehicleNetworkLerpY - this.getY()) / (double) this.remoteVehicleNetworkLerpSteps;
        double z = this.getZ() + (this.remoteVehicleNetworkLerpZ - this.getZ()) / (double) this.remoteVehicleNetworkLerpSteps;
        float yRot = this.getYRot() + Mth.wrapDegrees(this.remoteVehicleNetworkLerpYRot - this.getYRot()) / (float) this.remoteVehicleNetworkLerpSteps;
        float xRot = this.getXRot() + Mth.wrapDegrees(this.remoteVehicleNetworkLerpXRot - this.getXRot()) / (float) this.remoteVehicleNetworkLerpSteps;
        super.setPos(x, y, z);
        this.setYRot(yRot);
        this.setXRot(xRot);
        this.updateVehicleBoundingBox();
        this.remoteVehicleNetworkLerpSteps--;
    }

    @Override
    public void setPos(double x, double y, double z) {
        // Vanilla tracker packets can race the custom state packet on remote vehicles.
        if (this.level().isClientSide() && this.remoteVehicleNetworkHasTarget && !this.shouldRunClientPrediction()) {
            VehicleType type = this.vehicleData().defaults().vehicleType();
            if (type == VehicleType.LAND || type == VehicleType.BOAT || type == VehicleType.HELICOPTER) {
                return;
            }
        }
        super.setPos(x, y, z);
    }

    /** One interpolation step towards the target, as Entity#lerpPositionAndRotationStep did before Minecraft 26.4 removed it. */
    private void stepTowards(int stepsToTarget, double targetX, double targetY, double targetZ, double targetYRot, double targetXRot) {
        double alpha = 1.0D / stepsToTarget;
        double nextX = Mth.lerp(alpha, this.getX(), targetX);
        double nextY = Mth.lerp(alpha, this.getY(), targetY);
        double nextZ = Mth.lerp(alpha, this.getZ(), targetZ);
        float nextYRot = (float) Mth.rotLerp(alpha, this.getYRot(), targetYRot);
        float nextXRot = (float) Mth.lerp(alpha, this.getXRot(), targetXRot);
        this.setPos(nextX, nextY, nextZ);
        this.setRot(nextYRot, nextXRot);
    }

    @Override
    public void lerpMotion(Vec3 motion) {
        if (this.level().isClientSide()) {
            VehicleType type = this.vehicleData().defaults().vehicleType();
            if (type == VehicleType.LAND || type == VehicleType.BOAT || type == VehicleType.HELICOPTER) {
                return;
            }
        }
        super.lerpMotion(motion);
    }

    private boolean shouldApplyAuthoritativeState(double x, double y, double z, double motionX, double motionY, double motionZ, float yaw, float pitch, boolean forceApply) {
        if (forceApply || !this.level().isClientSide() || !this.shouldRunClientPrediction()) {
            return true;
        }
        Vec3 syncedPosition = new Vec3(x, y, z);
        Vec3 syncedMotion = new Vec3(motionX, motionY, motionZ);
        Vec3 horizontalMotionDelta = new Vec3(this.getDeltaMovement().x - motionX, 0.0D, this.getDeltaMovement().z - motionZ);
        if (this.position().distanceToSqr(syncedPosition) >= CLIENT_RESYNC_DISTANCE_SQR) {
            return true;
        }
        if (horizontalMotionDelta.lengthSqr() >= CLIENT_RESYNC_HORIZONTAL_MOTION_DELTA_SQR) {
            return true;
        }
        return Math.abs(Mth.wrapDegrees(this.getYRot() - yaw)) >= CLIENT_RESYNC_YAW_DELTA
                || Math.abs(Mth.wrapDegrees(this.getXRot() - pitch)) >= CLIENT_RESYNC_PITCH_DELTA;
    }

    private void tickSwWeaponWarnings() {
        if (!this.usesSwControls()) return;
        for (Entity passenger : this.getPassengers()) {
            if (!(passenger instanceof ServerPlayer player)) continue;
            VehicleWeaponInfo weapon = this.selectedWeapon(player);
            if (weapon == null || !this.canUseSelectedWeapon(player, weapon)) continue;
            if (!this.hasEnergy(weapon.energyCost())) {
                player.sendSystemMessage(Component.translatable("hud.jeg.vehicle.not_enough_energy"), true);
            } else if (!this.selectedVehicleWeaponReloading(player)
                    && this.selectedVehicleWeaponAmmo(player) + this.selectedVehicleWeaponReserveAmmo(player) == 0) {
                var ammo = this.resolveAmmoItem(weapon.ammoId());
                if (ammo != null) player.sendSystemMessage(Component.translatable("hud.jeg.vehicle.need_ammo")
                        .append(Component.literal("[").append(new ItemStack(ammo).getHoverName()).append("]")
                                .withStyle(ChatFormatting.YELLOW)), true);
            }
        }
    }

    private void tickServerWeapon() {
        if (!this.hasVehicleWeapons()) {
            this.entityData.set(DATA_WEAPON_FIRING, false);
            this.entityData.set(DATA_ACTIVE_FIRE_WEAPON, -1);
            return;
        }
        if (this.fireCooldown > 0) {
            this.fireCooldown--;
        }
        this.aiFireCooldownByWeaponSlot.replaceAll((slot, cooldown) -> Math.max(0, cooldown - 1));
        this.aiFireCooldownByWeaponSlot.entrySet().removeIf(entry -> entry.getValue() <= 0);

        boolean[] anyFiring = {false};
        int[] activeFireWeaponSlot = {-1};
        LivingEntity shooter = this.weaponController();
        VehicleWeaponInfo selectedWeapon = shooter == null ? null : this.selectedWeapon(shooter);
        if (this.shouldLoopVehicleFireSound(shooter, selectedWeapon, this.weaponFireInput)) {
            anyFiring[0] = true;
            activeFireWeaponSlot[0] = this.selectedVehicleWeaponIndex(shooter);
        }
        if (this.tryFireVehicleWeapon(shooter, selectedWeapon, this.weaponFireInput, this.seekInput, -1)) {
            anyFiring[0] = true;
        }

        this.aiWeaponControlBySeat.entrySet().removeIf(entry -> {
            LivingEntity aiShooter = this.aiWeaponController(entry.getValue(), entry.getKey());
            if (aiShooter == null) {
                return true;
            }
            VehicleWeaponInfo aiWeapon = this.selectedWeapon(aiShooter);
            if (this.shouldLoopVehicleFireSound(aiShooter, aiWeapon, entry.getValue().fire())) {
                anyFiring[0] = true;
                activeFireWeaponSlot[0] = this.selectedVehicleWeaponIndex(aiShooter);
            }
            if (this.tryFireVehicleWeapon(aiShooter, aiWeapon, entry.getValue().fire(), entry.getValue().seek(), entry.getKey())) {
                anyFiring[0] = true;
            }
            return false;
        });
        this.entityData.set(DATA_WEAPON_FIRING, anyFiring[0]);
        this.entityData.set(DATA_ACTIVE_FIRE_WEAPON, activeFireWeaponSlot[0]);
    }

    private boolean tryFireVehicleWeapon(@Nullable LivingEntity shooter, @Nullable VehicleWeaponInfo selectedWeapon, boolean fireInput, boolean seekInput, int aiSeatIndex) {
        int selectedSlot = shooter == null ? -1 : this.selectedVehicleWeaponIndex(shooter);
        if (!fireInput || shooter == null || selectedWeapon == null || this.isWeaponReloading()) {
            return false;
        }
        if (this.weaponFireCooldown(selectedSlot, aiSeatIndex) > 0 || this.isTurretDamaged()) {
            return false;
        }
        VehicleWeaponInfo weapon = selectedWeapon;
        int shooterSeat = this.seatIndexForPassenger(shooter, this.getPassengers().indexOf(shooter));
        if (!weapon.usableBySeat(shooterSeat)) {
            return false;
        }
        GunStats stats = VehicleWeaponStats.get(weapon.weaponId());
        if (stats == null || !this.hasEnergy(weapon.energyCost())) {
            return false;
        }
        if (this.usesSharedVehicleReloadSystem(shooter)) {
            if (this.selectedWeaponLoadedAmmo(shooter) <= 0) {
                this.startWeaponReload(shooter);
                return false;
            }
        } else if (!this.hasAmmo(weapon.ammoId())) {
            return false;
        }
        var combatCycle = ttv.migami.jeg.vehicle.ai.EnemyVehicleCombat.applies(this, shooter)
                ? EnemyVehicleController.combatCycle(this) : null;
        if (!ttv.migami.jeg.vehicle.ai.EnemyVehicleCombat.allowShot(this, shooter, combatCycle)) return false;
        Vec3 direction = ttv.migami.jeg.vehicle.ai.EnemyVehicleCombat.shotDirection(this, shooter, this.weaponAimDirection(shooter), combatCycle);
        if (direction.lengthSqr() < 1.0E-4D || !this.consumeEnergy(weapon.energyCost())) {
            return false;
        }
        if (this.usesSharedVehicleReloadSystem(shooter)) {
            int slot = this.selectedVehicleWeaponIndex(shooter);
            this.setWeaponLoadedAmmo(slot, this.weaponLoadedAmmo(slot) - 1);
            this.syncSelectedWeaponAmmoState();
        } else if (!this.consumeAmmo(weapon.ammoId())) {
            return false;
        }
        if (this.vehicleData().defaults().vehicleType() == VehicleType.HELICOPTER || !this.shouldLoopVehicleFireSound(shooter, weapon, fireInput)) {
            this.playWeaponFireSound(weapon, stats);
        }
        if (weapon.guided()) {
            this.launchMissile(shooter, direction, stats, seekInput);
            this.setWeaponFireCooldown(selectedSlot, aiSeatIndex,
                    ttv.migami.jeg.vehicle.ai.EnemyVehicleCombat.fireDelay(this, shooter, stats.fireDelay(), combatCycle));
            ttv.migami.jeg.vehicle.ai.EnemyVehicleCombat.fired(this, shooter, combatCycle);
            return true;
        }
        Vec3 muzzle = this.weaponMuzzlePosition(weapon, direction, 1.15D, 0.9D);
        this.spawnVehicleMuzzleFlare(weapon, muzzle, direction);
        BulletEntity bullet = new BulletEntity(this.level(), shooter, stats, direction.scale(stats.projectileSpeed()));
        bullet.initialisePosition(muzzle);
        this.level().addFreshEntity(bullet);
        if (this.level() instanceof ServerLevel serverLevel) {
            bullet.sendTrailToClients(serverLevel);
        }
        this.setWeaponFireCooldown(selectedSlot, aiSeatIndex,
                ttv.migami.jeg.vehicle.ai.EnemyVehicleCombat.fireDelay(this, shooter, stats.fireDelay(), combatCycle));
        ttv.migami.jeg.vehicle.ai.EnemyVehicleCombat.fired(this, shooter, combatCycle);
        return true;
    }

    private int weaponFireCooldown(int selectedSlot, int aiSeatIndex) {
        if (aiSeatIndex < 0) {
            return this.fireCooldown;
        }
        return this.aiFireCooldownByWeaponSlot.getOrDefault(selectedSlot, 0);
    }

    private void setWeaponFireCooldown(int selectedSlot, int aiSeatIndex, int cooldown) {
        int value = Math.max(1, cooldown);
        if (aiSeatIndex < 0) {
            this.fireCooldown = value;
        } else {
            this.aiFireCooldownByWeaponSlot.put(selectedSlot, value);
        }
    }
    private void spawnVehicleMuzzleFlare(VehicleWeaponInfo weapon, Vec3 muzzle, Vec3 direction) {
        if (!(this.level() instanceof ServerLevel serverLevel) || direction.lengthSqr() < 1.0E-4D) {
            return;
        }
        String weaponPath = weapon.weaponId().getPath();
        if (weapon.guided() || weaponPath.contains("rocket") || weaponPath.contains("missile")) {
            this.spawnVehicleMuzzleFlareParticle(serverLevel, new CannonMuzzleFlareOption(1.0F, 0.86F, 0.55F, 6, 0.70F, 1, 0.10F), muzzle, direction, 3, 0.08D, 0.18D);
            this.spawnVehicleMuzzleFlareParticle(serverLevel, new CannonMuzzleFlareOption(0.55F, 0.45F, 0.4F, 18, 0.82F, 2, 0.025F), muzzle, direction, 1, 0.0D, 0.10D);
            return;
        }
        if (this.usesGunMuzzleFlash(weaponPath)) {
            this.spawnVehicleGunMuzzleFlash(serverLevel, muzzle, direction);
            return;
        }
        this.spawnVehicleMuzzleFlareParticle(serverLevel, new CannonMuzzleFlareOption(1.0F, 0.95F, 0.78F, 8, 0.70F, 1, 0.20F), muzzle, direction, 4, 0.10D, 0.30D);
        this.spawnVehicleMuzzleFlareParticle(serverLevel, new CannonMuzzleFlareOption(0.45F, 0.42F, 0.4F, 38, 0.88F, 2, 0.04F), muzzle, direction, 1, 0.0D, 0.14D);
    }

    private boolean usesGunMuzzleFlash(String weaponPath) {
        return weaponPath.contains("machine_gun")
                || weaponPath.contains("minigun")
                || weaponPath.equals("vehicle_coax_machine_gun")
                || weaponPath.equals("light_machine_gun");
    }

    private void spawnVehicleGunMuzzleFlash(ServerLevel level, Vec3 muzzle, Vec3 direction) {
        Vec3 forward = direction.normalize();
        level.sendParticles(ModParticleTypes.GUN_MUZZLE_FLASH.get(), muzzle.x, muzzle.y, muzzle.z, 0, forward.x, forward.y, forward.z, 0.12D);
    }

    private void spawnVehicleMuzzleFlareParticle(ServerLevel level, CannonMuzzleFlareOption option, Vec3 center, Vec3 direction, int count, double radius, double speed) {
        Vec3 forward = direction.normalize();
        Vec3 side = this.randomPerpendicular(forward).normalize();
        Vec3 up = forward.cross(side).normalize();
        int particleCount = Math.max(1, count);
        for (int i = 0; i < particleCount; i++) {
            double angle = 2.0D * Math.PI * i / particleCount;
            Vec3 offset = side.scale(Math.cos(angle) * radius).add(up.scale(Math.sin(angle) * radius));
            Vec3 pos = center.add(offset);
            Vec3 velocity = offset.lengthSqr() > 1.0E-6D ? offset.normalize().add(forward.scale(6.0D)) : forward.scale(6.0D);
            level.sendParticles(option, pos.x, pos.y, pos.z, 0, velocity.x, velocity.y, velocity.z, speed);
        }
    }

    private Vec3 randomPerpendicular(Vec3 direction) {
        Vec3 candidate = new Vec3(direction.y, -direction.x, 0.0D);
        if (candidate.lengthSqr() > 1.0E-4D) {
            return candidate;
        }
        return new Vec3(0.0D, direction.z, -direction.y);
    }

    private void playWeaponFireSound(VehicleWeaponInfo weapon, GunStats stats) {
        SoundEvent sound = VehicleSoundHelper.fireSound(this, weapon, stats);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), sound, SoundSource.PLAYERS, 7.5F, 1.0F);
    }

    private void playWeaponReloadSound(VehicleWeaponInfo weapon, @Nullable GunStats stats, boolean start) {
        if (stats == null) {
            return;
        }
        var sound = start ? stats.reloadStartSoundEvent() : stats.reloadEndSoundEvent().or(() -> stats.reloadLoadSoundEvent());
        sound.ifPresent(value -> this.level().playSound(null, this.getX(), this.getY(), this.getZ(), value, SoundSource.PLAYERS, 2.0F, 1.0F));
    }

    private boolean shouldLoopVehicleFireSound(@Nullable LivingEntity shooter, @Nullable VehicleWeaponInfo weapon, boolean fireInput) {
        if (this.vehicleData().defaults().vehicleType() == VehicleType.HELICOPTER
                || shooter == null
                || weapon == null
                || this.usesGunMuzzleFlash(weapon.weaponId().getPath())
                || !fireInput
                || this.isWeaponReloading()
                || this.isTurretDamaged()
                || !this.canUseSelectedWeapon(shooter, weapon)
                || weapon.guided()) {
            return false;
        }
        GunStats stats = VehicleWeaponStats.get(weapon.weaponId());
        if (stats == null || stats.fireDelay() > 4 || !this.hasEnergy(weapon.energyCost())) {
            return false;
        }
        if (this.usesSharedVehicleReloadSystem(shooter)) {
            return this.selectedWeaponLoadedAmmo(shooter) > 0;
        }
        return this.hasAmmo(weapon.ammoId());
    }

    private Vec3 weaponMuzzlePosition(VehicleWeaponInfo weapon, Vec3 direction, double fallbackForwardOffset, double fallbackHeight) {
        if (this.usesSwControls() && weapon.hasMuzzle()) {
            return this.swPosition(weapon.hudTransform(), new Vec3(weapon.muzzleX(), weapon.muzzleY(), weapon.muzzleZ()), 1.0F);
        }
        Vec3 articulatedMuzzle = this.articulatedWeaponMuzzlePosition(weapon);
        if (articulatedMuzzle != null) {
            return articulatedMuzzle;
        }
        if (weapon.hasMuzzle()) {
            Vec3 aim = direction.normalize();
            Vec3 side = new Vec3(aim.z, 0.0D, -aim.x);
            if (side.lengthSqr() < 1.0E-4D) {
                side = this.rotateLocalOffset(1.0D, 0.0D, 0.0D);
            } else {
                side = side.normalize();
            }
            return this.position()
                    .add(0.0D, weapon.muzzleY(), 0.0D)
                    .add(side.scale(weapon.muzzleX()))
                    .add(aim.scale(weapon.muzzleZ()));
        }
        return this.position().add(0.0D, fallbackHeight, 0.0D).add(direction.scale(fallbackForwardOffset));
    }

    @Nullable
    private Vec3 articulatedWeaponMuzzlePosition(VehicleWeaponInfo weapon) {
        if (!this.usesArticulatedTurretMuzzle(weapon)) {
            return null;
        }
        var turret = this.vehicleData().defaults().turret();
        return this.articulatedBarrelPosition(
                weapon.muzzleX() - turret.barrelX(),
                weapon.muzzleY() - turret.originY() - turret.barrelY(),
                weapon.muzzleZ() - turret.originZ() - turret.barrelZ(),
                1.0F
        );
    }

    private void tickMissileLock() {
        if (!this.hasVehicleWeapons()) {
            this.clearMissileLockState();
            return;
        }
        LivingEntity shooter = this.seekInput ? this.seekController() : null;
        VehicleWeaponInfo weapon = shooter == null ? null : this.selectedWeapon(shooter);
        Entity target = null;
        if (shooter != null && weapon != null && weapon.guided() && VehicleMissileProfile.get(weapon.weaponId()).usesLockOn()) {
            Vec3 direction = shooter.getViewVector(1.0F).normalize();
            if (direction.lengthSqr() >= 1.0E-4D) {
                target = this.findLookTarget(shooter, direction, this.seekRange(), this.seekMinDot(), VehicleMissileProfile.get(weapon.weaponId()));
            }
        }
        if (target == null) {
            this.clearMissileLockState();
            return;
        }

        int targetId = target.getId();
        int previousTargetId = this.entityData.get(DATA_MISSILE_LOCK_TARGET);
        int seekTicks = previousTargetId == targetId ? this.entityData.get(DATA_MISSILE_SEEK_TICKS) + 1 : 1;
        int seekTime = this.missileSeekTime();
        boolean locked = seekTicks >= seekTime;
        this.entityData.set(DATA_MISSILE_LOCK_TARGET, targetId);
        this.entityData.set(DATA_MISSILE_SEEK_TICKS, seekTicks);
        this.entityData.set(DATA_MISSILE_LOCKED, locked);
        if (this.shouldWarnSeekTarget() && locked && this.tickCount % VEHICLE_WARNING_SOUND_INTERVAL_TICKS == 0) {
            this.warnSeekTarget(target);
        }
    }

    private void clearMissileLockState() {
        this.entityData.set(DATA_MISSILE_LOCKED, false);
        this.entityData.set(DATA_MISSILE_LOCK_TARGET, -1);
        this.entityData.set(DATA_MISSILE_SEEK_TICKS, 0);
    }

    public static void warnEnemyAttack(Player target) {
        warnTarget(target, "message.jeg.vehicle.attack_warning", VehicleSoundHelper.lockedWarning(), 2.0F, 1.2F);
        if (target.getRootVehicle() instanceof VehicleEntity vehicle && hasRadarWarningSystem(vehicle)) {
            warnTarget(vehicle, "message.jeg.vehicle.attack_warning", VehicleSoundHelper.lockedWarning(), 2.0F, 1.2F);
        }
    }

    private void warnSeekTarget(Entity target) {
        this.warnTarget(target, "message.jeg.vehicle.lock_warning", VehicleSoundHelper.lockedWarning(), 14.0F, 1.7F);
    }

    public static boolean hasRadarWarningSystem(Entity target) {
        return target instanceof VehicleEntity vehicle && RADAR_WARNING_VEHICLES.contains(vehicle.vehicleDataId().getPath());
    }

    public static void warnIncomingMissileTarget(Entity target) {
        warnTarget(target, "message.jeg.vehicle.missile_warning", VehicleSoundHelper.missileWarning(), 14.0F, 1.0F);
    }

    private static Component warningMessage(String key, int tickCount) {
        ChatFormatting color = (tickCount / 10) % 2 == 0 ? ChatFormatting.RED : ChatFormatting.DARK_RED;
        return Component.translatable(key).withStyle(style -> style.withColor(color).withBold(true));
    }

    private static void warnTarget(Entity target, String messageKey, SoundEvent sound, float volume, float pitch) {
        if (target instanceof ServerPlayer player) {
            warnPlayer(player, warningMessage(messageKey, target.tickCount), sound, volume, pitch);
            return;
        }
        if (!hasRadarWarningSystem(target)) {
            return;
        }
        if (target instanceof VehicleEntity vehicle) {
            vehicle.showVehicleWarning(messageKey);
            vehicle.playVehicleWarningSound(messageKey, sound, volume, pitch);
            return;
        }
        target.level().playSound(
                null,
                target.getX(),
                target.getY(),
                target.getZ(),
                sound,
                SoundSource.PLAYERS,
                volume,
                pitch
        );
    }

    private void showVehicleWarning(String messageKey) {
        this.entityData.set(DATA_WARNING_MESSAGE, messageKey);
        this.entityData.set(DATA_WARNING_UNTIL_TICK, this.tickCount + VEHICLE_WARNING_DISPLAY_TICKS);
    }

    private void playVehicleWarningSound(String messageKey, SoundEvent sound, float volume, float pitch) {
        if (messageKey.equals(this.lastVehicleWarningSoundKey)
                && this.tickCount - this.lastVehicleWarningSoundTick < VEHICLE_WARNING_SOUND_INTERVAL_TICKS) {
            return;
        }
        this.lastVehicleWarningSoundKey = messageKey;
        this.lastVehicleWarningSoundTick = this.tickCount;
        this.level().playSound(
                null,
                this.getX(),
                this.getY(),
                this.getZ(),
                sound,
                SoundSource.PLAYERS,
                volume,
                pitch
        );
    }

    private static void warnPlayer(ServerPlayer player, Component message, SoundEvent sound, float volume, float pitch) {
        player.sendSystemMessage(message, true);
        playWarningSound(player, sound, volume, pitch);
    }

    private static void playWarningSound(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.level().playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                sound,
                SoundSource.PLAYERS,
                volume,
                pitch
        );
    }

    private void launchMissile(LivingEntity shooter, Vec3 direction, GunStats stats, boolean seekInput) {
        VehicleWeaponInfo weapon = this.selectedWeapon(shooter);
        if (weapon == null) {
            return;
        }
        Vec3 muzzle = this.weaponMuzzlePosition(weapon, direction, 1.25D, 0.95D);
        VehicleMissileProfile profile = VehicleMissileProfile.get(weapon.weaponId());
        Vec3 velocity = direction.scale(profile.maxSpeed() * 0.75D).add(this.getDeltaMovement().scale(0.15D));
        Entity target = null;
        if (profile.usesLockOn() && this.hasMissileLock() && this.missileLockTargetId() >= 0) {
            Entity locked = this.level().getEntity(this.missileLockTargetId());
            if (locked != null && locked.isAlive() && this.isValidMissileSeekCandidate(shooter, locked, profile)) {
                target = locked;
            }
        }
        this.level().addFreshEntity(new VehicleMissileEntity(this.level(), shooter, target, muzzle, velocity, weapon.weaponId()));
        this.spawnVehicleMuzzleFlare(weapon, muzzle, direction);
    }

    private Vec3 weaponAimDirection(LivingEntity shooter) {
        if (this.usesSwControls()) return this.vehicleHudShootDirection(shooter, 1.0F);
        Vec3 articulatedAim = this.articulatedWeaponAimDirection(shooter);
        if (articulatedAim != null) {
            return articulatedAim;
        }
        Vec3 zoomAim = this.weaponZoomAimDirection(shooter);
        if (zoomAim != null) {
            return zoomAim;
        }
        return Vec3.directionFromRotation(this.weaponPitch(shooter), shooter.getYRot()).normalize();
    }

    @Nullable
    private Vec3 articulatedWeaponAimDirection(LivingEntity shooter) {
        if (!this.usesArticulatedTurretAim(shooter)) {
            return null;
        }
        return this.articulatedBarrelDirection(1.0F).normalize();
    }

    @Nullable
    private Vec3 weaponZoomAimDirection(LivingEntity shooter) {
        if (!this.level().isClientSide()
                || !clientVehicleStateMatches(this.getId())
                || !clientZoomDown()) {
            return null;
        }
        VehicleWeaponInfo weapon = this.selectedWeapon(shooter);
        if (weapon == null || !this.canUseSelectedWeapon(shooter, weapon)) {
            return null;
        }
        Vec3 muzzle = this.weaponMuzzlePosition(weapon, Vec3.directionFromRotation(this.weaponPitch(shooter), shooter.getYRot()), 1.25D, 0.95D);
        Vec3 camera = this.cameraPositionFor(shooter, 1.0F);
        Vec3 direction = muzzle.subtract(camera);
        return direction.lengthSqr() < 1.0E-4D ? null : direction.normalize();
    }

    private float weaponPitch(LivingEntity shooter) {
        if (this.usesSwControls()) {
            SeatInfo seat = this.seatForPassenger(shooter, this.getPassengers().indexOf(shooter));
            return MthCompat.clamp(shooter.getXRot(), -seat.maxPitch(), -seat.minPitch());
        }
        SeatInfo seat = this.seatForPassenger(shooter, this.getPassengers().indexOf(shooter));
        return MthCompat.clamp(shooter.getXRot(), seat.minPitch(), seat.maxPitch());
    }

    @Nullable
    private LivingEntity weaponController() {
        Entity controller = this.weaponControllerId < 0 ? this.getControllingPassenger() : this.level().getEntity(this.weaponControllerId);
        if (controller instanceof LivingEntity living && living.getVehicle() == this) {
            return living;
        }
        this.weaponControllerId = -1;
        this.weaponFireInput = false;
        this.entityData.set(DATA_WEAPON_FIRING, false);
        this.entityData.set(DATA_ACTIVE_FIRE_WEAPON, -1);
        return null;
    }

    @Nullable
    private LivingEntity aiWeaponController(AiWeaponControl control, int seatIndex) {
        Entity controller = this.level().getEntity(control.entityId());
        if (controller instanceof LivingEntity living && living.getVehicle() == this && this.getSeatIndex(living) == seatIndex) {
            return living;
        }
        return null;
    }

    @Nullable
    private LivingEntity seekController() {
        Entity controller = this.seekControllerId < 0 ? null : this.level().getEntity(this.seekControllerId);
        VehicleWeaponInfo weapon = controller instanceof LivingEntity living ? this.selectedWeapon(living) : null;
        if (weapon != null && controller instanceof LivingEntity living && living.getVehicle() == this && this.canUseSelectedWeapon(living, weapon)) {
            return living;
        }
        this.seekControllerId = -1;
        this.seekInput = false;
        return null;
    }

    @Nullable
    private Entity findLookTarget(LivingEntity shooter, Vec3 direction, double range, double minDot, VehicleMissileProfile profile) {
        Vec3 eye = shooter.getEyePosition();
        Entity bestTarget = null;
        double bestScore = minDot;
        for (Entity candidate : this.level().getEntities(this, this.getBoundingBox().inflate(range), candidate -> {
            if (candidate instanceof VehicleDecoyEntity decoy) {
                // Flares can be locked; smoke screens only block, they are not lock targets.
                return !decoy.isSmokeDecoy();
            }
            return profile.canLock(candidate, shooter, this);
        })) {
            if (!candidate.isAlive()) {
                continue;
            }
            Vec3 targetCenter = candidate instanceof LivingEntity living
                    ? living.getEyePosition()
                    : candidate.position().add(0.0D, candidate.getBbHeight() * 0.5D, 0.0D);
            Vec3 toTarget = targetCenter.subtract(eye);
            double distance = toTarget.length();
            if (distance <= 0.0D || distance > range) {
                continue;
            }
            double dot = toTarget.normalize().dot(direction);
            if (dot > bestScore && this.canSeeMissileTarget(eye, targetCenter, candidate)) {
                bestScore = dot;
                bestTarget = candidate;
            }
        }
        return bestTarget;
    }

    private boolean canSeeMissileTarget(Vec3 eye, Vec3 targetCenter, Entity candidate) {
        // Smoke blocks lock for every non-flare candidate (living, vehicles, etc.).
        if (ttv.migami.jeg.util.SmokeUtil.isSmokeBlockingLock(this.level(), eye, candidate)) {
            return false;
        }
        HitResult hit = this.level().clip(new ClipContext(eye, targetCenter, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return hit.getType() == HitResult.Type.MISS;
    }

    private double seekRange() {
        SeekInfo seek = this.vehicleData().defaults().seek();
        return seek.range() > 0.0D ? seek.range() : DEFAULT_SEEK_RANGE;
    }

    private double seekMinDot() {
        SeekInfo seek = this.vehicleData().defaults().seek();
        return seek.angle() > 0.0D ? Math.cos(Math.toRadians(seek.angle())) : DEFAULT_SEEK_MIN_DOT;
    }

    private boolean shouldWarnSeekTarget() {
        SeekInfo seek = this.vehicleData().defaults().seek();
        return seek.warnsTarget() || seek == SeekInfo.NONE;
    }

    private void tickDecoyCooldown() {
        if (this.decoyCooldown > 0) {
            this.decoyCooldown--;
        }
    }

    private void tickPendingFlareDecoys() {
        if (this.pendingFlareBurstTicks < 0) {
            return;
        }
        this.pendingFlareBurstTicks--;
        if (this.pendingFlareBurstTicks >= 0 && this.pendingFlareBurstTicks % FLARE_BURST_INTERVAL_TICKS == 0) {
            this.shootFlareDecoyPair(false);
        }
        if (this.pendingFlareBurstTicks <= 0) {
            this.pendingFlareBurstTicks = -1;
        }
    }

    private void tickRammingDamage() {
        if (this.ramDamageCooldown > 0) {
            this.ramDamageCooldown--;
            return;
        }
        CollisionLevel collisionLevel = this.vehicleData().defaults().collisionLevel();
        if (collisionLevel == CollisionLevel.NONE) {
            return;
        }
        VehicleType type = this.vehicleData().defaults().vehicleType();
        Vec3 movement = this.getDeltaMovement();
        double speed = type == VehicleType.HELICOPTER
                ? Math.max(movement.length(), Math.sqrt((this.getX() - this.xo) * (this.getX() - this.xo) + (this.getY() - this.yo) * (this.getY() - this.yo) + (this.getZ() - this.zo) * (this.getZ() - this.zo)))
                : movement.horizontalDistance();
        if (speed < RAM_DAMAGE_MIN_SPEED) {
            return;
        }
        float damage = this.ramDamageAmount(collisionLevel, speed);
        if (damage <= 0.0F) {
            return;
        }
        boolean damaged = false;
        for (LivingEntity target : this.level().getEntitiesOfClass(LivingEntity.class, VehicleGeometry.bounds(this).inflate(0.25D, 0.15D, 0.25D))) {
            if (!target.isAlive() || target.getVehicle() == this) {
                continue;
            }
            if (this.usesCustomObbEntityCollision() && !VehicleGeometry.intersects(this, target.getBoundingBox())) {
                continue;
            }
            DamageSource source = this.vehicleStrikeDamageSource();
            float hitDamage = this.vehicleData().defaults().damageProfile().superbWarfare()
                    ? (float) (80 * Math.pow(Math.max(0, speed - .3D), 2) * MthCompat.clamp(this.getBoundingBox().getSize() / target.getBoundingBox().getSize(), .25D, 4.0D)) : damage;
            target.hurt(source, hitDamage);
            GunnerFriendlyFireEvents.clearFriendlyVehicleStrikeTargetAfterDamage(target, source);
            damaged = true;
        }
        for (VehicleEntity target : this.level().getEntitiesOfClass(VehicleEntity.class, VehicleGeometry.bounds(this).inflate(10.0D))) {
            if (target == this || target.isRemoved()
                    || target.vehicleData().defaults().collisionLevel() == CollisionLevel.NONE) {
                continue;
            }
            if (!VehicleGeometry.intersects(this, target)) {
                continue;
            }
            double relativeSpeed = this.vehicleRelativeCollisionSpeed(target);
            if (relativeSpeed < VEHICLE_COLLISION_MIN_RELATIVE_SPEED) {
                continue;
            }
            if (this.damageVehicleEntityCollision(target, relativeSpeed)) {
                damaged = true;
            }
            if (relativeSpeed >= VEHICLE_IMPACT_FEEDBACK_MIN_SPEED) {
                this.playVehicleStrikeSound();
            }
        }
        if (damaged) {
            this.ramDamageCooldown = RAM_DAMAGE_COOLDOWN_TICKS;
        }
    }

    private double vehicleRelativeCollisionSpeed(VehicleEntity other) {
        return this.vehicleRelativeCollisionSpeed(other, this.getDeltaMovement(), other.getDeltaMovement());
    }

    private double vehicleRelativeCollisionSpeed(VehicleEntity other, Vec3 selfMovement, Vec3 otherMovement) {
        Vec3 relative = selfMovement.subtract(otherMovement);
        VehicleType type = this.vehicleData().defaults().vehicleType();
        VehicleType otherType = other.vehicleData().defaults().vehicleType();
        if (type == VehicleType.HELICOPTER || type == VehicleType.AIRCRAFT || otherType == VehicleType.HELICOPTER || otherType == VehicleType.AIRCRAFT) {
            return relative.length();
        }
        return relative.horizontalDistance();
    }

    private boolean damageVehicleEntityCollision(VehicleEntity target, double relativeSpeed) {
        if (relativeSpeed < VEHICLE_COLLISION_MIN_RELATIVE_SPEED) {
            return false;
        }
        if (!this.vehicleData().defaults().damageProfile().superbWarfare() && this.applyFatalHelicopterVehicleEntityImpact(target)) {
            return true;
        }
        boolean sw = this.vehicleData().defaults().damageProfile().superbWarfare();
        double impact = Math.max(0.0D, relativeSpeed - .3D);
        float targetDamage = sw ? (float) (60 * impact * impact) : this.vehicleImpactDamage(relativeSpeed, 0.0D);
        float selfDamage = sw ? (float) (40 * impact * impact * MthCompat.clamp(target.vehicleData().defaults().damageProfile().mass()
                / this.vehicleData().defaults().damageProfile().mass(), .25F, 4.0F))
                : this.vehicleImpactDamage(relativeSpeed, 0.0D) * VEHICLE_COLLISION_SELF_DAMAGE_MULTIPLIER;
        boolean targetDamaged = targetDamage > 0.0F && target.hurtVehicleStrikeWithArmor(this.vehicleStrikeDamageSource(), targetDamage);
        boolean selfDamaged = selfDamage > 0.0F && this.hurtVehicleStrikeWithArmor(target.vehicleStrikeDamageSource(), selfDamage);
        if (targetDamaged || selfDamaged) {
            target.ramDamageCooldown = RAM_DAMAGE_COOLDOWN_TICKS;
            this.ramDamageCooldown = RAM_DAMAGE_COOLDOWN_TICKS;
            return true;
        }
        return false;
    }

    private boolean applyFatalHelicopterVehicleEntityImpact(VehicleEntity target) {
        boolean damaged = false;
        if (this.vehicleData().defaults().vehicleType() == VehicleType.HELICOPTER
                && this.lastTickSpeed >= HELICOPTER_FATAL_IMPACT_SPEED) {
            damaged |= this.hurtVehicleIgnoringArmor(target.vehicleStrikeDamageSource(), this.maxVehicleHealth() + 1.0F);
        }
        if (target.vehicleData().defaults().vehicleType() == VehicleType.HELICOPTER
                && target.lastTickSpeed >= HELICOPTER_FATAL_IMPACT_SPEED) {
            damaged |= target.hurtVehicleIgnoringArmor(this.vehicleStrikeDamageSource(), target.maxVehicleHealth() + 1.0F);
        }
        if (damaged) {
            target.ramDamageCooldown = RAM_DAMAGE_COOLDOWN_TICKS;
            this.ramDamageCooldown = RAM_DAMAGE_COOLDOWN_TICKS;
        }
        return damaged;
    }

    private void tickVehicleEntityCollisionResolution() {
        if (this.noPhysics
                || this.isRemoved()
                || this.vehicleData().defaults().collisionLevel() == CollisionLevel.NONE) {
            return;
        }
        for (VehicleEntity target : this.level().getEntitiesOfClass(VehicleEntity.class, VehicleGeometry.bounds(this).inflate(10.0D))) {
            if (target == this || target.isRemoved() || target.noPhysics || this.getId() >= target.getId()
                    || target.vehicleData().defaults().collisionLevel() == CollisionLevel.NONE) {
                continue;
            }
            Vec3 correction = this.vehicleEntityCollisionCorrection(target);
            if (correction == null || correction.lengthSqr() <= 1.0E-8D) {
                continue;
            }
            this.applyVehicleEntityCollisionCorrection(target, correction);
        }
    }

    @Nullable
    private Vec3 vehicleEntityCollisionCorrection(VehicleEntity target) {
        return VehicleGeometry.correction(this, target);
    }

    private boolean vehicleEntityCollisionIntersects(VehicleEntity target) {
        return VehicleGeometry.intersects(this, target);
    }

    @Nullable
    private Vec3 aabbVehicleCollisionCorrection(VehicleEntity target) {
        AABB self = this.getBoundingBox();
        AABB other = target.getBoundingBox();
        double overlapX = Math.min(self.maxX, other.maxX) - Math.max(self.minX, other.minX);
        double overlapY = Math.min(self.maxY, other.maxY) - Math.max(self.minY, other.minY);
        double overlapZ = Math.min(self.maxZ, other.maxZ) - Math.max(self.minZ, other.minZ);
        if (overlapX <= 0.0D || overlapY <= 0.0D || overlapZ <= 0.0D) {
            return null;
        }
        double centerX = (other.minX + other.maxX) * 0.5D - (self.minX + self.maxX) * 0.5D;
        double centerZ = (other.minZ + other.maxZ) * 0.5D - (self.minZ + self.maxZ) * 0.5D;
        if (overlapX < overlapZ) {
            return new Vec3((centerX >= 0.0D ? 1.0D : -1.0D) * (overlapX + OBB_ENTITY_COLLISION_EPSILON), 0.0D, 0.0D);
        }
        return new Vec3(0.0D, 0.0D, (centerZ >= 0.0D ? 1.0D : -1.0D) * (overlapZ + OBB_ENTITY_COLLISION_EPSILON));
    }

    private void applyVehicleEntityCollisionCorrection(VehicleEntity target, Vec3 correction) {
        this.stopVehicleEntitySqueezeVelocity(target, correction);
    }

    private void stopVehicleEntitySqueezeVelocity(VehicleEntity target, Vec3 correction) {
        Vec3 horizontal = new Vec3(correction.x(), 0.0D, correction.z());
        if (horizontal.lengthSqr() <= 1.0E-8D) {
            return;
        }
        Vec3 normal = horizontal.normalize();
        double selfAlong = this.getDeltaMovement().dot(normal);
        double targetAlong = target.getDeltaMovement().dot(normal);
        double closingSpeed = selfAlong - targetAlong;
        if (closingSpeed <= 0.0D) {
            return;
        }
        if (closingSpeed >= VEHICLE_IMPACT_FEEDBACK_MIN_SPEED) {
            this.playVehicleStrikeSound();
            this.enginePower *= 0.8D;
            target.enginePower *= 0.8D;
        }
        if (selfAlong > 0.0D) {
            this.setDeltaMovement(this.getDeltaMovement().subtract(normal.scale(selfAlong)));
            this.syncVelocity = true;
        }
        if (targetAlong < 0.0D) {
            target.setDeltaMovement(target.getDeltaMovement().subtract(normal.scale(targetAlong)));
            target.syncVelocity = true;
        }
        NetworkHandler.broadcastForcedVehicleState(this);
        NetworkHandler.broadcastForcedVehicleState(target);
    }

    private double vehicleCollisionMass() {
        double levelWeight = switch (this.vehicleData().defaults().collisionLevel()) {
            case LIGHT -> 0.8D;
            case MEDIUM -> 1.0D;
            case HEAVY -> 1.35D;
            case NONE -> 0.6D;
        };
        return Math.max(1.0D, this.vehicleData().defaults().maxHealth() * levelWeight);
    }

    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        this.preExplosionKnockbackVelocity = this.getDeltaMovement();
        this.preExplosionKnockbackTick = this.tickCount;
        return false;
    }

    @Override
    public void onExplosionHit(Entity source) {
        Vec3 before = this.preExplosionKnockbackTick == this.tickCount ? this.preExplosionKnockbackVelocity : null;
        this.preExplosionKnockbackVelocity = null;
        this.preExplosionKnockbackTick = -1;
        if (before == null) {
            return;
        }
        Vec3 impulse = this.getDeltaMovement().subtract(before);
        double scale = MthCompat.clamp(VEHICLE_EXPLOSION_KNOCKBACK_REFERENCE_MASS / this.vehicleCollisionMass(),
                VEHICLE_EXPLOSION_KNOCKBACK_MIN_SCALE,
                VEHICLE_EXPLOSION_KNOCKBACK_MAX_SCALE);
        this.setDeltaMovement(before.add(impulse.scale(scale)));
        this.syncVelocity = true;
    }

    private void tickObbEntityCollisionSupport() {
        if (!this.usesCustomObbEntityCollision()
                || this.noPhysics
                || this.isRemoved()) {
            return;
        }
        Entity localPlayer = this.level().isClientSide() ? localClientPlayer() : null;
        for (Entity entity : this.level().getEntities(this, VehicleGeometry.bounds(this).inflate(0.35D), this::canSupportWithObbCollision)) {
            if (this.level().isClientSide() && entity != localPlayer) {
                continue;
            }
            Vec3 correction = VehicleGeometry.correction(this, entity.getBoundingBox());
            if (correction == null) {
                continue;
            }
            entity.setPos(entity.position().add(correction));
            if (correction.y > 0.0D) {
                entity.setDeltaMovement(entity.getDeltaMovement().x * 0.2D, Math.max(entity.getDeltaMovement().y, 0.0D), entity.getDeltaMovement().z * 0.2D);
                entity.setOnGround(true);
                entity.fallDistance = 0.0F;
            } else {
                entity.setDeltaMovement(entity.getDeltaMovement().multiply(0.2D, 0.2D, 0.2D));
            }
            entity.needsSync = true;
        }
    }

    private boolean canSupportWithObbCollision(Entity entity) {
        return entity.isAlive()
                && entity.isPushable()
                && !entity.noPhysics
                && entity.getVehicle() == null
                && !this.hasPassenger(entity)
                && !(entity instanceof Player player && player.isSpectator());
    }

    @Nullable
    private ObbCollisionCorrection obbCollisionCorrection(AABB entityBox) {
        LocalBounds entityBounds = this.toLocalBounds(entityBox);
        ObbCollisionCorrection best = null;
        for (OBBInfo.Box box : this.vehicleData().defaults().obb().boxes()) {
            double boxMinX = box.x() - box.halfWidth();
            double boxMaxX = box.x() + box.halfWidth();
            double boxMinY = box.y() - box.halfHeight();
            double boxMaxY = box.y() + box.halfHeight();
            double boxMinZ = box.z() - box.halfDepth();
            double boxMaxZ = box.z() + box.halfDepth();
            double overlapX = Math.min(entityBounds.maxX(), boxMaxX) - Math.max(entityBounds.minX(), boxMinX);
            double overlapY = Math.min(entityBounds.maxY(), boxMaxY) - Math.max(entityBounds.minY(), boxMinY);
            double overlapZ = Math.min(entityBounds.maxZ(), boxMaxZ) - Math.max(entityBounds.minZ(), boxMinZ);
            if (overlapX <= 0.0D || overlapY <= 0.0D || overlapZ <= 0.0D) {
                continue;
            }
            double entityCenterX = (entityBounds.minX() + entityBounds.maxX()) * 0.5D;
            double entityCenterZ = (entityBounds.minZ() + entityBounds.maxZ()) * 0.5D;
            Vec3 localCorrection;
            double depth;
            if (entityBounds.minY() >= boxMaxY - 0.35D && overlapY <= Math.min(overlapX, overlapZ) + 0.2D) {
                depth = overlapY + OBB_ENTITY_COLLISION_EPSILON;
                localCorrection = new Vec3(0.0D, depth, 0.0D);
            } else if (overlapX < overlapZ) {
                double direction = entityCenterX >= box.x() ? 1.0D : -1.0D;
                depth = overlapX + OBB_ENTITY_COLLISION_EPSILON;
                localCorrection = new Vec3(direction * depth, 0.0D, 0.0D);
            } else {
                double direction = entityCenterZ >= box.z() ? 1.0D : -1.0D;
                depth = overlapZ + OBB_ENTITY_COLLISION_EPSILON;
                localCorrection = new Vec3(0.0D, 0.0D, direction * depth);
            }
            Vec3 worldCorrection = this.rotateLocalOffset(localCorrection.x, localCorrection.y, localCorrection.z);
            if (best == null || depth < best.depth()) {
                best = new ObbCollisionCorrection(worldCorrection, depth);
            }
        }
        return best;
    }

    private LocalBounds toLocalBounds(AABB box) {
        double minX = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY;
        double maxZ = Double.NEGATIVE_INFINITY;
        double[] xs = {box.minX, box.maxX};
        double[] ys = {box.minY, box.maxY};
        double[] zs = {box.minZ, box.maxZ};
        for (double x : xs) {
            for (double y : ys) {
                for (double z : zs) {
                    Vec3 local = this.toLocalVehicleSpace(new Vec3(x, y, z));
                    minX = Math.min(minX, local.x);
                    maxX = Math.max(maxX, local.x);
                    minY = Math.min(minY, local.y);
                    maxY = Math.max(maxY, local.y);
                    minZ = Math.min(minZ, local.z);
                    maxZ = Math.max(maxZ, local.z);
                }
            }
        }
        return new LocalBounds(minX, maxX, minY, maxY, minZ, maxZ);
    }

    private void tickHelicopterRotorGroundDamage() {
        if (this.vehicleData().defaults().vehicleType() != VehicleType.HELICOPTER
                || this.onGround()
                || this.propellerSpeed() < HELICOPTER_ROTOR_DAMAGE_MIN_SPEED) {
            return;
        }
        if (this.isUpperMainRotorTouchingGround()) {
            this.hurtVehicleIgnoringArmor(this.vehicleStrikeDamageSource(), HELICOPTER_ROTOR_GROUND_DAMAGE);
        }
    }

    private boolean isUpperMainRotorTouchingGround() {
        RotorContactInfo rotor = this.upperMainRotorContactInfo();
        if (rotor.radius() <= 0.0D) {
            return false;
        }
        if (this.rotorSampleIntersectsBlock(rotor.centerX(), rotor.centerY(), rotor.centerZ())) {
            return true;
        }
        for (int ring = 1; ring <= 4; ring++) {
            double radius = rotor.radius() * ring / 4.0D;
            int samples = ring * 12;
            for (int sample = 0; sample < samples; sample++) {
                double angle = Math.PI * 2.0D * sample / samples;
                double localX = rotor.centerX() + Math.cos(angle) * radius;
                double localZ = rotor.centerZ() + Math.sin(angle) * radius;
                if (this.rotorSampleIntersectsBlock(localX, rotor.centerY(), localZ)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean rotorSampleIntersectsBlock(double localX, double localY, double localZ) {
        Vec3 world = this.position().add(this.rotateLocalOffsetWithPose(localX, localY, localZ, 1.0F));
        AABB sampleBox = new AABB(
                world.x - HELICOPTER_ROTOR_CONTACT_SAMPLE_RADIUS,
                world.y - HELICOPTER_ROTOR_CONTACT_SAMPLE_RADIUS,
                world.z - HELICOPTER_ROTOR_CONTACT_SAMPLE_RADIUS,
                world.x + HELICOPTER_ROTOR_CONTACT_SAMPLE_RADIUS,
                world.y + HELICOPTER_ROTOR_CONTACT_SAMPLE_RADIUS,
                world.z + HELICOPTER_ROTOR_CONTACT_SAMPLE_RADIUS
        );
        return this.intersectsBlockCollision(sampleBox);
    }

    private boolean intersectsBlockCollision(AABB box) {
        VoxelShape boxShape = Shapes.create(box);
        int minX = Mth.floor(box.minX);
        int minY = Mth.floor(box.minY);
        int minZ = Mth.floor(box.minZ);
        int maxX = Mth.floor(box.maxX - 1.0E-7D);
        int maxY = Mth.floor(box.maxY - 1.0E-7D);
        int maxZ = Mth.floor(box.maxZ - 1.0E-7D);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    pos.set(x, y, z);
                    BlockState state = this.level().getBlockState(pos);
                    if (state.isAir()) {
                        continue;
                    }
                    VoxelShape collision = state.getCollisionShape(this.level(), pos);
                    if (collision.isEmpty()
                            || !collision.bounds().move(pos.getX(), pos.getY(), pos.getZ()).intersects(box)
                            || !Shapes.joinIsNotEmpty(collision.move(pos.getX(), pos.getY(), pos.getZ()), boxShape, BooleanOp.AND)) {
                        continue;
                    }
                    return true;
                }
            }
        }
        return false;
    }

    private RotorContactInfo upperMainRotorContactInfo() {
        return switch (this.vehicleDataId().getPath()) {
            case "ah6" -> new RotorContactInfo(0.0D, 56.64911D / 16.0D, 0.0D, 5.5D);
            case "mi28" -> new RotorContactInfo(0.0D, 61.215D / 16.0D, -3.8046D / 16.0D, 8.85D);
            default -> new RotorContactInfo(0.0D, 18.0D / 16.0D, -2.0D / 16.0D, 2.0D);
        };
    }

    private float ramDamageAmount(CollisionLevel collisionLevel, double speed) {
        float baseDamage = switch (collisionLevel) {
            case LIGHT -> 3.0F;
            case MEDIUM -> 5.0F;
            case HEAVY -> 8.0F;
            case NONE -> 0.0F;
        };
        if (this.vehicleData().defaults().vehicleType() == VehicleType.HELICOPTER) {
            return baseDamage * (float) MthCompat.clamp((speed - 0.12D) / 0.18D, 0.6D, 3.0D);
        }
        return baseDamage * (float) MthCompat.clamp(speed / 0.35D, 0.35D, 1.5D);
    }

    private void tryDeployDecoy(ServerPlayer player) {
        if (this.decoyCooldown > 0) {
            return;
        }
        if (!this.hasBuiltInDecoy() && !this.consumeAmmo(FLARE_AMMO)) {
            return;
        }
        if (this.shouldDeploySmokeDecoy()) {
            if (this.deploySmokeDecoys()) {
                GameplayActions.action(player, "decoy", this.vehicleDataId());
                this.decoyCooldown = LAND_DECOY_COOLDOWN_TICKS;
            }
            return;
        }
        if (this.shootFlareDecoyPair(true)) {
            GameplayActions.action(player, "decoy", this.vehicleDataId());
            this.pendingFlareBurstTicks = FLARE_BURST_LAST_DELAY_TICKS;
            this.decoyCooldown = FLARE_DECOY_COOLDOWN_TICKS;
        }
    }

    private boolean shouldDeploySmokeDecoy() {
        VehicleType type = this.vehicleData().defaults().vehicleType();
        return this.hasBuiltInDecoy() && type != VehicleType.HELICOPTER && type != VehicleType.AIRCRAFT;
    }

    private boolean deploySmokeDecoys() {
        Vec3 forward = this.smokeDecoyForward();
        Vec3 position = this.position().add(0.0D, this.getBbHeight(), 0.0D);
        boolean deployed = false;
        for (int index = 0; index < 8; index++) {
            float yaw = (float) Math.toRadians(-78.75D + 22.5D * index);
            Vec3 direction = forward.yRot(yaw);
            deployed |= this.level().addFreshEntity(VehicleDecoyEntity.smoke(this.level(), this, position, direction, 4.0F, 8.0F));
        }
        if (deployed) {
            this.level().playSound(null, this, SoundEvents.FIRE_EXTINGUISH, this.getSoundSource(), 1.0F, 1.0F);
        }
        return deployed;
    }

    /** Horizontal turret facing. Gun elevation and free-look pitch must not dump the screen into the ground. */
    private Vec3 smokeDecoyForward() {
        Vec3 aim = this.vehicleData().defaults().turret().enabled()
                ? this.articulatedBarrelDirection(1.0F)
                : this.rotateLocalOffsetByYaw(0.0D, 0.0D, 1.0D, this.getYRot());
        Vec3 flat = new Vec3(aim.x, 0.0D, aim.z);
        if (flat.lengthSqr() < 1.0E-6D) {
            return this.rotateLocalOffsetByYaw(0.0D, 0.0D, 1.0D, this.getYRot());
        }
        return flat.normalize();
    }

    private boolean shootFlareDecoyPair(boolean first) {
        Vec3 position = this.position().add(this.getDeltaMovement()).add(0.0D, 0.5D, 0.0D);
        boolean firstSpawned = this.shootFlareDecoy(position, this.rotateLocalOffsetWithPose(1.0D, -0.2D, 0.6D, 1.0F), first);
        boolean secondSpawned = this.shootFlareDecoy(position, this.rotateLocalOffsetWithPose(-1.0D, -0.2D, 0.6D, 1.0F), first);
        return firstSpawned || secondSpawned;
    }

    private boolean shootFlareDecoy(Vec3 position, Vec3 direction, boolean first) {
        if (direction.lengthSqr() < 1.0E-4D) {
            return false;
        }
        float velocity = (float) (this.getDeltaMovement().length() * 0.3D + 0.7D);
        boolean deployed = this.level().addFreshEntity(VehicleDecoyEntity.flare(this.level(), this, position, direction.normalize(), velocity, 8.0F));
        if (deployed) {
            this.level().playSound(null, this, first ? SoundEvents.FIREWORK_ROCKET_LAUNCH : SoundEvents.FIRECHARGE_USE, this.getSoundSource(), 2.0F, 1.0F);
        }
        return deployed;
    }

    private void tickInventoryEnergyRecharge() {
        if (this.maxVehicleEnergy() <= 0 || this.vehicleEnergy() >= this.maxVehicleEnergy()) {
            return;
        }
        this.energyRechargeTick++;
        if (this.energyRechargeTick < ENERGY_RECHARGE_INTERVAL) {
            return;
        }
        this.energyRechargeTick = 0;
        if (this.consumeInventoryItem(net.minecraft.world.item.Items.REDSTONE, 1)) {
            this.entityData.set(DATA_ENERGY, Math.min(this.maxVehicleEnergy(), this.vehicleEnergy() + REDSTONE_ENERGY_VALUE));
        }
    }

    private boolean consumeInventoryItem(Item item, int count) {
        int remaining = count;
        for (int slot = 0; slot < this.inventory.getContainerSize() && remaining > 0; slot++) {
            ItemStack stack = this.inventory.getItem(slot);
            if (!stack.is(item)) {
                continue;
            }
            int removed = Math.min(remaining, stack.getCount());
            stack.shrink(removed);
            if (stack.isEmpty()) {
                this.inventory.setItem(slot, ItemStack.EMPTY);
            }
            remaining -= removed;
        }
        if (remaining == 0) {
            this.inventory.setChanged();
            return true;
        }
        return false;
    }

    private boolean selectWeaponSlot(Player player, int slot) {
        var weapons = this.vehicleData().defaults().weapons();
        if (slot < 0 || slot >= weapons.size()) {
            return false;
        }
        int seatIndex = this.seatIndexForPassenger(player, this.getPassengers().indexOf(player));
        if (!weapons.get(slot).usableBySeat(seatIndex)) {
            return false;
        }
        if (slot == this.selectedVehicleWeaponIndexForSeat(seatIndex)) {
            this.setSelectedWeaponSlotForSeat(seatIndex, slot);
            if (slot != this.selectedVehicleWeaponIndex()) {
                this.entityData.set(DATA_SELECTED_WEAPON, slot);
                if (this.level().isClientSide()) {
                    this.syncPerSeatSelectedWeaponState();
                } else {
                    this.syncSelectedWeaponAmmoState();
                }
            }
            return false;
        }
        if (!this.level().isClientSide()) {
            this.cancelWeaponReload();
        }
        this.entityData.set(DATA_SELECTED_WEAPON, slot);
        this.setSelectedWeaponSlotForSeat(seatIndex, slot);
        if (this.level().isClientSide()) {
            this.syncPerSeatSelectedWeaponState();
        } else {
            this.syncSelectedWeaponAmmoState();
        }
        return true;
    }

    private void selectFallbackWeaponFor(Player player, VehicleInput input) {
        if (!this.hasVehicleWeapons() || !this.shouldFallbackSelectWeapon(player, input)) {
            return;
        }
        int fallbackIndex = this.getPassengers().indexOf(player);
        if (fallbackIndex < 0) {
            return;
        }
        int selectedWeapon = this.selectedVehicleWeaponIndexForSeat(this.seatIndexForPassenger(player, fallbackIndex));
        if (selectedWeapon >= 0 && selectedWeapon != this.selectedVehicleWeaponIndex()) {
            this.selectWeaponSlot(player, selectedWeapon);
        }
    }

    private boolean shouldFallbackSelectWeapon(Player player, VehicleInput input) {
        int fallbackIndex = this.getPassengers().indexOf(player);
        if (fallbackIndex < 0 || !this.hasWeaponUsableBySeat(this.seatIndexForPassenger(player, fallbackIndex))) {
            return false;
        }
        return input.fire()
                || input.reload()
                || input.seekTarget();
    }

    private int countRifleAmmo() {
        return this.countAmmo(RIFLE_AMMO);
    }

    private int countAmmo(Identifier ammoId) {
        Item ammo = this.resolveAmmoItem(ammoId);
        if (ammo == null) {
            return 0;
        }
        int count = 0;
        for (int slot = 0; slot < this.inventory.getContainerSize(); slot++) {
            ItemStack stack = this.inventory.getItem(slot);
            if (stack.is(ammo)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private boolean hasAmmo(Identifier ammoId) {
        return this.countAmmo(ammoId) > 0;
    }

    private boolean usesSharedVehicleReloadSystem() {
        Identifier weaponId = this.selectedVehicleWeaponId();
        if (weaponId == null) {
            return false;
        }
        GunStats stats = VehicleWeaponStats.get(weaponId);
        return stats != null && stats.usesMagazine() && !stats.isInventoryFed();
    }

    private boolean usesSharedVehicleReloadSystem(Entity passenger) {
        Identifier weaponId = this.selectedVehicleWeaponId(passenger);
        if (weaponId == null) {
            return false;
        }
        GunStats stats = VehicleWeaponStats.get(weaponId);
        return stats != null && stats.usesMagazine() && !stats.isInventoryFed();
    }

    private boolean usesSharedVehicleReloadSystem(int slot) {
        var weapons = this.vehicleData().defaults().weapons();
        if (slot < 0 || slot >= weapons.size()) {
            return false;
        }
        GunStats stats = VehicleWeaponStats.get(weapons.get(slot).weaponId());
        return stats != null && stats.usesMagazine() && !stats.isInventoryFed();
    }

    private int weaponLoadedAmmo(int slot) {
        return Math.max(0, this.loadedAmmoByWeaponSlot.getOrDefault(slot, 0));
    }

    private void setWeaponLoadedAmmo(int slot, int ammo) {
        if (ammo <= 0) {
            this.loadedAmmoByWeaponSlot.remove(slot);
        } else {
            this.loadedAmmoByWeaponSlot.put(slot, ammo);
        }
    }

    private int selectedWeaponLoadedAmmo() {
        return this.weaponLoadedAmmo(this.selectedVehicleWeaponIndex());
    }

    private int selectedWeaponLoadedAmmo(Entity passenger) {
        return this.weaponLoadedAmmo(this.selectedVehicleWeaponIndex(passenger));
    }

    private int selectedWeaponReserveAmmo() {
        VehicleWeaponInfo weapon = this.selectedWeapon();
        return weapon == null ? 0 : this.countAmmo(weapon.ammoId());
    }

    private int selectedWeaponReserveAmmo(Entity passenger) {
        VehicleWeaponInfo weapon = this.selectedWeapon(passenger);
        return weapon == null ? 0 : this.countAmmo(weapon.ammoId());
    }

    private int selectedWeaponMagazineSize() {
        Identifier weaponId = this.selectedVehicleWeaponId();
        GunStats stats = weaponId == null ? null : VehicleWeaponStats.get(weaponId);
        return stats == null ? 0 : Math.max(0, stats.magazineSize());
    }

    private int selectedWeaponMagazineSize(Entity passenger) {
        Identifier weaponId = this.selectedVehicleWeaponId(passenger);
        GunStats stats = weaponId == null ? null : VehicleWeaponStats.get(weaponId);
        return stats == null ? 0 : Math.max(0, stats.magazineSize());
    }

    private int selectedWeaponReloadDuration() {
        Identifier weaponId = this.selectedVehicleWeaponId();
        GunStats stats = weaponId == null ? null : VehicleWeaponStats.get(weaponId);
        return stats == null ? 0 : Math.max(0, stats.totalReloadTime());
    }

    private int selectedWeaponReloadDuration(Entity passenger) {
        Identifier weaponId = this.selectedVehicleWeaponId(passenger);
        GunStats stats = weaponId == null ? null : VehicleWeaponStats.get(weaponId);
        return stats == null ? 0 : Math.max(0, stats.totalReloadTime());
    }

    private boolean isWeaponReloading() {
        return this.activeReloadWeaponSlot >= 0 && this.activeReloadTicks > 0;
    }

    private boolean canReloadSelectedWeapon() {
        int slot = this.selectedVehicleWeaponIndex();
        if (!this.usesSharedVehicleReloadSystem() || slot < 0 || slot >= this.vehicleData().defaults().weapons().size()) {
            return false;
        }
        int magazineSize = this.selectedWeaponMagazineSize();
        if (magazineSize <= 0 || this.isWeaponReloading()) {
            return false;
        }
        return this.selectedWeaponLoadedAmmo() < magazineSize && this.selectedWeaponReserveAmmo() > 0;
    }

    private boolean canReloadSelectedWeapon(Entity passenger) {
        int slot = this.selectedVehicleWeaponIndex(passenger);
        if (!this.usesSharedVehicleReloadSystem(passenger) || slot < 0 || slot >= this.vehicleData().defaults().weapons().size()) {
            return false;
        }
        int magazineSize = this.selectedWeaponMagazineSize(passenger);
        if (magazineSize <= 0 || this.isWeaponReloading()) {
            return false;
        }
        return this.selectedWeaponLoadedAmmo(passenger) < magazineSize && this.selectedWeaponReserveAmmo(passenger) > 0;
    }

    private void startWeaponReload() {
        if (!this.canReloadSelectedWeapon()) {
            return;
        }
        this.activeReloadPlayer = null;
        int reloadDuration = this.selectedWeaponReloadDuration();
        if (reloadDuration <= 0) {
            this.finishWeaponReload(this.selectedVehicleWeaponIndex());
            return;
        }
        this.activeReloadWeaponSlot = this.selectedVehicleWeaponIndex();
        this.activeReloadTicks = reloadDuration;
        this.syncSelectedWeaponAmmoState();
        VehicleWeaponInfo weapon = this.selectedWeapon();
        Identifier weaponId = this.selectedVehicleWeaponId();
        this.playWeaponReloadSound(weapon, weaponId == null ? null : VehicleWeaponStats.get(weaponId), true);
    }

    private void startWeaponReload(Entity passenger) {
        if (!this.canReloadSelectedWeapon(passenger)) {
            return;
        }
        this.activeReloadPlayer = passenger instanceof ServerPlayer serverPlayer ? serverPlayer : null;
        int slot = this.selectedVehicleWeaponIndex(passenger);
        int reloadDuration = this.selectedWeaponReloadDuration(passenger);
        if (reloadDuration <= 0) {
            this.finishWeaponReload(slot);
            return;
        }
        this.activeReloadWeaponSlot = slot;
        this.activeReloadTicks = reloadDuration;
        this.syncSelectedWeaponAmmoState();
        VehicleWeaponInfo weapon = this.selectedWeapon(passenger);
        Identifier weaponId = this.selectedVehicleWeaponId(passenger);
        this.playWeaponReloadSound(weapon, weaponId == null ? null : VehicleWeaponStats.get(weaponId), true);
    }

    private void cancelWeaponReload() {
        if (!this.isWeaponReloading()) {
            return;
        }
        this.activeReloadWeaponSlot = -1;
        this.activeReloadTicks = 0;
        this.activeReloadPlayer = null;
        this.syncSelectedWeaponAmmoState();
    }

    private void tickWeaponReload() {
        if (this.isWeaponReloading()) {
            if (this.activeReloadTicks > 0) {
                this.activeReloadTicks--;
            }
            if (this.activeReloadTicks <= 0) {
                int slot = this.activeReloadWeaponSlot;
                this.activeReloadWeaponSlot = -1;
                this.activeReloadTicks = 0;
                this.finishWeaponReload(slot);
                return;
            }
            this.syncSelectedWeaponAmmoState();
            return;
        }
        if (this.shouldAutoReloadSelectedWeapon()) {
            LivingEntity shooter = this.weaponController();
            if (shooter == null) {
                shooter = this.getControllingPassenger() instanceof LivingEntity living ? living : null;
            }
            if (shooter != null) {
                this.startWeaponReload(shooter);
            }
        }
    }

    public boolean canReloadSelectedVehicleWeapon() {
        return this.canReloadSelectedWeapon();
    }

    public boolean canReloadSelectedVehicleWeapon(Entity passenger) {
        return this.canReloadSelectedWeapon(passenger);
    }

    public int selectedVehicleWeaponMagazineSize() {
        return this.selectedWeaponMagazineSize();
    }

    public int selectedVehicleWeaponMagazineSize(Entity passenger) {
        return this.selectedWeaponMagazineSize(passenger);
    }

    private boolean shouldAutoReloadSelectedWeapon() {
        LivingEntity shooter = this.weaponController();
        if (shooter == null) {
            shooter = this.getControllingPassenger() instanceof LivingEntity living ? living : null;
        }
        if (shooter == null || !this.usesSharedVehicleReloadSystem(shooter)) {
            return false;
        }
        VehicleWeaponInfo weapon = this.selectedWeapon(shooter);
        if (shooter == null || weapon == null || !this.canUseSelectedWeapon(shooter, weapon)) {
            return false;
        }
        return this.selectedWeaponLoadedAmmo(shooter) <= 0 && this.canReloadSelectedWeapon(shooter);
    }

    private void finishWeaponReload(int slot) {
        ServerPlayer reloadPlayer = this.activeReloadPlayer;
        this.activeReloadPlayer = null;
        var weapons = this.vehicleData().defaults().weapons();
        if (slot < 0 || slot >= weapons.size()) {
            this.syncSelectedWeaponAmmoState();
            return;
        }
        VehicleWeaponInfo weapon = weapons.get(slot);
        GunStats stats = VehicleWeaponStats.get(weapon.weaponId());
        int magazineSize = stats == null ? 0 : Math.max(0, stats.magazineSize());
        int loaded = this.weaponLoadedAmmo(slot);
        int reserve = this.countAmmo(weapon.ammoId());
        int transfer = Math.min(Math.max(0, magazineSize - loaded), reserve);
        if (transfer > 0 && this.consumeAmmo(weapon.ammoId(), transfer)) {
            this.setWeaponLoadedAmmo(slot, loaded + transfer);
            if (reloadPlayer != null && reloadPlayer.getVehicle() == this) {
                GameplayActions.action(reloadPlayer, "vehicle_reload", this.vehicleDataId());
            }
        }
        this.playWeaponReloadSound(weapon, stats, false);
        this.syncSelectedWeaponAmmoState();
    }

    private void syncSelectedWeaponAmmoState() {
        if (!this.hasVehicleWeapons()) {
            this.entityData.set(DATA_SELECTED_WEAPON_AMMO, 0);
            this.entityData.set(DATA_SELECTED_WEAPON_RESERVE_AMMO, 0);
            this.entityData.set(DATA_SELECTED_WEAPON_RELOADING, false);
            this.entityData.set(DATA_SELECTED_WEAPON_RELOAD_TICKS, 0);
            this.entityData.set(DATA_RELOADING_WEAPON, -1);
            this.entityData.set(DATA_SELECTED_WEAPONS_BY_SEAT, "");
            this.entityData.set(DATA_WEAPON_AMMO_BY_SLOT, "");
            this.entityData.set(DATA_WEAPON_RESERVE_AMMO_BY_SLOT, "");
            return;
        }
        int selectedSlot = this.selectedVehicleWeaponIndex();
        VehicleWeaponInfo weapon = this.selectedWeapon();
        if (!this.usesSharedVehicleReloadSystem()) {
            this.entityData.set(DATA_SELECTED_WEAPON_AMMO, weapon == null ? 0 : this.countAmmo(weapon.ammoId()));
            this.entityData.set(DATA_SELECTED_WEAPON_RESERVE_AMMO, 0);
            this.entityData.set(DATA_SELECTED_WEAPON_RELOADING, false);
            this.entityData.set(DATA_SELECTED_WEAPON_RELOAD_TICKS, 0);
            this.entityData.set(DATA_RELOADING_WEAPON, -1);
            this.syncPerSeatSelectedWeaponState();
            this.syncWeaponAmmoMaps();
            return;
        }
        this.entityData.set(DATA_SELECTED_WEAPON_AMMO, this.weaponLoadedAmmo(selectedSlot));
        this.entityData.set(DATA_SELECTED_WEAPON_RESERVE_AMMO, this.selectedWeaponReserveAmmo());
        this.entityData.set(DATA_SELECTED_WEAPON_RELOADING, this.isWeaponReloading() && this.activeReloadWeaponSlot == selectedSlot);
        this.entityData.set(DATA_SELECTED_WEAPON_RELOAD_TICKS, this.isWeaponReloading() && this.activeReloadWeaponSlot == selectedSlot ? this.activeReloadTicks : 0);
        this.entityData.set(DATA_RELOADING_WEAPON, this.isWeaponReloading() ? this.activeReloadWeaponSlot : -1);
        this.syncPerSeatSelectedWeaponState();
        this.syncWeaponAmmoMaps();
    }

    private void syncPerSeatSelectedWeaponState() {
        int seatCount = this.vehicleData().defaults().seats().size();
        StringBuilder builder = new StringBuilder();
        for (int seatIndex = 0; seatIndex < seatCount; seatIndex++) {
            if (seatIndex > 0) {
                builder.append(',');
            }
            builder.append(this.selectedVehicleWeaponIndexForSeat(seatIndex));
        }
        this.entityData.set(DATA_SELECTED_WEAPONS_BY_SEAT, builder.toString());
    }

    private void syncWeaponAmmoMaps() {
        var weapons = this.vehicleData().defaults().weapons();
        StringBuilder loaded = new StringBuilder();
        StringBuilder reserve = new StringBuilder();
        for (int slot = 0; slot < weapons.size(); slot++) {
            if (slot > 0) {
                loaded.append(',');
                reserve.append(',');
            }
            VehicleWeaponInfo weapon = weapons.get(slot);
            loaded.append(this.usesSharedVehicleReloadSystem(slot) ? this.weaponLoadedAmmo(slot) : this.countAmmo(weapon.ammoId()));
            reserve.append(this.usesSharedVehicleReloadSystem(slot) ? this.countAmmo(weapon.ammoId()) : 0);
        }
        this.entityData.set(DATA_WEAPON_AMMO_BY_SLOT, loaded.toString());
        this.entityData.set(DATA_WEAPON_RESERVE_AMMO_BY_SLOT, reserve.toString());
    }

    private int weaponAmmoFromSyncedData(int slot) {
        return this.valueFromSyncedIntList(this.entityData.get(DATA_WEAPON_AMMO_BY_SLOT), slot, 0);
    }

    private int weaponReserveAmmoFromSyncedData(int slot) {
        return this.valueFromSyncedIntList(this.entityData.get(DATA_WEAPON_RESERVE_AMMO_BY_SLOT), slot, 0);
    }

    private int selectedWeaponFromSyncedSeatData(int seatIndex) {
        return this.valueFromSyncedIntList(this.entityData.get(DATA_SELECTED_WEAPONS_BY_SEAT), seatIndex, -1);
    }

    private int valueFromSyncedIntList(String value, int index, int fallback) {
        if (index < 0 || value == null || value.isEmpty()) {
            return fallback;
        }
        int currentIndex = 0;
        int start = 0;
        for (int cursor = 0; cursor <= value.length(); cursor++) {
            if (cursor == value.length() || value.charAt(cursor) == ',') {
                if (currentIndex == index) {
                    try {
                        return Integer.parseInt(value.substring(start, cursor));
                    } catch (NumberFormatException ignored) {
                        return fallback;
                    }
                }
                currentIndex++;
                start = cursor + 1;
            }
        }
        return fallback;
    }

    private boolean hasEnergy(int amount) {
        return amount <= 0 || this.vehicleEnergy() >= amount;
    }

    private boolean consumeAmmo(Identifier ammoId) {
        return this.consumeAmmo(ammoId, 1);
    }

    private boolean consumeAmmo(Identifier ammoId, int amount) {
        if (amount <= 0) {
            return true;
        }
        if (this.countAmmo(ammoId) < amount) {
            return false;
        }
        Item ammo = this.resolveAmmoItem(ammoId);
        if (ammo == null) {
            return false;
        }
        int remaining = amount;
        for (int slot = 0; slot < this.inventory.getContainerSize(); slot++) {
            ItemStack stack = this.inventory.getItem(slot);
            if (!stack.is(ammo)) {
                continue;
            }
            int removed = Math.min(remaining, stack.getCount());
            stack.shrink(removed);
            if (stack.isEmpty()) {
                this.inventory.setItem(slot, ItemStack.EMPTY);
            }
            remaining -= removed;
            if (remaining == 0) {
                this.inventory.setChanged();
                return true;
            }
        }
        return false;
    }

    @Nullable
    private Item resolveAmmoItem(Identifier ammoId) {
        var modAmmo = ModItems.AMMO.get(ammoId);
        if (modAmmo != null) {
            return modAmmo.get();
        }
        return BuiltInRegistries.ITEM.getOptional(ammoId).orElse(null);
    }

    @Nullable
    private VehicleWeaponInfo selectedWeapon() {
        var weapons = this.vehicleData().defaults().weapons();
        if (!this.hasVehicleWeapons() || weapons.isEmpty()) {
            return null;
        }
        int index = MthCompat.clamp(this.entityData.get(DATA_SELECTED_WEAPON), 0, weapons.size() - 1);
        return weapons.get(index);
    }

    @Nullable
    private VehicleWeaponInfo selectedWeapon(Entity passenger) {
        var weapons = this.vehicleData().defaults().weapons();
        int index = this.selectedVehicleWeaponIndex(passenger);
        if (!this.hasVehicleWeapons() || index < 0 || index >= weapons.size()) {
            return null;
        }
        return weapons.get(index);
    }

    private boolean selectWeaponFor(Player player, int direction) {
        var weapons = this.vehicleData().defaults().weapons();
        if (weapons.isEmpty()) {
            return false;
        }
        int seatIndex = this.seatIndexForPassenger(player, this.getPassengers().indexOf(player));
        int current = this.selectedVehicleWeaponIndexForSeat(seatIndex);
        if (current < 0) {
            current = 0;
        }
        int step = direction < 0 ? -1 : 1;
        for (int offset = 1; offset <= weapons.size(); offset++) {
            int next = Mth.positiveModulo(current + offset * step, weapons.size());
            if (weapons.get(next).usableBySeat(seatIndex)) {
                if (next == current) {
                    this.setSelectedWeaponSlotForSeat(seatIndex, next);
                    if (next != this.selectedVehicleWeaponIndex()) {
                        this.entityData.set(DATA_SELECTED_WEAPON, next);
                        if (this.level().isClientSide()) {
                            this.syncPerSeatSelectedWeaponState();
                        } else {
                            this.syncSelectedWeaponAmmoState();
                        }
                    }
                    return false;
                }
                if (!this.level().isClientSide()) {
                    this.cancelWeaponReload();
                }
                this.entityData.set(DATA_SELECTED_WEAPON, next);
                this.setSelectedWeaponSlotForSeat(seatIndex, next);
                if (this.level().isClientSide()) {
                    this.syncPerSeatSelectedWeaponState();
                } else {
                    this.syncSelectedWeaponAmmoState();
                }
                return true;
            }
        }
        return false;
    }

    private void setSelectedWeaponSlotForSeat(int seatIndex, int slot) {
        var weapons = this.vehicleData().defaults().weapons();
        if (seatIndex < 0 || slot < 0 || slot >= weapons.size()) {
            return;
        }
        if (weapons.get(slot).usableBySeat(seatIndex)) {
            this.selectedWeaponSlotBySeat.put(seatIndex, slot);
        }
    }

    private int selectedVehicleWeaponIndexForSeat(int seatIndex) {
        if (seatIndex < 0) {
            return -1;
        }
        Integer selectedSlot = this.selectedWeaponSlotBySeat.get(seatIndex);
        var weapons = this.vehicleData().defaults().weapons();
        if (selectedSlot != null
                && selectedSlot >= 0
                && selectedSlot < weapons.size()
                && weapons.get(selectedSlot).usableBySeat(seatIndex)) {
            return selectedSlot;
        }
        int syncedSlot = this.selectedWeaponFromSyncedSeatData(seatIndex);
        if (syncedSlot >= 0 && syncedSlot < weapons.size() && weapons.get(syncedSlot).usableBySeat(seatIndex)) {
            return syncedSlot;
        }
        return this.firstUsableWeaponSlotForSeat(seatIndex);
    }

    private int firstUsableWeaponSlotForSeat(int seatIndex) {
        var weapons = this.vehicleData().defaults().weapons();
        for (int index = 0; index < weapons.size(); index++) {
            if (weapons.get(index).usableBySeat(seatIndex)) {
                return index;
            }
        }
        return -1;
    }

    private boolean canUseSelectedWeapon(LivingEntity passenger, VehicleWeaponInfo weapon) {
        return weapon.usableBySeat(this.seatIndexForPassenger(passenger, this.getPassengers().indexOf(passenger)));
    }

    private boolean hasWeaponUsableBySeat(int seatIndex) {
        if (!this.hasVehicleWeapons()) return false;
        for (VehicleWeaponInfo weapon : this.vehicleData().defaults().weapons()) {
            if (weapon.usableBySeat(seatIndex)) {
                return true;
            }
        }
        return false;
    }

    public boolean shouldHidePassenger(Entity passenger) {
        int fallbackIndex = this.getPassengers().indexOf(passenger);
        return fallbackIndex >= 0 && this.seatForPassenger(passenger, fallbackIndex).hidePassenger();
    }

    public boolean shouldProtectPassenger(Entity passenger) {
        int fallbackIndex = this.getPassengers().indexOf(passenger);
        return fallbackIndex >= 0 && (this.seatForPassenger(passenger, fallbackIndex).hidePassenger()
                || this.seatForPassenger(passenger, fallbackIndex).enclosed());
    }

    public boolean shouldBanPassengerHand(Entity passenger) {
        int fallbackIndex = this.getPassengers().indexOf(passenger);
        if (fallbackIndex < 0) {
            return false;
        }
        int seatIndex = this.seatIndexForPassenger(passenger, fallbackIndex);
        return this.seatForPassenger(seatIndex).banHand() || this.hasWeaponUsableBySeat(seatIndex);
    }

    public Vec3 cameraPositionFor(Entity passenger, float partialTick) {
        if (this.usesSwControls() && this.hasPassenger(passenger)) {
            SeatInfo seat = this.seatForPassenger(passenger, this.getPassengers().indexOf(passenger));
            CameraPos camera = seat.zoomCamera();
            var weapon = this.selectedWeapon(passenger);
            Vec3 position;
            if (clientZoomDown() && weapon != null && weapon.viewPosition() != null) position = this.swPosition(weapon.hudTransform(), weapon.viewPosition(), partialTick);
            else if (clientZoomDown() && camera.hasZoomPosition()) position = this.swPosition(camera.transform(), new Vec3(camera.zoomX(), camera.zoomY(), camera.zoomZ()), partialTick);
            else if (camera.useSimulatedThirdPerson()) position = this.simulatedThirdPersonCameraPosition(passenger, camera, partialTick);
            else if (camera.useFixedCameraPos()) position = this.swPosition(camera.transform(), new Vec3(camera.x(), camera.y(), camera.z()), partialTick);
            else position = passenger.getEyePosition(partialTick);
            // SW adds this eye correction in GameRenderer; apply it once in the camera so HUD projection agrees.
            if (!camera.useFixedCameraPos()) {
                double eye = passenger.getEyeHeight();
                position = position.add(this.swTransformDirection("vehicle", new Vec3(0, 1, 0), partialTick).scale(eye)).add(0, -eye, 0);
            }
            return position;
        }
        int fallbackIndex = this.getPassengers().indexOf(passenger);
        if (fallbackIndex < 0) {
            return passenger.getEyePosition(partialTick);
        }
        SeatInfo seat = this.seatForPassenger(passenger, fallbackIndex);
        Vec3 articulatedZoomPosition = this.articulatedZoomCameraPosition(seat, partialTick);
        if (articulatedZoomPosition != null) {
            return articulatedZoomPosition;
        }
        var zoomCamera = seat.zoomCamera();
        if (this.usesFixedPassengerCamera(passenger, zoomCamera)) {
            return this.fixedSeatCameraPosition(zoomCamera, partialTick);
        }
        if (this.usesFirstPersonSeatCamera(passenger)) {
            if (zoomCamera.useSimulatedThirdPerson()) {
                return this.simulatedThirdPersonCameraPosition(passenger, zoomCamera, partialTick);
            }
            if (clientZoomDown() && (zoomCamera.x() != 0.0D || zoomCamera.y() != 0.0D || zoomCamera.z() != 0.0D)) {
                Vec3 firstPersonOffset = this.firstPersonSeatCameraOffset(zoomCamera.x(), zoomCamera.y(), zoomCamera.z(), partialTick);
                return this.interpolatedVehiclePosition(partialTick).add(firstPersonOffset);
            }
        }
        Vec3 offset = this.seatOffset(seat, passenger.getEyeHeight(), partialTick);
        return this.interpolatedVehiclePosition(partialTick).add(offset);
    }

    @Nullable
    private Vec3 articulatedZoomCameraPosition(SeatInfo seat, float partialTick) {
        if (!this.usesArticulatedSeatTransform(seat)
                || !this.level().isClientSide()
                || !clientVehicleStateMatches(this.getId())) {
            return null;
        }
        var zoomCamera = seat.zoomCamera();
        boolean hasDedicatedZoomOffset = zoomCamera.zoomX() != 0.0D || zoomCamera.zoomY() != 0.0D || zoomCamera.zoomZ() != 0.0D;
        if (!clientZoomDown() || !hasDedicatedZoomOffset) {
            return null;
        }
        double x = zoomCamera.zoomX();
        double y = zoomCamera.zoomY();
        double z = zoomCamera.zoomZ();
        if (x == 0.0D && y == 0.0D && z == 0.0D) {
            return null;
        }
        return this.articulatedBarrelPosition(x, y, z, partialTick);
    }

    public Vec3 cameraRotationFor(Entity passenger, float partialTick) {
        if (this.usesSwControls() && this.hasPassenger(passenger)) {
            SeatInfo seat = this.seatForPassenger(passenger, this.getPassengers().indexOf(passenger));
            CameraPos camera = seat.zoomCamera();
            String direction = clientZoomDown() && !"default".equalsIgnoreCase(camera.zoomDirection()) ? camera.zoomDirection() : camera.direction();
            var weapon = this.selectedWeapon(passenger);
            if (clientZoomDown() && weapon != null && !"default".equalsIgnoreCase(weapon.viewDirection())) direction = weapon.viewDirection();
            if (!"default".equalsIgnoreCase(direction)) {
                Vec3 view = this.swDirection(direction, passenger, partialTick);
                float yaw = this.yRotFromVector(view);
                return new Vec3(yaw, this.xRotFromVector(view), this.swCameraRoll(passenger, yaw, partialTick));
            }
            float yaw = passenger.getViewYRot(partialTick);
            return new Vec3(yaw, passenger.getViewXRot(partialTick), this.swCameraRoll(passenger, yaw, partialTick));
        }
        int fallbackIndex = this.getPassengers().indexOf(passenger);
        if (fallbackIndex >= 0) {
            SeatInfo seat = this.seatForPassenger(passenger, fallbackIndex);
            Vec3 helicopterZoomRotation = this.helicopterZoomCameraRotation(passenger, partialTick);
            if (helicopterZoomRotation != null) {
                return helicopterZoomRotation;
            }
            Vec3 articulatedRotation = this.articulatedCameraRotation(seat, partialTick);
            if (articulatedRotation != null) {
                return articulatedRotation;
            }
            Vec3 fixedSeatRotation = this.fixedSeatCameraRotation(passenger, seat, partialTick);
            if (fixedSeatRotation != null) {
                return fixedSeatRotation;
            }
            Vec3 zoomRotation = this.weaponCameraRotation(passenger, partialTick);
            if (zoomRotation != null) {
                return zoomRotation;
            }
            return new Vec3(passenger.getViewYRot(partialTick), this.seatBoundViewPitch(passenger, seat, partialTick), 0.0D);
        }
        return new Vec3(passenger.getViewYRot(partialTick), passenger.getViewXRot(partialTick), 0.0D);
    }

    private float seatBoundViewPitch(Entity passenger, SeatInfo seat, float partialTick) {
        return MthCompat.clamp(passenger.getViewXRot(partialTick), seat.minPitch(), seat.maxPitch());
    }

    @Nullable
    private Vec3 helicopterZoomCameraRotation(Entity passenger, float partialTick) {
        if (this.vehicleData().defaults().vehicleType() != VehicleType.HELICOPTER
                || !this.usesFirstPersonSeatCamera(passenger)
                || !clientZoomDown()
                || !this.usesAircraftCamera(passenger)) {
            return null;
        }
        return new Vec3(
                Mth.lerp(partialTick, this.yRotO, this.getYRot()),
                Mth.lerp(partialTick, this.xRotO, this.getXRot()),
                this.roll(partialTick)
        );
    }

    public boolean usesAircraftCamera(Entity passenger) {
        int fallbackIndex = this.getPassengers().indexOf(passenger);
        if (fallbackIndex < 0) {
            return false;
        }
        SeatInfo seat = this.seatForPassenger(passenger, fallbackIndex);
        return seat.zoomCamera().useAircraftCamera();
    }

    public boolean usesFixedCameraPosition(Entity passenger) {
        int fallbackIndex = this.getPassengers().indexOf(passenger);
        if (fallbackIndex < 0) {
            return false;
        }
        SeatInfo seat = this.seatForPassenger(passenger, fallbackIndex);
        return seat.zoomCamera().useFixedCameraPos();
    }

    public Vec3 aircraftCameraPositionFor(Entity passenger, float partialTick) {
        int fallbackIndex = this.getPassengers().indexOf(passenger);
        if (fallbackIndex < 0) {
            return passenger.getEyePosition(partialTick);
        }
        var camera = this.seatForPassenger(passenger, fallbackIndex).zoomCamera();
        Vec3 offset = this.rotateLocalOffsetWithPose(camera.aircraftX(), camera.aircraftY(), camera.aircraftZ(), partialTick);
        return this.interpolatedVehiclePosition(partialTick).add(offset);
    }

    public Vec3 detachedPoseCameraPositionFor(Entity passenger, float partialTick) {
        int fallbackIndex = this.getPassengers().indexOf(passenger);
        if (fallbackIndex < 0) {
            return passenger.getEyePosition(partialTick);
        }
        CameraPos camera = this.vehicleData().defaults().thirdPersonCamera();
        SeatInfo seat = this.seatForPassenger(passenger, fallbackIndex);
        if (seat.zoomCamera().useAircraftCamera()) {
            camera = seat.zoomCamera();
            Vec3 offset = this.rotateLocalOffsetWithPoseNoRoll(camera.aircraftX(), camera.aircraftY(), camera.aircraftZ(), partialTick);
            return this.interpolatedVehiclePosition(partialTick).add(offset);
        }
        Vec3 offset = this.rotateLocalOffsetWithPose(camera.x(), camera.y(), camera.z(), partialTick);
        return this.interpolatedVehiclePosition(partialTick).add(offset);
    }

    public Vec3 aircraftCameraRotationFor(float partialTick) {
        return new Vec3(
                Mth.lerp(partialTick, this.yRotO, this.getYRot()),
                Mth.lerp(partialTick, this.xRotO, this.getXRot()),
                this.roll(partialTick)
        );
    }

    @Nullable
    private Vec3 fixedSeatCameraRotation(Entity passenger, SeatInfo seat, float partialTick) {
        if (!this.usesFirstPersonSeatCamera(passenger)
                || clientFreeLookDown()
                || clientZoomDown()
                || !seat.zoomCamera().useFixedCameraPos()) {
            return null;
        }
        if (seat.sensitivityY() != 0.0F || seat.sensitivityZ() != 0.0F) {
            return null;
        }
        return new Vec3(
                Mth.lerp(partialTick, this.yRotO, this.getYRot()),
                Mth.lerp(partialTick, this.xRotO, this.getXRot()),
                0.0D
        );
    }

    @Nullable
    private Vec3 weaponCameraRotation(Entity passenger, float partialTick) {
        if (!(passenger instanceof LivingEntity shooter)
                || !this.level().isClientSide()
                || !clientVehicleStateMatches(this.getId())
                || !clientZoomDown()) {
            return null;
        }
        Vec3 direction = this.weaponZoomAimDirection(shooter);
        if (direction == null) {
            return null;
        }
        return new Vec3(this.yRotFromVector(direction), this.xRotFromVector(direction), 0.0D);
    }

    @Nullable
    private Vec3 articulatedCameraRotation(SeatInfo seat, float partialTick) {
        if (!this.usesArticulatedSeatTransform(seat)) {
            return null;
        }
        Vec3 barrel = this.articulatedBarrelDirection(partialTick).normalize();
        return new Vec3(this.yRotFromVector(barrel), this.xRotFromVector(barrel), 0.0D);
    }

    private boolean usesFirstPersonSeatCamera(Entity passenger) {
        return this.level().isClientSide()
                && clientFirstPersonCamera()
                && this.hasPassenger(passenger);
    }

    private boolean usesFixedPassengerCamera(Entity passenger, CameraPos camera) {
        return this.level().isClientSide()
                && this.hasPassenger(passenger)
                && camera.useFixedCameraPos()
                && !camera.useSimulatedThirdPerson()
                && (camera.x() != 0.0D || camera.y() != 0.0D || camera.z() != 0.0D);
    }

    @Nullable
    private static Entity localClientPlayer() {
        Object minecraft = minecraftInstance();
        Object player = readField(minecraft, "player");
        return player instanceof Entity entity ? entity : null;
    }

    private static void syncClientMousePosition() {
        Object minecraft = minecraftInstance();
        Object mouseHandler = readField(minecraft, "mouseHandler");
        if (mouseHandler == null) {
            return;
        }
        try {
            double x = ((Number) mouseHandler.getClass().getMethod("xpos").invoke(mouseHandler)).doubleValue();
            double y = ((Number) mouseHandler.getClass().getMethod("ypos").invoke(mouseHandler)).doubleValue();
            Class<?> state = Class.forName("ttv.migami.jeg.vehicle.client.VehicleClientState");
            state.getMethod("syncMousePosition", double.class, double.class).invoke(null, x, y);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
        }
    }

    private static boolean clientVehicleStateMatches(int entityId) {
        return clientStateBoolean("isRidingVehicle") && clientVehicleId() == entityId;
    }

    private static int clientVehicleId() {
        try {
            Class<?> state = Class.forName("ttv.migami.jeg.vehicle.client.VehicleClientState");
            return ((Number) state.getMethod("vehicleId").invoke(null)).intValue();
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
            return -1;
        }
    }

    private static boolean clientZoomDown() {
        return clientStateBoolean("zoomDown");
    }

    private static boolean clientFreeLookDown() {
        return clientStateBoolean("freeLookDown");
    }

    private static void clearClientVehicleState() {
        try {
            Class.forName("ttv.migami.jeg.vehicle.client.VehicleClientState").getMethod("clear").invoke(null);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
        }
    }

    private static boolean clientFirstPersonCamera() {
        Object minecraft = minecraftInstance();
        Object options = readField(minecraft, "options");
        if (options == null) {
            return false;
        }
        try {
            Object cameraType = options.getClass().getMethod("getCameraType").invoke(options);
            return Boolean.TRUE.equals(cameraType.getClass().getMethod("isFirstPerson").invoke(cameraType));
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
            return false;
        }
    }

    private static boolean clientStateBoolean(String methodName) {
        try {
            Class<?> state = Class.forName("ttv.migami.jeg.vehicle.client.VehicleClientState");
            return Boolean.TRUE.equals(state.getMethod(methodName).invoke(null));
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
            return false;
        }
    }

    @Nullable
    private static Object minecraftInstance() {
        try {
            return Class.forName("net.minecraft.client.Minecraft").getMethod("getInstance").invoke(null);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
            return null;
        }
    }

    @Nullable
    private static Object readField(@Nullable Object target, String name) {
        if (target == null) {
            return null;
        }
        try {
            var field = target.getClass().getField(name);
            return field.get(target);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            try {
                var field = target.getClass().getDeclaredField(name);
                field.setAccessible(true);
                return field.get(target);
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                return null;
            }
        }
    }

    private void tickDamageEffects() {
        var profile = this.vehicleData().defaults().damageProfile();
        if (!this.level().isClientSide()) {
            if (profile.lowHealthWarning() && this.vehicleHealth() <= .4F * this.maxVehicleHealth()) {
                boolean critical = this.vehicleHealth() < .1F * this.maxVehicleHealth();
                this.showVehicleWarning(critical ? "message.jeg.vehicle.critical_health_warning" : "message.jeg.vehicle.low_health_warning");
                if (this.tickCount % (critical ? 13 : 10) == 0) this.level().playSound(null, this.blockPosition(),
                        VehicleSoundHelper.healthWarning(critical), SoundSource.PLAYERS, 1.0F, 1.0F);
            }
            return;
        }
        for (VehicleGeometry.Hit part : VehicleGeometry.parts(this)) {
            boolean damaged = switch (part.part()) {
                case TURRET -> this.isTurretDamaged();
                case WHEEL_LEFT -> this.isLeftWheelDamaged();
                case WHEEL_RIGHT -> this.isRightWheelDamaged();
                case MAIN_ENGINE -> this.isEngineDamaged();
                case SUB_ENGINE -> this.isSubEngineDamaged();
                default -> false;
            };
            if (damaged) {
                Vec3 pos = part.position();
                this.level().addParticle(ParticleTypes.SMOKE, pos.x, pos.y, pos.z, 0, 0.015D, 0);
                if (this.tickCount % 4 == 0) this.level().addParticle(ParticleTypes.FLAME, pos.x, pos.y, pos.z, 0, 0.025D, 0);
            }
        }
        if (this.vehicleData().defaults().damageProfile().lowHealthWarning() && this.vehicleHealth() <= .25F * this.maxVehicleHealth()) {
            this.level().addParticle(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + 1, this.getZ(), 0, .03D, 0);
        }
    }

    private void tickAutoRepair() {
        this.repairParts(VehicleDamageProfile.PART_REPAIR_PER_TICK, true);
        if (this.repairCooldown > 0) this.repairCooldown--;
        if (this.tickLowHealthDecay()) {
            return;
        }
        if (this.repairCooldown > 0 || this.vehicleData().defaults().autoRepairCooldownTicks() < 0) return;
        float repair = this.vehicleData().defaults().autoRepairPerTick();
        if (repair <= 0.0F) {
            return;
        }
        boolean repaired = false;
        if (this.vehicleHealth() < this.maxVehicleHealth()) {
            this.entityData.set(DATA_HEALTH, Math.min(this.maxVehicleHealth(), this.vehicleHealth() + repair));
            repaired = true;
        }
        if (repaired) {
            this.resetRecoveredLowHealthState();
            this.syncVelocity = true;
        }
    }

    private boolean repairParts(float repair, boolean includeSubEngine) {
        boolean repaired = false;
        if (this.leftWheelHealth < PART_MAX_HEALTH) {
            this.leftWheelHealth = VehicleDamageProfile.repairPart(this.leftWheelHealth, repair);
            repaired = true;
        }
        if (this.rightWheelHealth < PART_MAX_HEALTH) {
            this.rightWheelHealth = VehicleDamageProfile.repairPart(this.rightWheelHealth, repair);
            repaired = true;
        }
        if (this.engineHealth < PART_MAX_HEALTH) {
            this.engineHealth = VehicleDamageProfile.repairPart(this.engineHealth, repair);
            repaired = true;
        }
        if (includeSubEngine && this.subEngineHealth < PART_MAX_HEALTH) {
            this.subEngineHealth = VehicleDamageProfile.repairPart(this.subEngineHealth, repair);
            repaired = true;
        }
        if (this.turretHealth < PART_MAX_HEALTH) {
            this.turretHealth = VehicleDamageProfile.repairPart(this.turretHealth, repair);
            repaired = true;
        }
        if (repaired) {
            this.syncPartDamageFlags();
        }
        return repaired;
    }

    private boolean tickLowHealthDecay() {
        if (!this.isLowHealthDecayActive()) {
            this.resetRecoveredLowHealthState();
            return false;
        }
        float newHealth = this.vehicleHealth() - this.vehicleData().defaults().damageProfile().selfHurtAmount();
        this.entityData.set(DATA_HEALTH, Math.max(0.0F, newHealth));
        this.syncVelocity = true;
        if (newHealth <= 0.0F) this.destroyVehicle();
        return true;
    }

    private boolean isLowHealthDecayActive() {
        return this.vehicleData().defaults().damageProfile().decays(this.vehicleHealth(), this.maxVehicleHealth());
    }

    private void resetRecoveredLowHealthState() {
        if (this.isLowHealthDecayActive()) {
            return;
        }
        this.destroyRot = 0.0F;
    }

    private void tickServerMovement() {
        EngineInfo engine = this.vehicleData().defaults().engine();
        if (this.vehicleData().defaults().vehicleType() == VehicleType.ARTILLERY) {
            this.setDeltaMovement(Vec3.ZERO);
            return;
        }
        if (this.vehicleData().defaults().vehicleType() == VehicleType.HELICOPTER
                || this.vehicleData().defaults().vehicleType() == VehicleType.AIRCRAFT) {
            this.tickServerAirMovement(engine);
            this.tickEngineSound();
            return;
        }
        if (this.vehicleData().defaults().vehicleType() == VehicleType.BOAT) {
            this.tickBoatMovement(engine, true);
            this.tickEngineSound();
            return;
        }
        Vec3 velocity = this.getDeltaMovement();
        int forwardAxis = this.input.forwardAxis();
        int steeringAxis = this.steeringAxis();
        if (engine.steeringSpeed() > 0.0D) {
            this.tickServerSteeredLandMovement(engine, velocity, forwardAxis, steeringAxis);
            return;
        }
        boolean hasThrottle = this.hasEngineEnergy(engine, forwardAxis != 0 || steeringAxis != 0);
        this.tickBasicLandMovement(engine, velocity, forwardAxis, this.input.strafeAxis(), hasThrottle, true);
    }

    private void tickBasicLandMovement(EngineInfo engine, Vec3 velocity, int forwardAxis, int strafeAxis, boolean hasThrottle, boolean engineSound) {
        boolean grounded = this.onGround();
        double mobility = this.mobilityMultiplier();

        if (hasThrottle && (forwardAxis != 0 || strafeAxis != 0)) {
            Vec3 forward = this.landDriveForward();
            Vec3 right = new Vec3(forward.z, 0.0D, -forward.x);
            Vec3 desired = forward.scale(forwardAxis).add(right.scale(strafeAxis * 0.55D));
            if (desired.lengthSqr() > 1.0E-4D) {
                desired = desired.normalize().scale(engine.acceleration() * mobility);
                velocity = velocity.add(desired.x, 0.0D, desired.z);
            }
        }

        double maxSpeed = (forwardAxis < 0 ? engine.maxReverseSpeed() : engine.maxForwardSpeed()) * mobility;
        Vec3 horizontal = new Vec3(velocity.x, 0.0D, velocity.z);
        if (horizontal.length() > maxSpeed) {
            horizontal = horizontal.normalize().scale(maxSpeed);
            velocity = new Vec3(horizontal.x, velocity.y, horizontal.z);
        }

        double friction = this.input.brake() ? 0.55D : engine.friction();
        if (grounded) {
            velocity = new Vec3(velocity.x * friction, velocity.y, velocity.z * friction);
        }
        if (!this.isNoGravity()) {
            velocity = velocity.add(0.0D, -GRAVITY, 0.0D);
        }

        this.moveGroundVehicle(velocity);
        if (engineSound) {
            this.tickEngineSound();
        }
    }

    private void tickClientPredictedLandMovement() {
        if (this.vehicleData().defaults().vehicleType() != VehicleType.LAND) {
            return;
        }
        EngineInfo engine = this.vehicleData().defaults().engine();
        Vec3 velocity = this.getDeltaMovement();
        int forwardAxis = this.input.forwardAxis();
        int strafeAxis = this.input.strafeAxis();
        int steeringAxis = this.steeringAxis();
        if (engine.steeringSpeed() > 0.0D) {
            this.tickSteeredLandMovement(engine, velocity, forwardAxis, steeringAxis, false);
            return;
        }
        this.tickBasicLandMovement(engine, velocity, forwardAxis, strafeAxis, forwardAxis != 0 || strafeAxis != 0, false);
    }

    private void tickClientPredictedBoatMovement() {
        if (this.vehicleData().defaults().vehicleType() != VehicleType.BOAT) {
            return;
        }
        EngineInfo engine = this.vehicleData().defaults().engine();
        this.tickBoatMovement(engine, false);
    }

    private void tickClientPredictedHelicopterMovement() {
        if (this.vehicleData().defaults().vehicleType() != VehicleType.HELICOPTER) {
            return;
        }
        EngineInfo engine = this.vehicleData().defaults().engine();
        this.tickHelicopterMovement(engine, false);
    }

    private void tickBoatMovement(EngineInfo engine, boolean consumeEnergy) {
        if (engine.swControls()) { this.tickSwSurfaceMovement(engine, true, consumeEnergy); return; }
        Vec3 velocity = this.getDeltaMovement();
        int forwardAxis = this.input.forwardAxis();
        int steeringAxis = this.steeringAxis();
        boolean waterContact = this.hasBoatWaterContact();
        boolean inWater = this.isBoatWaterborne(waterContact);
        double mobility = this.mobilityMultiplier();

        if (forwardAxis > 0) {
            this.enginePower = Math.min(this.enginePower + engine.acceleration(), 1.0D);
        } else if (forwardAxis < 0) {
            this.enginePower = Math.max(this.enginePower - engine.acceleration(), -1.0D);
        } else {
            this.enginePower *= inWater ? 0.985D : 0.94D;
        }
        if (this.input.brake()) {
            this.enginePower *= 0.72D;
        }
        if (steeringAxis != 0) {
            this.enginePower *= 0.992D;
        }

        this.applySwDriveDamage(engine);
        if (consumeEnergy) {
            int cost = this.scaledEngineEnergyCost(engine, Math.abs(this.enginePower) > 1.0E-4D, Math.abs(this.enginePower));
            if (cost > 0 && !this.consumeEngineEnergyCost(cost)) {
                this.enginePower *= 0.9D;
            }
        }

        double steeringSpeed = engine.steeringSpeed() > 0.0D ? engine.steeringSpeed() : 0.12D;
        if (steeringAxis != 0) {
            this.wheelSteering += steeringAxis * steeringSpeed;
        }
        this.wheelSteering *= inWater ? 0.84D : 0.72D;

        Vec3 horizontal = new Vec3(velocity.x, 0.0D, velocity.z);
        double horizontalSpeed = horizontal.length();
        if (Math.abs(this.wheelSteering) > 1.0E-4D) {
            double yawDelta = Math.max(8.0D, horizontalSpeed * 16.0D) * this.wheelSteering * (this.enginePower >= 0.0D ? 1.0D : -0.7D);
            float previousYaw = this.getYRot();
            this.yRotO = previousYaw;
            this.setYRot(previousYaw + (float) yawDelta);
            this.updateVehicleBoundingBox();
        }

        float yaw = this.getYRot();
        double yawRadians = Math.toRadians(yaw);
        Vec3 forward = new Vec3(-Math.sin(yawRadians), 0.0D, Math.cos(yawRadians));
        double targetSpeed = (this.enginePower >= 0.0D ? engine.maxForwardSpeed() : engine.maxReverseSpeed()) * mobility;
        double thrustScale = inWater ? 0.11D : 0.05D;
        velocity = velocity.add(forward.scale(thrustScale * targetSpeed * this.enginePower));

        horizontal = new Vec3(velocity.x, 0.0D, velocity.z);
        double maxSpeed = (this.enginePower < 0.0D ? engine.maxReverseSpeed() : engine.maxForwardSpeed()) * mobility * (inWater ? 1.0D : 0.45D);
        if (horizontal.length() > maxSpeed) {
            horizontal = horizontal.normalize().scale(maxSpeed);
            velocity = new Vec3(horizontal.x, velocity.y, horizontal.z);
        }
        if (inWater) {
            double vertical = waterContact ? Math.min(0.035D, velocity.y + 0.014D) : Math.max(-0.035D, velocity.y - 0.006D);
            velocity = new Vec3(velocity.x * engine.friction(), vertical, velocity.z * engine.friction());
        } else {
            velocity = velocity.add(0.0D, -GRAVITY, 0.0D).multiply(0.94D, 0.98D, 0.94D);
        }
        velocity = this.stabilizeSpeedboatWaterCruise(velocity, forward, forwardAxis, inWater, mobility, engine);
        velocity = this.limitSpeedboatBlockCollision(velocity);

        Vec3 before = this.position();
        this.setDeltaMovement(velocity);
        this.move(MoverType.SELF, this.getDeltaMovement());
        Vec3 moved = this.position().subtract(before);
        double nextY = inWater ? (waterContact ? Math.min(0.035D, moved.y + 0.004D) : Math.max(-0.035D, moved.y * 0.94D)) : moved.y * 0.98D;
        this.setDeltaMovement(moved.x * 0.985D * (this.horizontalImpactAxisThisMove == Direction.Axis.X ? 0.8D : 1.0D),
                this.verticalImpactFeedbackThisMove ? Math.max(0.0D, -velocity.y * 0.8D) : nextY,
                moved.z * 0.985D * (this.horizontalImpactAxisThisMove == Direction.Axis.Z ? 0.8D : 1.0D));
        if (moved.horizontalDistanceSqr() > 1.0E-7D || Math.abs(moved.y) > 1.0E-7D) {
            this.syncVelocity = true;
            this.needsSync = true;
        }
    }

    private boolean isBoatWaterborne(boolean waterContact) {
        if (waterContact) {
            this.boatWaterborneTicks = BOAT_WATERBORNE_MEMORY_TICKS;
            return true;
        }
        if (this.boatWaterborneTicks > 0) {
            this.boatWaterborneTicks--;
            return true;
        }
        return false;
    }

    private boolean hasBoatWaterContact() {
        if (this.isInWater() || this.isUnderWater()) {
            return true;
        }
        AABB box = this.getBoundingBox();
        int minX = Mth.floor(box.minX + 1.0E-4D);
        int maxX = Mth.floor(box.maxX - 1.0E-4D);
        int minY = Mth.floor(box.minY - BOAT_WATER_PROBE_BELOW);
        int maxY = Mth.floor(Math.min(box.minY + BOAT_WATER_PROBE_ABOVE, box.maxY));
        int minZ = Mth.floor(box.minZ + 1.0E-4D);
        int maxZ = Mth.floor(box.maxZ - 1.0E-4D);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    if (this.level().getFluidState(cursor.set(x, y, z)).is(FluidTags.WATER)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private Vec3 stabilizeSpeedboatWaterCruise(Vec3 velocity, Vec3 forward, int forwardAxis, boolean inWater, double mobility, EngineInfo engine) {
        if (!this.isSpeedboatVehicle() || !inWater || forwardAxis <= 0 || this.input.brake() || this.enginePower <= 0.0D) {
            return velocity;
        }
        double maxForwardSpeed = engine.maxForwardSpeed() * mobility;
        double targetSpeed = Math.min(SPEEDBOAT_WATER_CRUISE_SPEED, maxForwardSpeed) * MthCompat.clamp(this.enginePower, 0.0D, 1.0D);
        if (targetSpeed <= 1.0E-5D) {
            return velocity;
        }
        Vec3 horizontal = forward.normalize().scale(targetSpeed);
        return new Vec3(horizontal.x, velocity.y, horizontal.z);
    }

    private Vec3 limitSpeedboatBlockCollision(Vec3 velocity) {
        if (!this.isSpeedboatVehicle()) {
            return velocity;
        }
        Vec3 horizontal = new Vec3(velocity.x, 0.0D, velocity.z);
        if (horizontal.lengthSqr() < 1.0E-7D || !this.isSpeedboatBowBlocked(horizontal)) {
            return velocity;
        }
        this.pendingSpeedboatBowImpactSpeed = horizontal.length();
        this.enginePower *= 0.35D;
        this.wheelSteering *= 0.5D;
        return new Vec3(0.0D, velocity.y, 0.0D);
    }

    private boolean isSpeedboatBowBlocked(Vec3 horizontal) {
        Vec3 direction = horizontal.normalize();
        Vec3 side = new Vec3(direction.z, 0.0D, -direction.x);
        AABB box = this.getBoundingBox();
        double distance = Math.max(this.getBbWidth() * 0.5D, this.getBbWidth() * this.collisionLengthScale() * 0.5D) + horizontal.length() + SPEEDBOAT_BOW_BLOCK_PROBE_DISTANCE;
        Vec3 bowCenter = this.position().add(direction.scale(distance));
        double[] sideOffsets = {-SPEEDBOAT_BOW_BLOCK_PROBE_HALF_WIDTH, 0.0D, SPEEDBOAT_BOW_BLOCK_PROBE_HALF_WIDTH};
        double[] yOffsets = {SPEEDBOAT_BOW_BLOCK_PROBE_LOW_Y, SPEEDBOAT_BOW_BLOCK_PROBE_HIGH_Y};
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (double yOffset : yOffsets) {
            for (double sideOffset : sideOffsets) {
                Vec3 sample = bowCenter.add(side.scale(sideOffset));
                cursor.set(sample.x, box.minY + yOffset, sample.z);
                BlockState state = this.level().getBlockState(cursor);
                if (!state.getCollisionShape(this.level(), cursor).isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean hasEngineEnergy(EngineInfo engine, boolean active) {
        int cost = this.scaledEngineEnergyCost(engine, active, 1.0D);
        return cost <= 0 || this.vehicleEnergy() >= cost;
    }

    private boolean consumeEngineEnergy(EngineInfo engine, boolean active) {
        return this.consumeEngineEnergyCost(this.scaledEngineEnergyCost(engine, active, 1.0D));
    }

    private int scaledEngineEnergyCost(EngineInfo engine, boolean active, double scale) {
        if (!active || engine.energyCostRate() <= 0 || this.maxVehicleEnergy() <= 0) {
            return 0;
        }
        double scaledCost = engine.energyCostRate() * Math.max(0.0D, scale);
        return Math.max(1, (int) Math.ceil(scaledCost));
    }

    private boolean consumeEngineEnergyCost(int cost) {
        if (cost <= 0) {
            return true;
        }
        int current = this.vehicleEnergy();
        if (current <= 0) {
            return false;
        }
        if (current < cost) {
            this.consumeEnergy(current);
            return false;
        }
        return this.consumeEnergy(cost);
    }

    private void tickServerSteeredLandMovement(EngineInfo engine, Vec3 velocity, int forwardAxis, int steeringAxis) {
        this.tickSteeredLandMovement(engine, velocity, forwardAxis, steeringAxis, true);
    }

    private void tickSteeredLandMovement(EngineInfo engine, Vec3 velocity, int forwardAxis, int steeringAxis, boolean engineSound) {
        if (engine.swControls()) { this.tickSwSurfaceMovement(engine, false, engineSound); return; }
        double mobility = this.mobilityMultiplier();
        Vec3 forward = this.landDriveForward();

        Vec3 horizontal = new Vec3(velocity.x, 0.0D, velocity.z);
        double horizontalSpeed = horizontal.length();
        if (forwardAxis > 0) {
            this.enginePower = Math.min(this.enginePower + (this.enginePower < 0.0D ? engine.acceleration() * 2.0D : engine.acceleration()), 1.0D);
        } else if (forwardAxis < 0) {
            this.enginePower = Math.max(this.enginePower - (this.enginePower > 0.0D ? engine.acceleration() * 2.0D : engine.acceleration()), -1.0D);
        } else {
            this.enginePower *= 0.97D;
        }
        if (this.input.brake()) {
            this.enginePower *= 0.6D;
        }
        if (steeringAxis != 0) {
            this.enginePower *= 0.98D;
        }

        this.applySwDriveDamage(engine);
        if (engineSound) {
            int cost = this.scaledEngineEnergyCost(engine, Math.abs(this.enginePower) > 1.0E-4D, Math.abs(this.enginePower));
            if (cost > 0 && !this.consumeEngineEnergyCost(cost)) {
                this.enginePower *= 0.95D;
            }
        }

        if (steeringAxis != 0) {
            this.wheelSteering += steeringAxis * engine.steeringSpeed();
        }
        this.wheelSteering *= Math.max(0.78D - 0.25D * horizontalSpeed, 0.1D);

        if (Math.abs(this.wheelSteering) > 1.0E-4D) {
            float previousYaw = this.getYRot();
            double yawDelta = Math.max(12.0D * horizontalSpeed, 0.0D) * this.wheelSteering * (this.enginePower > 0.0D ? 1.0D : -1.0D);
            if (this.setVehicleYawIfUnblocked(previousYaw + (float) yawDelta)) {
                this.yRotO = previousYaw;
            } else {
                this.enginePower *= 0.75D;
                this.wheelSteering *= 0.35D;
            }
        }

        double targetSpeed = (this.enginePower > 0.0D ? engine.maxForwardSpeed() : engine.maxReverseSpeed()) * mobility;
        velocity = velocity.add(forward.scale(0.15D * targetSpeed * this.enginePower));
        horizontal = new Vec3(velocity.x, 0.0D, velocity.z);
        horizontalSpeed = horizontal.length();

        double maxSpeed = (this.enginePower < 0.0D ? engine.maxReverseSpeed() : engine.maxForwardSpeed()) * mobility;
        if (horizontalSpeed > maxSpeed) {
            horizontal = horizontal.normalize().scale(maxSpeed);
            velocity = new Vec3(horizontal.x, velocity.y, horizontal.z);
        }

        double friction = this.input.brake() ? 0.55D : engine.friction();
        if (this.onGround()) {
            velocity = new Vec3(velocity.x * friction, velocity.y, velocity.z * friction);
        }
        if (!this.isNoGravity()) {
            velocity = velocity.add(0.0D, -GRAVITY, 0.0D);
        }

        this.moveGroundVehicle(velocity);
        if (engineSound) {
            this.tickEngineSound();
        }
    }

    private void moveGroundVehicle(Vec3 velocity) {
        if (this.usesSwControls()) {
            this.setDeltaMovement(velocity);
            this.move(MoverType.SELF, velocity);
            return;
        }
        Vec3 before = this.position();
        this.setDeltaMovement(velocity);
        this.move(MoverType.SELF, this.getDeltaMovement());
        Vec3 moved = this.position().subtract(before);
        if (moved.horizontalDistanceSqr() < 1.0E-7D && new Vec3(velocity.x, 0.0D, velocity.z).lengthSqr() > 1.0E-7D) {
            velocity = new Vec3(0.0D, velocity.y, 0.0D);
            this.enginePower *= 0.35D;
            this.wheelSteering *= 0.5D;
        }
        boolean unmannedLandVehicle = this.vehicleData().defaults().vehicleType() == VehicleType.LAND && this.getControllingPassenger() == null;
        double nextY = velocity.y;
        if (unmannedLandVehicle && !this.onGround() && !this.verticalCollisionBelow) {
            nextY = Math.min(nextY, moved.y - GRAVITY);
        }
        if (this.onGround() || this.verticalCollisionBelow) {
            nextY = moved.y > 0.0D ? Math.min(moved.y * 0.2D, 0.08D) : 0.0D;
            if (unmannedLandVehicle) {
                nextY = Math.min(0.0D, nextY);
            }
        } else if (this.verticalCollision && nextY > 0.0D) {
            nextY = 0.0D;
        }
        this.setDeltaMovement(moved.x * 0.98D * (this.horizontalImpactAxisThisMove == Direction.Axis.X ? 0.8D : 1.0D),
                (this.verticalImpactFeedbackThisMove ? Math.max(0.0D, -velocity.y * 0.8D) : nextY) * 0.98D,
                moved.z * 0.98D * (this.horizontalImpactAxisThisMove == Direction.Axis.Z ? 0.8D : 1.0D));
        if (moved.horizontalDistanceSqr() > 1.0E-7D || Math.abs(moved.y) > 1.0E-7D) {
            this.syncVelocity = true;
            this.needsSync = true;
        }
    }

    private Vec3 landDriveForward() {
        return this.horizontalDirection(this.getYRot());
    }

    private Vec3 helicopterLiftVector(double strength) {
        return this.rotateLocalDirectionWithPose(0.0D, strength, 0.0D, 1.0F);
    }

    private double helicopterAltitudeFromGround() {
        Vec3 start = this.position();
        Vec3 end = start.add(0.0D, -(HELICOPTER_ALTITUDE_LIMIT + HELICOPTER_ALTITUDE_SOFT_ZONE + 8.0D), 0.0D);
        HitResult hit = this.level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (hit.getType() == HitResult.Type.MISS) {
            return HELICOPTER_ALTITUDE_LIMIT + HELICOPTER_ALTITUDE_SOFT_ZONE + 1.0D;
        }
        return Math.max(0.0D, start.y - hit.getLocation().y);
    }

    public double rotateOffsetHeight() {
        return this.vehicleData().defaults().turret().renderPivotY();
    }

    private int steeringAxis() {
        return (this.input.right() ? 1 : 0) - (this.input.left() ? 1 : 0);
    }

    private boolean hasPlayerPassenger() {
        for (Entity passenger : this.getPassengers()) {
            if (passenger instanceof Player) {
                return true;
            }
        }
        return false;
    }

    private Vec3 horizontalDirection(float yaw) {
        double yawRadians = Math.toRadians(yaw);
        return new Vec3(-Math.sin(yawRadians), 0.0D, Math.cos(yawRadians));
    }

    /**
     * Server no longer spams one-shot engine sounds (hard cut-off / silence until close).
     * Engine loops are client {@link ttv.migami.jeg.vehicle.client.audio.VehicleEngineSoundInstance}.
     */
    private void tickEngineSound() {
        // intentionally empty — kept as call-site compatibility
    }

    /**
     * Client engine loop gate.
     * Occupied vehicles always hum. Unoccupied only when clearly active.
     */
    public boolean shouldPlayEngineSound() {
        if (!this.isAlive() || this.isRemoved()) {
            return false;
        }
        VehicleType type = this.vehicleData().defaults().vehicleType();
        if (type == VehicleType.ARTILLERY) {
            return false;
        }
        if (this.getControllingPassenger() != null) {
            return true;
        }
        Vec3 movement = this.getDeltaMovement();
        return switch (type) {
            case LAND, BOAT -> movement.horizontalDistanceSqr() > 0.0025D;
            // Empty heli/aircraft: residual rotor speed only (synced). Bare !onGround()
            // kept the loop humming forever after leave while still slightly airborne.
            case HELICOPTER, AIRCRAFT -> this.propellerSpeed() > 0.02F;
            case ARTILLERY -> false;
        };
    }

    public SoundEvent clientEngineSound() {
        return VehicleSoundHelper.engineSound(this);
    }

    private void tickServerAirMovement(EngineInfo engine) {
        if (this.vehicleData().defaults().vehicleType() == VehicleType.HELICOPTER) {
            this.tickServerHelicopterMovement(engine);
            return;
        }
        Vec3 velocity = this.getDeltaMovement();
        int forwardAxis = this.input.forwardAxis();
        int strafeAxis = this.input.strafeAxis();
        int verticalAxis = this.input.verticalAxis();
        boolean inputActive = forwardAxis != 0 || strafeAxis != 0 || verticalAxis != 0;
        boolean energyEmpty = this.maxVehicleEnergy() > 0 && this.vehicleEnergy() <= 0;
        boolean forcedDescent = !this.onGround() && (this.getControllingPassenger() == null || energyEmpty || this.isLowHealthDecayActive());
        boolean hasThrottle = !forcedDescent && this.consumeEngineEnergy(engine, inputActive);
        if (forcedDescent) {
            forwardAxis = 0;
            strafeAxis = 0;
            verticalAxis = 0;
        }
        double mobility = this.mobilityMultiplier();
        double verticalSpeedBeforeForces = velocity.y;

        float yaw = this.getYRot();
        double yawRadians = Math.toRadians(yaw);
        Vec3 forward = new Vec3(-Math.sin(yawRadians), 0.0D, Math.cos(yawRadians));
        Vec3 right = new Vec3(forward.z, 0.0D, -forward.x);
        Vec3 desired = forward.scale(forwardAxis).add(right.scale(strafeAxis * 0.65D)).add(0.0D, verticalAxis * 0.8D, 0.0D);
        if (hasThrottle && desired.lengthSqr() > 1.0E-4D) {
            velocity = velocity.add(desired.normalize().scale(engine.acceleration() * mobility));
        }

        double maxSpeed = engine.maxForwardSpeed() * mobility;
        if (!forcedDescent && velocity.length() > maxSpeed) {
            velocity = velocity.normalize().scale(maxSpeed);
        }
        double drag = this.input.brake() ? 0.82D : 0.94D;
        velocity = velocity.multiply(drag, 0.90D, drag);
        if (verticalAxis == 0) {
            velocity = velocity.add(0.0D, -AIRCRAFT_IDLE_DESCENT_ACCELERATION, 0.0D);
        }
        if (forcedDescent) {
            double descentTarget = Math.max(verticalSpeedBeforeForces - AIRCRAFT_FORCED_DESCENT_ACCELERATION, -AIRCRAFT_MAX_DESCENT_SPEED);
            velocity = new Vec3(velocity.x, Math.min(velocity.y, descentTarget), velocity.z);
        }

        this.setDeltaMovement(velocity);
        this.move(MoverType.SELF, this.getDeltaMovement());
    }

    private void tickServerHelicopterMovement(EngineInfo engine) {
        this.tickHelicopterMovement(engine, true);
    }

    private void tickHelicopterMovement(EngineInfo engine, boolean consumeEnergy) {
        if (engine.swControls()) { this.tickSwHelicopterMovement(engine, consumeEnergy); return; }
        Vec3 velocity = this.getDeltaMovement();
        double verticalSpeedBeforeDrag = velocity.y;
        int forwardAxis = this.input.forwardAxis();
        int verticalAxis = this.input.verticalAxis();
        int steeringAxis = this.steeringAxis();
        boolean up = verticalAxis > 0 || forwardAxis > 0;
        boolean down = verticalAxis < 0;
        boolean back = forwardAxis < 0 || this.input.brake();
        double mobility = this.mobilityMultiplier();
        LivingEntity pilot = this.getControllingPassenger() instanceof LivingEntity living ? living : null;
        float currentRotorSpeed = this.propellerSpeed();
        double powerAdd = engine.increment();
        double powerReduce = engine.decrement();
        double pitchSpeed = engine.pitchSpeed();
        double yawSpeed = engine.yawSpeed();
        double rollSpeed = engine.rollSpeed();
        double liftSpeed = engine.liftSpeed();
        boolean engineEnergyActive = up || down || back || this.engineStart || this.engineStartOver || Math.abs(this.enginePower) > 1.0E-4D;
        double helicopterEnergyScale = Math.max(8.3333D * Math.abs(this.enginePower), engineEnergyActive ? 1.0E-4D : 0.0D);
        boolean hasEnergy = !consumeEnergy || this.hasEngineEnergy(engine, engineEnergyActive);
        boolean hasPlayerPassenger = this.hasPlayerPassenger();
        double altitude = this.helicopterAltitudeFromGround();
        double altitudeLimitFactor = MthCompat.clamp((HELICOPTER_ALTITUDE_LIMIT + HELICOPTER_ALTITUDE_SOFT_ZONE - altitude) / HELICOPTER_ALTITUDE_SOFT_ZONE, 0.0D, 1.0D);
        boolean altitudeLimited = altitudeLimitFactor <= 0.0D;
        boolean lowHealthDescent = this.isLowHealthDecayActive();
        boolean forcedDescent = !this.onGround() && (pilot == null || !hasEnergy || lowHealthDescent);
        boolean rotorIdleLocked = this.onGround() && pilot == null && currentRotorSpeed <= 0.005F;
        if (rotorIdleLocked) {
            up = false;
            down = false;
            back = false;
            this.enginePower = 0.0D;
            this.engineStart = false;
            this.engineStartOver = false;
            this.holdTick = 0;
            this.holdPowerTick = 0;
        }
        if (!hasEnergy) {
            up = false;
            down = false;
            back = false;
            if (this.onGround()) {
                this.enginePower = 0.0D;
                this.engineStart = false;
                this.engineStartOver = false;
            }
        }
        if (altitudeLimited) {
            up = false;
        }

        if (this.onGround()) {
            velocity = velocity.multiply(0.8D, 1.0D, 0.8D);
        } else {
            this.setRoll(this.roll() * (back ? 0.9F : 0.99F));
            float drag = (float) MthCompat.clamp(0.95F - 0.015F * velocity.length(), 0.5F, 0.99F);
            velocity = velocity.add(this.horizontalDirection(this.getYRot()).scale((this.getXRot() < 0.0F ? -0.035D : this.getXRot() > 0.0F ? 0.035D : 0.0D) * velocity.length()));
            velocity = velocity.multiply(drag, 0.95D, drag);
        }

        if (this.isInWater()) {
            velocity = velocity.multiply(0.6D, 0.6D, 0.6D);
        }

        if (!lowHealthDescent && this.vehicleHealth() > 0.1F * this.maxVehicleHealth()) {
            if (pilot == null) {
                this.holdTick = 0;
                this.holdPowerTick = 0;
                this.setRoll(this.roll() * 0.98F);
                this.xRotO = this.getXRot();
                this.setXRot(this.getXRot() * 0.98F);
                velocity = velocity.multiply(0.96D, hasPlayerPassenger ? 0.98D : 0.94D, 0.96D);
            } else {
                if (this.input.right()) {
                    this.holdTick++;
                    this.wheelSteering -= 2.0D * Math.min(this.holdTick, 7) * this.enginePower;
                } else if (this.input.left()) {
                    this.holdTick++;
                    this.wheelSteering += 2.0D * Math.min(this.holdTick, 7) * this.enginePower;
                } else {
                    this.holdTick = 0;
                }

                if (!this.isFreeLookInputDown()) {
                    float mousePitch = this.input.mouseY();
                    float mouseYaw = this.input.mouseX();
                    this.xRotO = this.getXRot();
                    this.setXRot(MthCompat.clamp(this.getXRot() + (this.onGround() ? 0.0F : 1.5F) * (float) pitchSpeed * mousePitch * currentRotorSpeed, -50.0F, 40.0F));
                    this.setRoll((float) (this.roll() - rollSpeed * (this.wheelSteering + (this.onGround() ? 0.0D : 0.25D) * mouseYaw * currentRotorSpeed)));
                }

                float mouseYaw = this.input.mouseX();
                this.yRotO = this.getYRot();
                this.setYRot(this.getYRot() + (float) (yawSpeed * MthCompat.clamp((this.onGround() ? 0.1D : 2.0D) * mouseYaw * currentRotorSpeed + (this.isSubEngineDamaged() ? 25.0D : 0.0D) * currentRotorSpeed, -10.0D, 10.0D)));
                this.updateVehicleBoundingBox();
            }

            if (!hasEnergy) {
                this.enginePower *= 0.995D;
                this.engineStart = false;
                this.engineStartOver = false;
            } else if (pilot == null) {
                // Unmanned: coast residual power so blades/sound spin down after leave.
                // Do not run piloted idle logic (which can hold or even increase power).
                if (!hasPlayerPassenger) {
                    if (this.onGround()) {
                        this.enginePower = Math.max(0.0D, this.enginePower * 0.94D - 0.0005D);
                        // Snap dead power so residual rotor does not linger for many seconds.
                        if (this.enginePower < 0.001D) {
                            this.enginePower = 0.0D;
                            this.engineStart = false;
                            this.engineStartOver = false;
                        }
                    } else {
                        this.enginePower = Math.max(this.engineStartOver ? 0.01D : 0.0D, this.enginePower * 0.997D);
                    }
                } else if (this.engineStartOver) {
                    this.enginePower *= 0.99D;
                }
            } else {
                if (!this.engineStart && up) {
                    this.engineStart = true;
                    if (!this.level().isClientSide()) {
                        SoundEvent sound = VehicleSoundHelper.engineStartSound(this);
                        if (sound != null) {
                            // Short start cue only (loop is client-side)
                            this.level().playSound(null, this, sound, this.getSoundSource(), 1.2F, 1.0F);
                        }
                    }
                }
                if (up && this.engineStartOver) {
                    this.holdPowerTick++;
                    this.enginePower = Math.min(this.enginePower + 0.00045D * powerAdd * Math.min(this.holdPowerTick, 8), 0.105D);
                }
                if (this.engineStartOver) {
                    if (down) {
                        this.holdPowerTick++;
                        this.enginePower = Math.max(this.enginePower - 0.001D * powerReduce * Math.min(this.holdPowerTick, 5), this.onGround() ? 0.0D : 0.025D / liftSpeed);
                    } else if (back) {
                        this.holdPowerTick++;
                        this.enginePower = Math.max(this.enginePower - 0.001D * powerReduce * Math.min(this.holdPowerTick, 5), this.onGround() ? 0.0D : 0.04D / liftSpeed);
                    }
                }
                if (altitudeLimited && this.engineStartOver) {
                    this.enginePower = Math.max(this.enginePower - 0.0015D * powerReduce, 0.0D);
                }
                if (this.engineStart && !this.engineStartOver) {
                    this.enginePower = Math.min(this.enginePower + 0.0012D * powerAdd, 0.045D);
                }
                if (!(up || down || back) && this.engineStartOver) {
                    if (velocity.y < 0.0D) {
                        this.enginePower = Math.min(this.enginePower + 0.00015D, 0.105D);
                    } else {
                        this.enginePower = Math.max(this.enginePower - (this.onGround() ? 0.00005D : 0.00045D), 0.0D);
                    }
                    this.holdPowerTick = 0;
                }
            }
        } else if (!this.onGround() && this.engineStartOver) {
            this.enginePower = Math.max(this.enginePower - 0.0003D, 0.01D);
            this.destroyRot += 0.08F;
            float diffX = 45.0F - this.getXRot();
            float diffZ = -20.0F - this.roll();
            this.xRotO = this.getXRot();
            this.setXRot(this.getXRot() + diffX * 0.05F * currentRotorSpeed);
            this.yRotO = this.getYRot();
            this.setYRot(this.getYRot() + this.destroyRot);
            this.setRoll(this.roll() + diffZ * 0.1F * currentRotorSpeed);
            velocity = velocity.add(0.0D, -this.destroyRot * 0.004D, 0.0D);
        }

        if (this.isEngineDamaged()) {
            this.enginePower *= 0.98D;
        }
        this.wheelSteering *= 0.9D;
        if (rotorIdleLocked) {
            this.enginePower = 0.0D;
            this.engineStart = false;
            this.engineStartOver = false;
            this.holdTick = 0;
            this.holdPowerTick = 0;
        }

        float nextRotorSpeed = (float) Mth.lerp(0.18F, currentRotorSpeed, (float) this.enginePower);
        float liftRotorSpeed = nextRotorSpeed;
        if (rotorIdleLocked) {
            nextRotorSpeed = 0.0F;
            liftRotorSpeed = 0.0F;
        }
        // Ground + no pilot + engine dead: hard-stop residual rotor (avoids long asymptotic tail
        // that looks like "a few more spins" after a no-power dismount).
        if (pilot == null && this.onGround() && this.enginePower <= 1.0E-4D && nextRotorSpeed < 0.02F) {
            nextRotorSpeed = 0.0F;
            liftRotorSpeed = 0.0F;
            this.enginePower = 0.0D;
            this.engineStart = false;
            this.engineStartOver = false;
        }
        if (!rotorIdleLocked && nextRotorSpeed > 0.0F && !this.onGround() && (velocity.y < -1.0E-4D || forcedDescent)) {
            nextRotorSpeed = Math.max(nextRotorSpeed, HELICOPTER_DESCENT_ROTOR_SPEED);
        }
        // Speed is synced; visual angle is advanced every tick in tickPropellerVisual().
        this.entityData.set(DATA_PROPELLER_SPEED, nextRotorSpeed <= 0.0F ? 0.0F : nextRotorSpeed * 0.9995F);

        if (consumeEnergy && this.engineStart) {
            int cost = this.scaledEngineEnergyCost(engine, true, helicopterEnergyScale);
            if (!this.consumeEngineEnergyCost(cost)) {
                this.engineStart = false;
                this.engineStartOver = false;
                this.enginePower *= 0.995D;
            }
        }

        double verticalSpeedBeforeGravity = velocity.y;
        Vec3 lift = this.helicopterLiftVector(liftRotorSpeed * liftSpeed * mobility * altitudeLimitFactor);
        velocity = velocity.add(0.0D, -0.06D, 0.0D).add(lift);
        if (forcedDescent) {
            double descentTarget = Math.max(verticalSpeedBeforeDrag - HELICOPTER_FORCED_DESCENT_ACCELERATION, -HELICOPTER_MAX_DESCENT_SPEED);
            velocity = new Vec3(velocity.x, Math.min(velocity.y, descentTarget), velocity.z);
        }
        if (altitudeLimited && velocity.y > 0.0D) {
            velocity = new Vec3(velocity.x, velocity.y * 0.25D, velocity.z);
        }

        if (this.enginePower > 0.04D) {
            this.engineStartOver = true;
        }
        if (this.enginePower < 0.0004D) {
            this.engineStart = false;
            this.engineStartOver = false;
        }

        double maxHorizontalSpeed = engine.maxForwardSpeed() * mobility;
        Vec3 horizontalVelocity = new Vec3(velocity.x, 0.0D, velocity.z);
        if (horizontalVelocity.length() > maxHorizontalSpeed) {
            horizontalVelocity = horizontalVelocity.normalize().scale(maxHorizontalSpeed);
            velocity = new Vec3(horizontalVelocity.x, velocity.y, horizontalVelocity.z);
        }

        this.moveHelicopter(new Vec3(velocity.x, MthCompat.clamp(velocity.y, -HELICOPTER_MAX_DESCENT_SPEED, 0.45D), velocity.z));
        this.warnHelicopterDangerousDescent(forcedDescent, altitude);
    }

    private void warnHelicopterDangerousDescent(boolean forcedDescent, double altitude) {
        if (this.level().isClientSide()
                || (!forcedDescent && (altitude <= HELICOPTER_DANGEROUS_DESCENT_WARNING_MIN_ALTITUDE
                || this.getDeltaMovement().y >= -HELICOPTER_SAFE_DESCENT_SPEED))) {
            return;
        }
        String warningKey = this.helicopterDangerWarningKey(forcedDescent);
        this.showVehicleWarning(warningKey);
        for (Entity passenger : this.getPassengers()) {
            if (passenger instanceof ServerPlayer player) {
                this.playVehicleWarningSound(warningKey, VehicleSoundHelper.missileWarning(), HELICOPTER_DANGEROUS_DESCENT_WARNING_VOLUME, 1.0F);
            }
        }
    }

    private String helicopterDangerWarningKey(boolean forcedDescent) {
        if (forcedDescent) {
            return "message.jeg.vehicle.helicopter_low_speed_warning";
        }
        if (this.isLowHealthDecayActive()) {
            return "message.jeg.vehicle.helicopter_critical_damage_warning";
        }
        if (this.maxVehicleEnergy() > 0 && this.vehicleEnergy() <= 0) {
            return "message.jeg.vehicle.helicopter_power_loss_warning";
        }
        return "message.jeg.vehicle.helicopter_low_speed_warning";
    }

    private void moveHelicopter(Vec3 velocity) {
        Vec3 before = this.position();
        this.setDeltaMovement(velocity);
        this.move(MoverType.SELF, velocity);
        Vec3 moved = this.position().subtract(before);
        if (moved.lengthSqr() > 1.0E-7D || this.horizontalCollision || this.verticalCollision) {
            this.syncVelocity = true;
            this.needsSync = true;
        }
    }

    private void tickServerBoatMovement(EngineInfo engine) {
        this.tickBoatMovement(engine, true);
    }

    private void applySwDriveDamage(EngineInfo engine) {
        if (!this.vehicleData().defaults().damageProfile().superbWarfare()) return;
        VehicleType type = this.vehicleData().defaults().vehicleType();
        if (type == VehicleType.LAND) {
            if (this.isLeftWheelDamaged() && this.isRightWheelDamaged()) this.enginePower *= .93D;
            else if (this.isLeftWheelDamaged() || this.isRightWheelDamaged()) {
                this.enginePower *= .975D;
                if (this.onGround()) {
                    double signedSpeed = this.getDeltaMovement().dot(this.getViewVector(1));
                    this.setYRot(this.getYRot() - (float) ((this.isLeftWheelDamaged() ? 3 : -3) * signedSpeed));
                    this.updateVehicleBoundingBox();
                }
            }
        }
        if (this.isEngineDamaged()) this.enginePower *= engine.type() == ttv.migami.jeg.vehicle.data.subdata.EngineType.TRACK ? .96D : .875D;
    }

    private double mobilityMultiplier() {
        if (this.vehicleData().defaults().damageProfile().superbWarfare()
                && this.vehicleData().defaults().vehicleType() != VehicleType.AIRCRAFT) return 1.0D;
        if (this.vehicleData().defaults().damageProfile().superbWarfare()) {
            return (this.isEngineDamaged() ? .96D : 1.0D) * (this.isSubEngineDamaged() ? .96D : 1.0D);
        }
        double multiplier = this.isEngineDamaged() ? 0.35D : 1.0D;
        if (this.isLeftWheelDamaged()) {
            multiplier *= 0.75D;
        }
        if (this.isRightWheelDamaged()) {
            multiplier *= 0.75D;
        }
        return Math.max(0.2D, multiplier);
    }

    private void applyPassengerYaw() {
        if (this.usesSwControls()) return;
        Entity passenger = this.getControllingPassenger();
        VehicleType type = this.vehicleData().defaults().vehicleType();
        if (passenger == null || this.isFreeLookInputDown() || type == VehicleType.LAND || type == VehicleType.HELICOPTER || type == VehicleType.AIRCRAFT) {
            return;
        }
        int fallbackIndex = this.getPassengers().indexOf(passenger);
        if (fallbackIndex >= 0 && this.usesArticulatedSeatTransform(this.seatForPassenger(passenger, fallbackIndex))) {
            return;
        }
        this.setYRot(passenger.getYRot());
        this.yRotO = this.getYRot();
    }

    @Override
    public void positionRider(@NotNull Entity passenger, @NotNull MoveFunction callback) {
        if (!this.hasPassenger(passenger)) {
            return;
        }
        int fallbackIndex = this.getPassengers().indexOf(passenger);
        SeatInfo seat = this.seatForPassenger(passenger, fallbackIndex);
        Vec3 offset = this.seatOffset(seat, 0.0D, 1.0F);
        callback.accept(passenger, this.getX() + offset.x, this.getY() + offset.y, this.getZ() + offset.z);
        if (this.usesSwControls()) this.clampSwPassengerView(passenger);
        if (passenger instanceof LivingEntity living) {
            living.fallDistance = 0.0F;
        }
    }

    private Vec3 rotateSeatOffset(SeatInfo seat) {
        return this.seatOffset(seat, 0.0D, 1.0F);
    }

    private Vec3 seatOffset(SeatInfo seat, double eyeHeight, float partialTick) {
        if (this.usesSwControls()) {
            return this.swPosition(seat.transform(), new Vec3(seat.x(), seat.y() + eyeHeight, seat.z()), partialTick)
                    .subtract(this.interpolatedVehiclePosition(partialTick));
        }
        if (this.usesVehiclePoseTransform()) {
            return this.rotateLocalOffsetWithPose(seat.x(), seat.y() + eyeHeight, seat.z(), partialTick);
        }
        return this.rotateLocalOffset(seat.x(), seat.y() + eyeHeight, seat.z(), partialTick);
    }

    public boolean usesVehiclePoseTransform() {
        if (this.usesSwControls()) return true;
        VehicleType type = this.vehicleData().defaults().vehicleType();
        return type == VehicleType.HELICOPTER || type == VehicleType.AIRCRAFT;
    }

    public Vec3 vehiclePoseOffset(double localX, double localY, double localZ, float partialTick) {
        return this.rotateLocalOffsetWithPose(localX, localY, localZ, partialTick);
    }

    private Vec3 firstPersonSeatCameraOffset(double localX, double localY, double localZ, float partialTick) {
        if (this.usesVehiclePoseTransform()) {
            return this.rotateLocalOffsetWithPose(localX, localY, localZ, partialTick);
        }
        return this.rotateLocalOffset(localX, localY, localZ, partialTick);
    }

    private Vec3 simulatedThirdPersonCameraPosition(Entity passenger, CameraPos camera, float partialTick) {
        Vec3 view = passenger.getViewVector(partialTick);
        double x = Mth.lerp(partialTick, passenger.xo, passenger.getX()) - camera.simulatedThirdPersonDistance() * view.x;
        double y = Mth.lerp(partialTick, passenger.yo + passenger.getEyeHeight() + camera.simulatedThirdPersonHeight(), passenger.getEyeY() + camera.simulatedThirdPersonHeight())
                - camera.simulatedThirdPersonDistance() * view.y;
        double z = Mth.lerp(partialTick, passenger.zo, passenger.getZ()) - camera.simulatedThirdPersonDistance() * view.z;
        return new Vec3(x, y, z);
    }

    private Vec3 fixedSeatCameraPosition(CameraPos camera, float partialTick) {
        if ("barrel".equalsIgnoreCase(camera.transform())) {
            return this.articulatedBarrelPosition(camera.x(), camera.y(), camera.z(), partialTick);
        }
        Vec3 offset = this.usesVehiclePoseTransform()
                ? this.rotateLocalOffsetWithPose(camera.x(), camera.y(), camera.z(), partialTick)
                : this.rotateLocalOffset(camera.x(), camera.y(), camera.z(), partialTick);
        return this.interpolatedVehiclePosition(partialTick).add(offset);
    }

    private boolean usesArticulatedSeatTransform(SeatInfo seat) {
        return this.vehicleData().defaults().turret().enabled() && seat.index() == this.vehicleData().defaults().turret().seatIndex();
    }

    private boolean usesArticulatedTurretAim(LivingEntity shooter) {
        VehicleWeaponInfo weapon = this.selectedWeapon(shooter);
        if (weapon == null || !this.vehicleData().defaults().turret().enabled()) {
            return false;
        }
        int turretSeat = this.vehicleData().defaults().turret().seatIndex();
        return this.canUseSelectedWeapon(shooter, weapon)
                && this.seatIndexForPassenger(shooter, this.getPassengers().indexOf(shooter)) == turretSeat
                && (!weapon.guided() || this.guidedWeaponsUseArticulatedTurret());
    }

    private boolean usesArticulatedTurretMuzzle(VehicleWeaponInfo weapon) {
        return this.vehicleData().defaults().turret().enabled()
                && weapon.hasMuzzle()
                && (!weapon.guided() || this.guidedWeaponsUseArticulatedTurret());
    }

    private Vec3 rotateLocalOffset(double localX, double localY, double localZ) {
        return this.rotateLocalOffset(localX, localY, localZ, 1.0F);
    }

    private Vec3 rotateLocalOffset(double localX, double localY, double localZ, float partialTick) {
        double yaw = Math.toRadians(Mth.lerp(partialTick, this.yRotO, this.getYRot()));
        double cos = Math.cos(yaw);
        double sin = Math.sin(yaw);
        double x = localX * cos - localZ * sin;
        double z = localX * sin + localZ * cos;
        return new Vec3(x, localY, z);
    }

    private Vec3 toLocalVehicleSpace(Vec3 world) {
        double dx = world.x - this.getX();
        double dz = world.z - this.getZ();
        double yaw = Math.toRadians(this.getYRot());
        double cos = Math.cos(yaw);
        double sin = Math.sin(yaw);
        double x = dx * cos + dz * sin;
        double z = -dx * sin + dz * cos;
        return new Vec3(x, world.y - this.getY(), z);
    }

    private Vec3 rotateLocalOffsetWithPose(double localX, double localY, double localZ, float partialTick) {
        Vec3 origin = this.interpolatedVehiclePosition(partialTick);
        Vector4d worldPosition = this.vehiclePoseTransform(partialTick).transform(new Vector4d(localX, localY, localZ, 1.0D));
        return new Vec3(worldPosition.x - origin.x, worldPosition.y - origin.y, worldPosition.z - origin.z);
    }

    private Vec3 rotateLocalOffsetWithPoseNoRoll(double localX, double localY, double localZ, float partialTick) {
        Vec3 origin = this.interpolatedVehiclePosition(partialTick);
        Vector4d worldPosition = this.vehiclePoseTransformNoRoll(partialTick).transform(new Vector4d(localX, localY, localZ, 1.0D));
        return new Vec3(worldPosition.x - origin.x, worldPosition.y - origin.y, worldPosition.z - origin.z);
    }

    private Vec3 rotateLocalDirectionWithPose(double localX, double localY, double localZ, float partialTick) {
        Vector4d localOrigin = this.vehiclePoseRotation(partialTick).transform(new Vector4d(0.0D, 0.0D, 0.0D, 1.0D));
        Vector4d worldDirection = this.vehiclePoseRotation(partialTick).transform(new Vector4d(localX, localY, localZ, 1.0D));
        return new Vec3(worldDirection.x - localOrigin.x, worldDirection.y - localOrigin.y, worldDirection.z - localOrigin.z);
    }

    private Matrix4d vehiclePoseTransform(float partialTick) {
        Vec3 origin = this.interpolatedVehiclePosition(partialTick);
        double pivotY = this.rotateOffsetHeight();
        Matrix4d transform = new Matrix4d();
        transform.translate(origin.x, origin.y + pivotY, origin.z);
        transform.rotate(Axis.YP.rotationDegrees(-Mth.lerp(partialTick, this.yRotO, this.getYRot())));
        transform.rotate(Axis.XP.rotationDegrees(Mth.lerp(partialTick, this.xRotO, this.getXRot())));
        transform.rotate(Axis.ZP.rotationDegrees(this.roll(partialTick)));
        transform.translate(0.0D, -pivotY, 0.0D);
        return transform;
    }

    private Matrix4d vehiclePoseTransformNoRoll(float partialTick) {
        Vec3 origin = this.interpolatedVehiclePosition(partialTick);
        double pivotY = this.rotateOffsetHeight();
        Matrix4d transform = new Matrix4d();
        transform.translate(origin.x, origin.y + pivotY, origin.z);
        transform.rotate(Axis.YP.rotationDegrees(-Mth.lerp(partialTick, this.yRotO, this.getYRot())));
        transform.rotate(Axis.XP.rotationDegrees(Mth.lerp(partialTick, this.xRotO, this.getXRot())));
        transform.translate(0.0D, -pivotY, 0.0D);
        return transform;
    }

    private Matrix4d vehiclePoseRotation(float partialTick) {
        Matrix4d transform = new Matrix4d();
        transform.rotate(Axis.YP.rotationDegrees(-Mth.lerp(partialTick, this.yRotO, this.getYRot())));
        transform.rotate(Axis.XP.rotationDegrees(Mth.lerp(partialTick, this.xRotO, this.getXRot())));
        transform.rotate(Axis.ZP.rotationDegrees(this.roll(partialTick)));
        return transform;
    }

    private Vec3 articulatedTurretOffset(double localX, double localY, double localZ, float partialTick) {
        var turret = this.vehicleData().defaults().turret();
        Vec3 turretOrigin = this.rotateLocalOffset(turret.originX(), turret.originY(), turret.originZ(), partialTick);
        Vec3 turretLocal = this.rotateLocalOffsetByYaw(localX, localY, localZ, this.articulatedWorldTurretYaw(partialTick));
        return turretOrigin.add(turretLocal);
    }

    private Vec3 articulatedBarrelPosition(double localX, double localY, double localZ, float partialTick) {
        if (this.usesSwControls()) return this.swPosition("barrel", new Vec3(localX, localY, localZ), partialTick);
        var turret = this.vehicleData().defaults().turret();
        Vec3 barrelOrigin = this.articulatedTurretOffset(turret.barrelX(), turret.barrelY(), turret.barrelZ(), partialTick);
        return this.interpolatedVehiclePosition(partialTick)
                .add(barrelOrigin)
                .add(this.rotateLocalOffsetByYawAndPitch(localX, localY, localZ, this.articulatedWorldTurretYaw(partialTick), this.articulatedTurretPitch(partialTick)));
    }

    private Vec3 articulatedBarrelDirection(float partialTick) {
        if (this.usesSwControls()) return this.swDirection("barrel", this.getControllingPassenger(), partialTick);
        return this.rotateLocalOffsetByYawAndPitch(0.0D, 0.0D, 1.0D, this.articulatedWorldTurretYaw(partialTick), this.articulatedTurretPitch(partialTick));
    }

    private float articulatedWorldTurretYaw(float partialTick) {
        return Mth.lerp(partialTick, this.yRotO, this.getYRot()) - this.turretYaw(partialTick);
    }

    private float articulatedTurretPitch(float partialTick) {
        return this.turretPitch(partialTick);
    }

    private Vec3 rotateLocalOffsetByYawAndPitch(double localX, double localY, double localZ, float yaw, float pitch) {
        double pitchRadians = Math.toRadians(pitch);
        double cosPitch = Math.cos(pitchRadians);
        double sinPitch = Math.sin(pitchRadians);
        double pitchedY = localY * cosPitch - localZ * sinPitch;
        double pitchedZ = localY * sinPitch + localZ * cosPitch;
        return this.rotateLocalOffsetByYaw(localX, pitchedY, pitchedZ, yaw);
    }

    private Vec3 rotateLocalOffsetByYaw(double localX, double localY, double localZ, float yaw) {
        double yawRadians = Math.toRadians(yaw);
        double cos = Math.cos(yawRadians);
        double sin = Math.sin(yawRadians);
        double x = localX * cos - localZ * sin;
        double z = localX * sin + localZ * cos;
        return new Vec3(x, localY, z);
    }

    private float yRotFromVector(Vec3 vec3) {
        return (float) -Math.toDegrees(Math.atan2(vec3.x, vec3.z));
    }

    private float xRotFromVector(Vec3 vec3) {
        return (float) -Math.toDegrees(Math.atan2(vec3.y, vec3.horizontalDistance()));
    }

    private Vec3 interpolatedVehiclePosition(float partialTick) {
        return new Vec3(
                Mth.lerp(partialTick, this.xo, this.getX()),
                Mth.lerp(partialTick, this.yo, this.getY()),
                Mth.lerp(partialTick, this.zo, this.getZ())
        );
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putString(TAG_VEHICLE_ID, this.entityData.get(DATA_VEHICLE_ID));
        output.putFloat(TAG_HEALTH, this.vehicleHealth());
        output.putInt(TAG_ENERGY, this.vehicleEnergy());
        output.putInt(TAG_REPAIR_COOLDOWN, this.repairCooldown);
        output.putInt(TAG_SELECTED_WEAPON, this.entityData.get(DATA_SELECTED_WEAPON));
        ValueOutput.ValueOutputList selectedWeapons = output.childrenList(TAG_SELECTED_WEAPONS);
        int seatCount = this.vehicleData().defaults().seats().size();
        for (int seatIndex = 0; seatIndex < seatCount; seatIndex++) {
            ValueOutput selectedWeaponTag = selectedWeapons.addChild();
            selectedWeaponTag.putInt(TAG_SEAT_INDEX, seatIndex);
            selectedWeaponTag.putInt(TAG_LOADED_WEAPON_SLOT, this.selectedVehicleWeaponIndexForSeat(seatIndex));
        }
        ValueOutput.ValueOutputList loadedAmmo = output.childrenList(TAG_LOADED_WEAPON_AMMO);
        for (Map.Entry<Integer, Integer> entry : this.loadedAmmoByWeaponSlot.entrySet()) {
            ValueOutput weaponTag = loadedAmmo.addChild();
            weaponTag.putInt(TAG_LOADED_WEAPON_SLOT, entry.getKey());
            weaponTag.putInt(TAG_LOADED_WEAPON_COUNT, entry.getValue());
        }
        output.putInt(TAG_DECOY_COOLDOWN, this.decoyCooldown);
        output.putFloat(TAG_LEFT_WHEEL_HEALTH, this.leftWheelHealth);
        output.putFloat(TAG_RIGHT_WHEEL_HEALTH, this.rightWheelHealth);
        output.putFloat(TAG_ENGINE_HEALTH, this.engineHealth);
        output.putFloat(TAG_SUB_ENGINE_HEALTH, this.subEngineHealth);
        output.putFloat(TAG_TURRET_HEALTH, this.turretHealth);
        output.putInt("PartDamageVersion", 1);
        output.putInt("PartDamageFlags", (this.isLeftWheelDamaged() ? 1 : 0) | (this.isRightWheelDamaged() ? 2 : 0)
                | (this.isEngineDamaged() ? 4 : 0) | (this.isSubEngineDamaged() ? 8 : 0) | (this.isTurretDamaged() ? 16 : 0));
        output.putBoolean("CrashDamage", this.crashDamage);
        if (this.lastDamageAttacker != null) output.putString("LastDamageAttacker", this.lastDamageAttacker.toString());
        if (!this.persistentData.isEmpty()) {
            output.store(TAG_PERSISTENT_DATA, CompoundTag.CODEC, this.persistentData.copy());
        }
        ValueOutput.ValueOutputList seats = output.childrenList(TAG_SEAT_ASSIGNMENTS);
        for (Map.Entry<UUID, Integer> assignment : this.seatAssignments.entrySet()) {
            ValueOutput seat = seats.addChild();
            seat.putString(TAG_SEAT_PASSENGER, assignment.getKey().toString());
            seat.putInt(TAG_SEAT_INDEX, assignment.getValue());
        }
        ContainerHelper.saveAllItems(output.child(TAG_ITEMS), this.inventory.getItems());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        this.selectedWeaponSlotBySeat.clear();
        this.entityData.set(DATA_VEHICLE_ID, input.getStringOr(TAG_VEHICLE_ID, this.entityData.get(DATA_VEHICLE_ID)));
        float health = input.getFloatOr(TAG_HEALTH, this.maxVehicleHealth());
        this.entityData.set(DATA_HEALTH, MthCompat.clamp(health, 0.0F, this.maxVehicleHealth()));
        int energy = input.getIntOr(TAG_ENERGY, this.maxVehicleEnergy());
        this.entityData.set(DATA_ENERGY, MthCompat.clamp(energy, 0, this.maxVehicleEnergy()));
        this.repairCooldown = input.getIntOr(TAG_REPAIR_COOLDOWN, 0);
        this.entityData.set(DATA_SELECTED_WEAPON, this.readSelectedWeapon(input));
        this.readSelectedWeaponsBySeat(input);
        this.readLoadedWeaponAmmo(input);
        this.activeReloadWeaponSlot = -1;
        this.activeReloadTicks = 0;
        this.decoyCooldown = input.getIntOr(TAG_DECOY_COOLDOWN, 0);
        this.leftWheelHealth = input.getFloatOr(TAG_LEFT_WHEEL_HEALTH, PART_MAX_HEALTH);
        this.rightWheelHealth = input.getFloatOr(TAG_RIGHT_WHEEL_HEALTH, PART_MAX_HEALTH);
        this.engineHealth = input.getFloatOr(TAG_ENGINE_HEALTH, PART_MAX_HEALTH);
        this.subEngineHealth = input.getFloatOr(TAG_SUB_ENGINE_HEALTH, PART_MAX_HEALTH);
        this.turretHealth = input.getFloatOr(TAG_TURRET_HEALTH, PART_MAX_HEALTH);
        int version = input.getIntOr("PartDamageVersion", 0);
        int flags = input.getIntOr("PartDamageFlags", 0);
        this.crashDamage = input.getBooleanOr("CrashDamage", false);
        try { this.lastDamageAttacker = UUID.fromString(input.getStringOr("LastDamageAttacker", "")); }
        catch (IllegalArgumentException ignored) { this.lastDamageAttacker = null; }
        this.leftWheelHealth = Math.min(PART_MAX_HEALTH, VehicleDamageProfile.migratePart(this.leftWheelHealth, version));
        this.entityData.set(DATA_LEFT_WHEEL_DAMAGED, (flags & 1) != 0 || (version == 0 && this.leftWheelHealth <= 0));
        this.rightWheelHealth = Math.min(PART_MAX_HEALTH, VehicleDamageProfile.migratePart(this.rightWheelHealth, version));
        this.entityData.set(DATA_RIGHT_WHEEL_DAMAGED, (flags & 2) != 0 || (version == 0 && this.rightWheelHealth <= 0));
        this.engineHealth = Math.min(PART_MAX_HEALTH, VehicleDamageProfile.migratePart(this.engineHealth, version));
        this.entityData.set(DATA_ENGINE_DAMAGED, (flags & 4) != 0 || (version == 0 && this.engineHealth <= 0));
        this.subEngineHealth = Math.min(PART_MAX_HEALTH, VehicleDamageProfile.migratePart(this.subEngineHealth, version));
        this.entityData.set(DATA_SUB_ENGINE_DAMAGED, (flags & 8) != 0 || (version == 0 && this.subEngineHealth <= 0));
        this.turretHealth = Math.min(PART_MAX_HEALTH, VehicleDamageProfile.migratePart(this.turretHealth, version));
        this.entityData.set(DATA_TURRET_DAMAGED, (flags & 16) != 0 || (version == 0 && this.turretHealth <= 0));
        this.clearPersistentData();
        input.read(TAG_PERSISTENT_DATA, CompoundTag.CODEC).ifPresent(this.persistentData::merge);
        this.readSeatAssignments(input);
        this.syncPartDamageFlags();
        input.child(TAG_ITEMS).ifPresent(items -> ContainerHelper.loadAllItems(items, this.inventory.getItems()));
        this.syncSelectedWeaponAmmoState();
    }

    private void clearPersistentData() {
        for (String key : Set.copyOf(this.persistentData.keySet())) {
            this.persistentData.remove(key);
        }
    }

    private int readSelectedWeapon(ValueInput input) {
        int weaponCount = this.vehicleData().defaults().weapons().size();
        if (weaponCount <= 0) {
            return 0;
        }
        return MthCompat.clamp(input.getIntOr(TAG_SELECTED_WEAPON, 0), 0, weaponCount - 1);
    }

    private void readSelectedWeaponsBySeat(ValueInput input) {
        int seatCount = this.vehicleData().defaults().seats().size();
        int weaponCount = this.vehicleData().defaults().weapons().size();
        if (seatCount <= 0 || weaponCount <= 0) {
            return;
        }
        ValueInput.ValueInputList selectedWeapons = input.childrenListOrEmpty(TAG_SELECTED_WEAPONS);
        if (!selectedWeapons.isEmpty()) {
            for (ValueInput selectedWeapon : selectedWeapons) {
                int seatIndex = selectedWeapon.getIntOr(TAG_SEAT_INDEX, -1);
                int slot = selectedWeapon.getIntOr(TAG_LOADED_WEAPON_SLOT, -1);
                this.setSelectedWeaponSlotForSeat(seatIndex, slot);
            }
        }
        if (this.selectedWeaponSlotBySeat.isEmpty()) {
            this.setSelectedWeaponSlotForSeat(0, this.readSelectedWeapon(input));
        }
        for (int seatIndex = 0; seatIndex < seatCount; seatIndex++) {
            if (!this.selectedWeaponSlotBySeat.containsKey(seatIndex)) {
                int firstSlot = this.firstUsableWeaponSlotForSeat(seatIndex);
                if (firstSlot >= 0) {
                    this.setSelectedWeaponSlotForSeat(seatIndex, firstSlot);
                }
            }
        }
    }

    private void readLoadedWeaponAmmo(ValueInput input) {
        this.loadedAmmoByWeaponSlot.clear();
        ValueInput.ValueInputList loadedAmmo = input.childrenListOrEmpty(TAG_LOADED_WEAPON_AMMO);
        if (loadedAmmo.isEmpty()) {
            return;
        }
        int weaponCount = this.vehicleData().defaults().weapons().size();
        for (ValueInput weaponTag : loadedAmmo) {
            int slot = weaponTag.getIntOr(TAG_LOADED_WEAPON_SLOT, -1);
            int ammo = weaponTag.getIntOr(TAG_LOADED_WEAPON_COUNT, 0);
            if (slot >= 0 && slot < weaponCount && ammo > 0) {
                this.loadedAmmoByWeaponSlot.put(slot, ammo);
            }
        }
    }

    private void readSeatAssignments(ValueInput input) {
        this.seatAssignments.clear();
        ValueInput.ValueInputList seats = input.childrenListOrEmpty(TAG_SEAT_ASSIGNMENTS);
        if (seats.isEmpty()) {
            return;
        }
        int seatCount = this.vehicleData().defaults().seats().size();
        for (ValueInput seat : seats) {
            String passenger = seat.getStringOr(TAG_SEAT_PASSENGER, "");
            if (passenger.isBlank()) {
                continue;
            }
            int seatIndex = seat.getIntOr(TAG_SEAT_INDEX, -1);
            if (seatIndex >= 0 && seatIndex < seatCount) {
                try {
                    this.seatAssignments.put(UUID.fromString(passenger), seatIndex);
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
    }

    public CompoundTag saveVehicleContainerState() {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, this.level().registryAccess());
        this.addAdditionalSaveData(output);
        return output.buildResult();
    }

    public void loadVehicleContainerState(CompoundTag tag) {
        this.readAdditionalSaveData(TagValueInput.create(ProblemReporter.DISCARDING, this.level().registryAccess(), tag));
        this.refreshDimensions();
    }

    @Override
    public boolean hurtServer(ServerLevel serverLevel, DamageSource source, float amount) {
        if (this.isRemoved() || this.isInvulnerableToBase(source)) {
            return false;
        }
        if (this.isEnemyAiVehicle() && source.getEntity() instanceof LivingEntity attacker) {
            EnemyVehicleController.rememberTarget(this, attacker, 20 * 30);
        }
        boolean bypass = source.is(TagKey.create(Registries.DAMAGE_TYPE, Reference.id("bypasses_vehicle")));
        if (!Float.isFinite(amount) || amount <= 0.0F || this.destroying || this.isVehicleDamageImmune(source)) return false;
        if (source.getEntity() != null && source.getEntity().getVehicle() == this
                && (source.getDirectEntity() instanceof BulletEntity || source.getDirectEntity() instanceof VehicleMissileEntity)) return false;
        OBBInfo.Part hitPart = this.estimateHitPart(source);
        ArmorHit armorHit = bypass || this.vehicleData().defaults().damageProfile().superbWarfare()
                ? new ArmorHit(amount, true) : this.applyVehicleArmor(source, amount, hitPart);
        float finalDamage = bypass ? amount : this.vehicleData().defaults().damageModifier().apply(source, armorHit.finalDamage());
        if (!bypass) {
            Entity attacker = source.getDirectEntity() != null ? source.getDirectEntity() : source.getEntity();
            if (attacker != null) {
                Vec3 direction = attacker.position().subtract(this.position().add(0, this.getBbHeight() / 2, 0)).normalize();
                finalDamage *= this.vehicleData().defaults().damageProfile().directionalMultiplier(direction.dot(this.getViewVector(1.0F)));
            }
        }
        if (!Float.isFinite(finalDamage) || finalDamage <= 0.0F) {
            return false;
        }
        this.applyPartDamage(hitPart, finalDamage);
        this.applyPassengerLeakDamage(source, finalDamage, hitPart, armorHit.penetrated());
        this.crashDamage = source.is(ModDamageTypes.VEHICLE_STRIKE);
        if (source.getEntity() != null) this.lastDamageAttacker = source.getEntity().getUUID();
        this.repairCooldown = this.vehicleData().defaults().autoRepairCooldownTicks();
        float oldHealth = this.vehicleHealth();
        float newHealth = oldHealth - finalDamage;
        this.entityData.set(DATA_HEALTH, Math.max(0.0F, newHealth));
        if (newHealth < oldHealth) GameplayActions.hit(source.getEntity(), source.getDirectEntity(), this, false);
        if (newHealth < oldHealth && !source.is(ModDamageTypes.VEHICLE_STRIKE)) {
            this.playVehicleDamageSound(armorHit.penetrated());
        }
        this.syncVelocity = true;
        if (newHealth <= 0.0F) {
            this.destroyVehicle();
        }
        return true;
    }

    private boolean hurtVehicleIgnoringArmor(DamageSource source, float amount) {
        if (this.level().isClientSide() || this.isRemoved() || this.isInvulnerableToBase(source) || amount <= 0.0F || !Float.isFinite(amount) || this.destroying) {
            return false;
        }
        this.crashDamage = source.is(ModDamageTypes.VEHICLE_STRIKE);
        if (source.getEntity() != null) this.lastDamageAttacker = source.getEntity().getUUID();
        this.repairCooldown = this.vehicleData().defaults().autoRepairCooldownTicks();
        float oldHealth = this.vehicleHealth();
        float newHealth = oldHealth - amount;
        this.entityData.set(DATA_HEALTH, Math.max(0.0F, newHealth));
        if (newHealth < oldHealth) {
            this.playVehicleStrikeSound();
        }
        this.syncVelocity = true;
        if (newHealth <= 0.0F) {
            this.destroyVehicle();
        }
        return true;
    }

    private boolean hurtVehicleStrikeWithArmor(DamageSource source, float amount) {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return false;
        }
        return this.hurtServer(serverLevel, source, amount);
    }

    private void destroyVehicle() {
        if (this.destroying || this.isRemoved() || !(this.level() instanceof ServerLevel serverLevel)) return;
        this.destroying = true;
        var destroy = this.vehicleData().defaults().destroy();
        Entity attacker = this.lastDamageAttacker == null ? null : serverLevel.getEntity(this.lastDamageAttacker);
        java.util.List<Entity> passengers = java.util.List.copyOf(this.getPassengers());
        this.ejectPassengers();
        for (Entity passenger : passengers) {
            if (destroy.explodePassengers() && passenger instanceof LivingEntity living) {
                DamageSource source = ModDamageTypes.causeVehicleDestructionDamage(this.level().registryAccess(),
                        attacker == passenger ? null : attacker, this.crashDamage && destroy.crashPassengers());
                // SW's default destruction damage runs five times, defeating normal hurt cooldowns.
                for (int i = 0; i < 5 && living.isAlive(); i++) {
                    living.setInvulnerableTime(0);
                    ModDamageTypes.hurtWithPlayerKillCredit(living, serverLevel, source, 114514.0F, source.getEntity());
                }
            }
            if (passenger.entityTags().contains(EnemyVehicleController.ENEMY_VEHICLE_CREW_TAG)) passenger.discard();
        }
        DamageSource explosionSource = ModDamageTypes.causeVehicleBlastDamage(this.level().registryAccess(), this, attacker);
        if (destroy.explodes() && destroy.explosionPower() > 0.0F) {
            // Use the existing SW falloff once; the block explosion must not apply a second entity hit.
            SwStyleExplosion.damageEntities(serverLevel, this.position(), this, null,
                    destroy.explosionDamage(), destroy.explosionPower(), explosionSource);
            ExplosionDamageCalculator calculator = new ExplosionDamageCalculator() {
                @Override public boolean shouldDamageEntity(Explosion explosion, Entity entity) { return false; }
                @Override public float getKnockbackMultiplier(Entity entity) { return 0.0F; }
                @Override public java.util.Optional<Float> getBlockExplosionResistance(Explosion explosion,
                        net.minecraft.world.level.BlockGetter level, BlockPos pos,
                        net.minecraft.world.level.block.state.BlockState block, net.minecraft.world.level.material.FluidState fluid) {
                    // SW subtracts (resistance + 1) * .3; modern vanilla uses + .3.
                    return super.getBlockExplosionResistance(explosion, level, pos, block, fluid).map(value -> value + .7F);
                }
            };
            this.level().explode(this, explosionSource, calculator, this.getX(), this.getY(), this.getZ(),
                    destroy.explosionPower(), false, destroy.explodeBlocks() ? ExplosionInteraction.TNT : ExplosionInteraction.NONE);
        }
        int particleCount = switch (destroy.particleType()) {
            case "giant" -> 40;
            case "huge" -> 24;
            case "medium" -> 12;
            default -> 6;
        };
        serverLevel.sendParticles(ModParticleTypes.SMALL_EXPLOSION.get(), this.getX(), this.getY() + 0.6D, this.getZ(),
                particleCount, 0.8D, 0.5D, 0.8D, 0.08D);
        this.discard();
    }

    public void destroyFromEnemyCrewLoss() {
        if (!this.level().isClientSide() && !this.isRemoved() && this.isEnemyAiVehicle()) {
            this.destroyVehicle();
        }
    }

    private boolean isVehicleDamageImmune(DamageSource source) {
        if (source.is(TagKey.create(Registries.DAMAGE_TYPE, Reference.id("vehicle_immune")))) return true;
        if (!this.vehicleData().defaults().damageProfile().defaultImmunities()) return false;
        if (source.is(TagKey.create(Registries.DAMAGE_TYPE, Reference.id("default_vehicle_immune")))) return true;
        Entity direct = source.getDirectEntity();
        if (direct == null) return false;
        String type = BuiltInRegistries.ENTITY_TYPE.getKey(direct.getType()).toString();
        return type.equals("minecraft:potion") || type.equals("minecraft:splash_potion")
                || type.equals("minecraft:lingering_potion") || type.equals("minecraft:area_effect_cloud");
    }

    private ArmorHit applyVehicleArmor(DamageSource source, float amount, OBBInfo.Part hitPart) {
        VehiclePartArmorProfile armor = this.vehicleData().defaults().armor().forPart(hitPart);
        BallisticProtection.IntrinsicArmorProfile intrinsic = new BallisticProtection.IntrinsicArmorProfile(
                armor.rating(),
                armor.undermatchMultiplier(),
                armor.overmatchMultiplier()
        );

        // Missile direct hit: ballistic AP (replaces SW @javelin/*missile entity multipliers).
        if (source.getDirectEntity() instanceof ttv.migami.jeg.vehicle.projectile.VehicleMissileEntity missile
                && !source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)) {
            float ap = ttv.migami.jeg.vehicle.util.VehicleMissileProfile.get(missile.weaponId()).armorPiercing();
            BallisticProtection.BallisticResult result = BallisticProtection.applyToIntrinsicArmor(amount, ap, intrinsic);
            return new ArmorHit(result.finalDamage(), !result.armorApplied() || result.overmatched());
        }

        if (!(source.getDirectEntity() instanceof BulletEntity bullet)) {
            if (source.is(ModDamageTypes.VEHICLE_STRIKE)) {
                float armorMultiplier = MthCompat.clamp(1.05F - armor.rating() * 0.07F, 0.32F, 1.05F);
                return new ArmorHit(amount * armorMultiplier, true);
            }
            // Explosions (missile blast / rocket HE splash path): no ballistic AP; damage_modifiers handle HE.
            // Soft rating factor only when the vehicle has no SW-style modifier table.
            boolean hasSwRules = !this.vehicleData().defaults().damageModifier().rules().isEmpty();
            boolean explosion = source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION);
            if (explosion && !hasSwRules) {
                float armorMultiplier = MthCompat.clamp(1.05F - armor.rating() * 0.07F, 0.32F, 1.05F);
                return new ArmorHit(amount * armorMultiplier, true);
            }
            return new ArmorHit(amount, true);
        }
        BallisticProtection.BallisticResult result = BallisticProtection.applyToIntrinsicArmor(
                amount,
                bullet.getGunStats(),
                intrinsic,
                BallisticProtection.isRocketDirectHit(bullet.getGunStats())
        );
        return new ArmorHit(result.finalDamage(), !result.armorApplied() || result.overmatched());
    }

    private void applyPassengerLeakDamage(DamageSource source, float finalDamage, OBBInfo.Part hitPart, boolean penetrated) {
        VehiclePartArmorProfile armor = this.vehicleData().defaults().armor().forPart(hitPart);
        float leakMultiplier = armor.passengerLeakMultiplier();
        if (leakMultiplier <= 0.0F || this.getPassengers().isEmpty()) {
            return;
        }
        Entity sourceEntity = source.getEntity();
        Entity directEntity = source.getDirectEntity();
        for (int index = 0; index < this.getPassengers().size(); index++) {
            Entity passenger = this.getPassengers().get(index);
            if (!(passenger instanceof LivingEntity living) || passenger == sourceEntity || passenger == directEntity) {
                continue;
            }
            SeatInfo seat = this.seatForPassenger(passenger, index);
            if (seat.enclosed()) {
                continue;
            }
            living.hurt(source, finalDamage * leakMultiplier);
        }
    }

    private SeatInfo seatForPassenger(int index) {
        var seats = this.vehicleData().defaults().seats();
        if (index >= 0 && index < seats.size()) {
            return seats.get(index);
        }
        return SeatInfo.DRIVER;
    }

    private SeatInfo seatForPassenger(Entity passenger, int fallbackIndex) {
        return this.seatForPassenger(this.seatIndexForPassenger(passenger, fallbackIndex));
    }

    private int seatIndexForPassenger(Entity passenger, int fallbackIndex) {
        int seatCount = this.vehicleData().defaults().seats().size();
        int assignedSeat = this.seatAssignments.getOrDefault(passenger.getUUID(), fallbackIndex);
        if (assignedSeat >= 0 && assignedSeat < seatCount) {
            return assignedSeat;
        }
        return MthCompat.clamp(fallbackIndex, 0, Math.max(0, seatCount - 1));
    }

    public int getSeatIndex(Entity passenger) {
        return this.seatIndexForPassenger(passenger, this.getPassengers().indexOf(passenger));
    }

    @Nullable
    public Entity passengerForSeat(int seatIndex) {
        for (int index = 0; index < this.getPassengers().size(); index++) {
            Entity passenger = this.getPassengers().get(index);
            if (this.seatIndexForPassenger(passenger, index) == seatIndex) {
                return passenger;
            }
        }
        return null;
    }

    private boolean isSeatOccupied(int seatIndex, @Nullable Entity except) {
        for (int index = 0; index < this.getPassengers().size(); index++) {
            Entity passenger = this.getPassengers().get(index);
            if (passenger != except && this.seatIndexForPassenger(passenger, index) == seatIndex) {
                return true;
            }
        }
        return false;
    }

    public boolean hurtAtPart(DamageSource source, float amount, OBBInfo.Part part) {
        OBBInfo.Part previous = this.pendingHitPart;
        this.pendingHitPart = part;
        try {
            return this.level() instanceof ServerLevel serverLevel && this.hurtServer(serverLevel, source, amount);
        } finally {
            this.pendingHitPart = previous;
        }
    }

    private OBBInfo.Part estimateHitPart(DamageSource source) {
        // Area damage always reaches the hull, even when the projectile also made a direct hit.
        if (source.is(DamageTypeTags.IS_EXPLOSION)) return OBBInfo.Part.BODY;
        if (this.pendingHitPart != null) return this.pendingHitPart;
        if (source.getDirectEntity() instanceof VehiclePartHit carrier) {
            OBBInfo.Part part = carrier.jeg$getVehiclePartHit(this.getId());
            if (part != null) return part;
        }
        return OBBInfo.Part.BODY;
    }

    private void applyPartDamage(OBBInfo.Part hitPart, float finalDamage) {
        VehiclePartArmorProfile armor = this.vehicleData().defaults().armor().forPart(hitPart);
        float partDamage = this.vehicleData().defaults().damageProfile().superbWarfare()
                ? finalDamage : finalDamage * armor.partDamageMultiplier();
        switch (hitPart) {
            case WHEEL_LEFT -> this.leftWheelHealth -= partDamage;
            case WHEEL_RIGHT -> this.rightWheelHealth -= partDamage;
            case MAIN_ENGINE -> this.engineHealth -= partDamage;
            case SUB_ENGINE -> this.subEngineHealth -= partDamage;
            case TURRET -> this.turretHealth -= partDamage;
            default -> {
            }
        }
        this.syncPartDamageFlags();
    }

    private void syncPartDamageFlags() {
        this.entityData.set(DATA_LEFT_WHEEL_HEALTH, this.leftWheelHealth);
        this.entityData.set(DATA_RIGHT_WHEEL_HEALTH, this.rightWheelHealth);
        this.entityData.set(DATA_ENGINE_HEALTH, this.engineHealth);
        this.entityData.set(DATA_SUB_ENGINE_HEALTH, this.subEngineHealth);
        this.entityData.set(DATA_TURRET_HEALTH, this.turretHealth);

        this.entityData.set(DATA_LEFT_WHEEL_DAMAGED, VehicleDamageProfile.damaged(this.leftWheelHealth, this.entityData.get(DATA_LEFT_WHEEL_DAMAGED)));
        this.entityData.set(DATA_RIGHT_WHEEL_DAMAGED, VehicleDamageProfile.damaged(this.rightWheelHealth, this.entityData.get(DATA_RIGHT_WHEEL_DAMAGED)));
        this.entityData.set(DATA_ENGINE_DAMAGED, VehicleDamageProfile.damaged(this.engineHealth, this.entityData.get(DATA_ENGINE_DAMAGED)));
        this.entityData.set(DATA_SUB_ENGINE_DAMAGED, VehicleDamageProfile.damaged(this.subEngineHealth, this.entityData.get(DATA_SUB_ENGINE_DAMAGED)));
        this.entityData.set(DATA_TURRET_DAMAGED, VehicleDamageProfile.damaged(this.turretHealth, this.entityData.get(DATA_TURRET_DAMAGED)));
    }

    private boolean repairWithKit() {
        boolean repaired = false;
        if (this.vehicleHealth() < this.maxVehicleHealth()) {
            this.entityData.set(DATA_HEALTH, Math.min(this.maxVehicleHealth(), this.vehicleHealth() + REPAIR_KIT_HULL_REPAIR));
            repaired = true;
        }
        if (this.leftWheelHealth < PART_MAX_HEALTH) {
            this.leftWheelHealth = Math.min(PART_MAX_HEALTH, this.leftWheelHealth + REPAIR_KIT_PART_REPAIR);
            repaired = true;
        }
        if (this.rightWheelHealth < PART_MAX_HEALTH) {
            this.rightWheelHealth = Math.min(PART_MAX_HEALTH, this.rightWheelHealth + REPAIR_KIT_PART_REPAIR);
            repaired = true;
        }
        if (this.engineHealth < PART_MAX_HEALTH) {
            this.engineHealth = Math.min(PART_MAX_HEALTH, this.engineHealth + REPAIR_KIT_PART_REPAIR);
            repaired = true;
        }
        if (this.subEngineHealth < PART_MAX_HEALTH) {
            this.subEngineHealth = Math.min(PART_MAX_HEALTH, this.subEngineHealth + REPAIR_KIT_PART_REPAIR);
            repaired = true;
        }
        if (this.turretHealth < PART_MAX_HEALTH) {
            this.turretHealth = Math.min(PART_MAX_HEALTH, this.turretHealth + REPAIR_KIT_PART_REPAIR);
            repaired = true;
        }
        if (repaired) {
            this.repairCooldown = 0;
            this.syncPartDamageFlags();
            this.resetRecoveredLowHealthState();
            this.syncVelocity = true;
        }
        return repaired;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 hitLocation) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.getItem() instanceof RepairToolItem repairTool) {
            if (this.level().isClientSide()) {
                return InteractionResult.SUCCESS;
            }
            if (player instanceof ServerPlayer serverPlayer && this.level() instanceof ServerLevel serverLevel) {
                repairTool.useOnVehicle(serverLevel, serverPlayer, hand, stack, this);
                return InteractionResult.CONSUME;
            }
        }
        if (!this.level().isClientSide() && player.isShiftKeyDown() && stack.is(ModItems.CROWBAR.get()) && player instanceof ServerPlayer serverPlayer) {
            if (!this.getPassengers().isEmpty()) {
                serverPlayer.sendSystemMessage(Component.translatable("message.jeg.vehicle.occupied"));
                return InteractionResult.CONSUME;
            }
            ItemStack container = VehicleContainerBlockEntity.createItemFor(this);
            if (!serverPlayer.getInventory().add(container)) {
                serverPlayer.drop(container, false, net.minecraft.util.Prediction.SERVER_ONLY);
            }
            if (!serverPlayer.getAbilities().instabuild) {
                stack.hurtAndBreak(1, serverPlayer, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            }
            GameplayActions.action(serverPlayer, "pack", this.vehicleDataId());
            this.discard();
            return InteractionResult.CONSUME;
        }
        if (!this.level().isClientSide() && player.isShiftKeyDown() && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(this);
            return InteractionResult.CONSUME;
        }
        if (!this.level().isClientSide() && !player.isPassenger()) {
            player.startRiding(this);
        }
        return this.level().isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
    }

    @Override
    public Component getDisplayName() {
        return this.usesSwControls() ? this.getType().getDescription() : Component.translatable("container.jeg.vehicle");
    }

    @Override
    @Nullable
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new VehicleMenu(containerId, playerInventory, this.inventory, this.vehicleContainerSlots(), this);
    }

    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
        buffer.writeVarInt(this.vehicleContainerSlots());
    }

    public int vehicleContainerSlots() {
        VehicleContainerType containerType = this.vehicleData().defaults().containerType();
        return Math.min(containerType.slots(), this.inventory.getContainerSize());
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        if (this.isEnemyAiVehicle() && !passenger.entityTags().contains(EnemyVehicleController.ENEMY_VEHICLE_CREW_TAG)) {
            return false;
        }
        return this.getPassengers().size() < this.vehicleData().defaults().seats().size();
    }

    @Override
    protected void addPassenger(@NotNull Entity passenger) {
        super.addPassenger(passenger);
        int seatCount = this.vehicleData().defaults().seats().size();
        int savedSeat = this.seatAssignments.getOrDefault(passenger.getUUID(), -1);
        if (savedSeat >= 0 && savedSeat < seatCount && !this.isSeatOccupied(savedSeat, passenger)) {
            this.alignPassengerViewToVehicle(passenger, savedSeat);
            this.syncSeatAssignments();
            return;
        }
        for (int seat = 0; seat < seatCount; seat++) {
            if (!this.isSeatOccupied(seat, passenger)) {
                this.seatAssignments.put(passenger.getUUID(), seat);
                this.alignPassengerViewToVehicle(passenger, seat);
                this.syncSeatAssignments();
                return;
            }
        }
        this.syncSeatAssignments();
    }

    @Override
    protected void removePassenger(@NotNull Entity passenger) {
        boolean controllingPassenger = passenger == this.getControllingPassenger();
        ServerPlayer syncPlayer = !this.level().isClientSide() && passenger instanceof ServerPlayer player ? player : null;
        int fallbackIndex = this.getPassengers().indexOf(passenger);
        if (fallbackIndex >= 0 || this.seatAssignments.containsKey(passenger.getUUID())) {
            if (this.recentDismountSeatAssignments.size() > 16) {
                this.recentDismountSeatAssignments.clear();
            }
            this.recentDismountSeatAssignments.put(passenger.getUUID(), this.seatIndexForPassenger(passenger, fallbackIndex));
        }
        int removedSeat = this.getSeatIndex(passenger);
        if (removedSeat >= 0 && removedSeat < 31) this.entityData.set(DATA_AIMING_SEATS, this.entityData.get(DATA_AIMING_SEATS) & ~(1 << removedSeat));
        boolean preserveSeatAssignment = this.preservedSeatAssignments.remove(passenger.getUUID());
        if (controllingPassenger) {
            this.cancelWeaponReload();
            this.clearControlState(true);
        }
        if (passenger instanceof LivingEntity living) {
            living.fallDistance = 0.0F;
        }
        super.removePassenger(passenger);
        // The client's seats mirror the server, which resends them after every change. Vanilla clients eject and re-add
        // every passenger when the passenger list arrives, and 26.4 sends that list after the entity tick, so dropping
        // the seat here would undo seats the server had already sent.
        if (!preserveSeatAssignment && !this.level().isClientSide()) {
            this.seatAssignments.remove(passenger.getUUID());
        }
        this.syncSeatAssignments();
        if (controllingPassenger && syncPlayer != null) {
            this.recentDismountSyncPlayerId = syncPlayer.getUUID();
            this.recentDismountSyncTicks = DISMOUNT_FOLLOWUP_SYNC_TICKS;
            NetworkHandler.broadcastForcedVehicleState(this);
        }
        if (controllingPassenger && this.vehicleData().defaults().vehicleType() == VehicleType.LAND) {
            Vec3 passengerMotion = passenger.getDeltaMovement();
            passenger.setDeltaMovement(0.0D, passengerMotion.y, 0.0D);
        }
    }

    public double getPassengersRidingOffset() {
        return 0.45D;
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        int fallbackIndex = this.getPassengers().indexOf(passenger);
        SeatInfo seat = this.dismountSeatForPassenger(passenger, fallbackIndex);
        boolean hasConfiguredDismount = seat != null && seat.dismount() != DismountInfo.DEFAULT;
        DismountInfo dismount = hasConfiguredDismount ? seat.dismount() : this.vehicleData().defaults().dismount();
        Vec3 offset = this.rotateLocalOffset(dismount.x(), dismount.y(), dismount.z());
        Vec3 candidate = this.position().add(offset);
        if (hasConfiguredDismount && this.usesDirectConfiguredDismount()) {
            return candidate;
        }
        Vec3 configured = this.findValidDismountPosition(passenger, candidate);
        if (configured != null) {
            return configured;
        }

        Vec3 side = this.findSideDismountPosition(passenger);
        if (side != null) {
            return side;
        }
        return super.getDismountLocationForPassenger(passenger);
    }

    @Nullable
    private SeatInfo dismountSeatForPassenger(LivingEntity passenger, int fallbackIndex) {
        if (fallbackIndex >= 0 || this.seatAssignments.containsKey(passenger.getUUID())) {
            return this.seatForPassenger(passenger, fallbackIndex);
        }
        Integer recentSeat = this.recentDismountSeatAssignments.remove(passenger.getUUID());
        return recentSeat != null ? this.seatForPassenger(recentSeat) : null;
    }

    private boolean usesDirectConfiguredDismount() {
        return "mi28".equals(this.vehicleDataId().getPath());
    }

    @Nullable
    private Vec3 findSideDismountPosition(LivingEntity passenger) {
        double clearance = (this.getBbWidth() + passenger.getBbWidth()) * 0.5D + 0.2D;
        Vec3[] offsets = {
                this.rotateLocalOffset(clearance, 0.0D, 0.0D),
                this.rotateLocalOffset(-clearance, 0.0D, 0.0D)
        };
        for (Vec3 offset : offsets) {
            Vec3 base = this.position().add(offset);
            Vec3 candidate = this.findGroundedDismountPosition(passenger, base);
            if (candidate != null) {
                return candidate;
            }
        }
        return null;
    }

    @Nullable
    private Vec3 findGroundedDismountPosition(LivingEntity passenger, Vec3 base) {
        BlockPos exitPos = BlockPos.containing(base.x, this.getY(), base.z);
        BlockPos floorPos = exitPos.below();
        double exitHeight = this.level().getBlockFloorHeight(exitPos);
        if (DismountHelper.isBlockFloorValid(exitHeight)) {
            Vec3 candidate = this.findValidDismountPosition(passenger, new Vec3(base.x, exitPos.getY() + exitHeight, base.z));
            if (candidate != null) {
                return candidate;
            }
        }
        double floorHeight = this.level().getBlockFloorHeight(floorPos);
        if (DismountHelper.isBlockFloorValid(floorHeight)) {
            return this.findValidDismountPosition(passenger, new Vec3(base.x, floorPos.getY() + floorHeight, base.z));
        }
        return null;
    }

    @Nullable
    private Vec3 findValidDismountPosition(LivingEntity passenger, Vec3 candidate) {
        for (Pose pose : passenger.getDismountPoses()) {
            if (DismountHelper.canDismountTo(this.level(), candidate, passenger, pose)) {
                passenger.setPose(pose);
                return candidate;
            }
        }
        return null;
    }

    @Override
    public MoveSimulationType getMoveSimulationType() {
        // A player rider is client-authoritative, and the default type then forbids
        // server-side MoverType.SELF. Vehicle physics still run on the server, with
        // the driving client predicting the same movement.
        return MoveSimulationType.AUTHORITATIVE_SIDE_AND_SERVER;
    }

    @Override
    public boolean isClientAuthoritative() {
        // Since 26.2, vanilla otherwise skips server collision/ground updates for player pilots.
        // Local client prediction still uses isLocalClientAuthoritative() independently.
        return !this.usesSwControls() && super.isClientAuthoritative();
    }

    @Override
    @Nullable
    public LivingEntity getControllingPassenger() {
        Entity passenger = null;
        boolean hasDriverSeat = false;
        for (int index = 0; index < this.getPassengers().size(); index++) {
            if (this.seatForPassenger(this.getPassengers().get(index), index).driver()) {
                passenger = this.getPassengers().get(index);
                break;
            }
        }
        for (SeatInfo seat : this.vehicleData().defaults().seats()) {
            hasDriverSeat |= seat.driver();
        }
        if (passenger == null && !hasDriverSeat) {
            passenger = this.getFirstPassenger();
        }
        return passenger instanceof LivingEntity living ? living : null;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return !this.isRemoved()
                && this.vehicleData().defaults().collisionLevel() != CollisionLevel.NONE
                && !this.usesCustomObbEntityCollision();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    public void push(Vec3 movement) {
    }

    @Override
    public void push(double x, double y, double z) {
    }

    private record RotorContactInfo(double centerX, double centerY, double centerZ, double radius) {
    }

    private record ArmorHit(float finalDamage, boolean penetrated) {
    }


    public boolean usesSwControls() {
        return this.vehicleData().defaults().engine().swControls();
    }

    public float selectedVehicleZoom(Entity passenger) {
        VehicleWeaponInfo weapon = this.selectedWeapon(passenger);
        return weapon == null ? 1.0F : weapon.defaultZoom();
    }

    private void updateTurretTarget(LivingEntity passenger) {
        if (this.usesSwControls()) {
            int seat = this.getSeatIndex(passenger);
            if (seat != this.vehicleData().defaults().turret().seatIndex()) return;
            this.desiredTurretYaw = this.turretYawFromPlayer(passenger);
            this.desiredTurretPitch = this.weaponPitch(passenger);
            this.hasTurretTarget = true;
        } else {
            this.entityData.set(DATA_TURRET_YAW, this.turretYawFromPlayer(passenger));
            this.entityData.set(DATA_TURRET_PITCH, this.weaponPitch(passenger));
        }
    }

    private void tickSwTurret() {
        if (!this.usesSwControls() || !this.hasTurretTarget) return;
        var turret = this.vehicleData().defaults().turret();
        Entity controller = this.getPassengers().stream().filter(p -> this.getSeatIndex(p) == turret.seatIndex()).findFirst().orElse(null);
        if (controller == null) { this.hasTurretTarget = false; return; }
        if (this.level().isClientSide() && controller != localClientPlayer()) return;
        float damage = this.isTurretDamaged() ? 0.2F : 1.0F;
        float pitchSpeed = turret.pitchTurnSpeed() * damage;
        float yawSpeed = turret.yawTurnSpeed() * damage;
        this.entityData.set(DATA_TURRET_YAW, this.turretYaw() + MthCompat.clamp(0.9F * Mth.wrapDegrees(this.desiredTurretYaw - this.turretYaw()), -yawSpeed, yawSpeed));
        this.entityData.set(DATA_TURRET_PITCH, MthCompat.clamp(this.turretPitch() + MthCompat.clamp(0.95F * Mth.wrapDegrees(this.desiredTurretPitch - this.turretPitch()), -pitchSpeed, pitchSpeed), -turret.maxPitch(), -turret.minPitch()));
    }

    public float swBarrelModelPitch(float partialTick) {
        float yaw = Mth.wrapDegrees(this.turretYaw(partialTick));
        float r = (Math.abs(yaw) - 90.0F) / 90.0F;
        float r2 = Math.abs(yaw) <= 90.0F ? yaw / 90.0F : yaw < 0 ? -(180.0F + yaw) / 90.0F : (180.0F - yaw) / 90.0F;
        var turret = this.vehicleData().defaults().turret();
        return MthCompat.clamp(-this.turretPitch(partialTick) - r * Mth.lerp(partialTick, this.xRotO, this.getXRot()) - r2 * this.roll(partialTick), turret.minPitch(), turret.maxPitch());
    }

    public void clampSwPassengerView(Entity passenger) {
        int index = this.getSeatIndex(passenger);
        if (!this.usesSwControls() || index < 0) return;
        SeatInfo seat = this.vehicleData().defaults().seats().get(index);
        boolean turret = "turret".equalsIgnoreCase(seat.transform());
        float bodyYaw = this.getYRot() + seat.orientation();
        if (!seat.canRotateBody()) {
            float relative = Mth.wrapDegrees(passenger.getYRot() - bodyYaw);
            float correction = MthCompat.clamp(relative, seat.minYaw(), seat.maxYaw()) - relative;
            passenger.setYRot(passenger.getYRot() + correction);
            passenger.yRotO += correction;
        }
        float a = turret ? Mth.wrapDegrees(this.turretYaw()) : -Mth.wrapDegrees(passenger.getYRot() - this.getYRot());
        float r = (Math.abs(a) - 90.0F) / 90.0F;
        float r2 = Math.abs(a) <= 90.0F ? a / 90.0F : a < 0 ? -(180.0F + a) / 90.0F : (180.0F - a) / 90.0F;
        float pitch = Mth.wrapDegrees(passenger.getXRot());
        float offset = r * this.getXRot() + r2 * this.roll();
        float correction = MthCompat.clamp(pitch, -seat.maxPitch() - offset, -seat.minPitch() - offset) - pitch;
        passenger.setXRot(passenger.getXRot() + correction);
        passenger.xRotO += correction;
        if (!seat.canRotateBody()) passenger.setYBodyRot(turret ? this.getYRot() - this.turretYaw() + seat.orientation() : bodyYaw);
        if (!turret && !seat.canRotateHead()) passenger.setYRot(bodyYaw);
    }

    @Override
    public void onPassengerTurned(Entity passenger) {
        if (this.usesSwControls()) this.clampSwPassengerView(passenger);
        else super.onPassengerTurned(passenger);
    }

    public Matrix4d swTransform(String name, float partialTick) {
        Matrix4d transform = this.vehiclePoseTransform(partialTick);
        var turret = this.vehicleData().defaults().turret();
        if (("turret".equalsIgnoreCase(name) || "barrel".equalsIgnoreCase(name)) && turret.enabled()) {
            transform.translate(turret.originX(), turret.originY(), turret.originZ());
            float yaw = Mth.wrapDegrees(this.turretYaw(partialTick));
            transform.rotate(Axis.YP.rotationDegrees(yaw));
            if ("barrel".equalsIgnoreCase(name)) {
                transform.translate(turret.barrelX(), turret.barrelY(), turret.barrelZ());
                transform.rotate(Axis.XP.rotationDegrees(-this.swBarrelModelPitch(partialTick)));
            }
        }
        return transform;
    }

    public Vec3 swPosition(String transform, Vec3 local, float partialTick) {
        Vector4d world = this.swTransform(transform, partialTick).transform(new Vector4d(local.x, local.y, local.z, 1.0D));
        return new Vec3(world.x, world.y, world.z);
    }

    private Vec3 swTransformDirection(String transform, Vec3 local, float partialTick) {
        Vector4d direction = this.swTransform(transform, partialTick).transform(new Vector4d(local.x, local.y, local.z, 0.0D));
        return new Vec3(direction.x, direction.y, direction.z).normalize();
    }

    private Vec3 swDirection(String direction, Entity passenger, float partialTick) {
        return switch (direction.toLowerCase(java.util.Locale.ROOT)) {
            case "barrel", "turret", "vehicle" -> this.swTransformDirection(direction, new Vec3(0, 0, 1), partialTick);
            case "passenger" -> passenger == null ? this.getViewVector(partialTick) : passenger.getViewVector(partialTick);
            default -> passenger == null ? this.getViewVector(partialTick) : passenger.getViewVector(partialTick);
        };
    }

    private double swSubmergedHeight() {
        return Math.max(this.getFluidHeight(net.minecraft.tags.FluidTags.WATER), this.getFluidHeight(net.minecraft.tags.FluidTags.LAVA));
    }

    private double swMotionAngle(Vec3 movement) {
        Vec3 a = movement.multiply(1, 0, 1).normalize();
        Vec3 b = this.getViewVector(1).multiply(1, 0, 1).normalize();
        return Math.toDegrees(Math.acos(MthCompat.clamp(a.dot(b), -1.0D, 1.0D)));
    }

    private void tickSwSurfaceMovement(EngineInfo engine, boolean ship, boolean consumeEnergy) {
        boolean track = engine.type() == ttv.migami.jeg.vehicle.data.subdata.EngineType.TRACK;
        boolean fluid = this.isInWater() || this.isInLava() || this.swSubmergedHeight() > 0.0D;
        Vec3 velocity = this.getDeltaMovement().add(0, engine.buoyancy() * this.swSubmergedHeight(), 0);
        double angle = this.swMotionAngle(velocity);
        Vec3 forward = this.getViewVector(1);
        if (this.onGround()) {
            double drag = ship ? 0.2D : 0.54F + 0.25F * Math.abs(90.0D - angle) / 90.0D;
            if (!ship) velocity = velocity.add(forward.normalize().scale(0.05D * velocity.dot(forward)));
            velocity = velocity.multiply(drag, 0.99D, drag);
        } else if (fluid) {
            double drag = (ship ? 0.75F - 0.04F * Math.min(this.swSubmergedHeight(), this.getBbHeight()) : 0.74F)
                    + 0.09F * Math.abs(90.0D - angle) / 90.0D;
            velocity = velocity.add(forward.normalize().scale(0.04D * velocity.dot(forward))).multiply(drag, 0.85D, drag);
        } else velocity = velocity.scale(0.99D);

        boolean energyActive = Math.abs(this.enginePower) > 1.0E-4D || this.input.forward() || this.input.backward();
        int cost = this.scaledEngineEnergyCost(engine, energyActive, Math.abs(this.enginePower));
        boolean hasEnergy = (cost <= 0 || this.vehicleEnergy() >= cost) && (this.maxVehicleEnergy() <= 0 || this.vehicleEnergy() > 0);
        boolean driving = this.getControllingPassenger() != null;
        boolean forwardInput = driving && hasEnergy && this.input.forward();
        boolean backwardInput = driving && hasEnergy && this.input.backward();
        boolean rightInput = driving && (!track || hasEnergy) && this.input.right();
        boolean leftInput = driving && (!track || hasEnergy) && this.input.left();
        if (!hasEnergy) { this.enginePower *= 0.95F; if(track) this.wheelSteering *= .5F; }
        if (!driving && !ship) this.enginePower = 0;
        if (forwardInput) this.enginePower = Math.min(this.enginePower + engine.increment() * (this.enginePower < 0 ? 2 : 1), 1);
        if (backwardInput) this.enginePower = Math.max(this.enginePower - engine.decrement() * (this.enginePower > 0 ? 2 : 1), -1);
        double targetSpeed = this.enginePower > 0 ? engine.maxForwardSpeed() : engine.maxReverseSpeed();
        if (!ship) targetSpeed *= this.enginePower > 0 ? 1 + this.getXRot() / 55.0F : 1 - this.getXRot() / 55.0F;
        if (!forwardInput && !backwardInput) this.enginePower *= track ? 0.96F : 0.97F;
        if (!ship && this.input.brake()) this.enginePower *= 0.6F;
        if (rightInput || leftInput) this.enginePower *= track ? 0.96F : 0.98F;
        if (consumeEnergy) this.consumeEngineEnergyCost(cost);
        int damagedSteering = 0;
        if (!ship) {
            if (this.isLeftWheelDamaged() && this.isRightWheelDamaged()) this.enginePower *= 0.93F;
            else if (this.isLeftWheelDamaged()) { this.enginePower *= 0.975F; damagedSteering = 3; }
            else if (this.isRightWheelDamaged()) { this.enginePower *= 0.975F; damagedSteering = -3; }
        }
        if (this.isEngineDamaged()) this.enginePower *= track ? 0.96F : 0.875F;
        int steering = rightInput ? 1 : leftInput ? -1 : 0;
        this.wheelSteering += steering * engine.steeringSpeed() * (ship || track && !backwardInput ? -1 : 1);
        this.wheelSteering *= track ? Math.max(0.76F - 0.1F * velocity.horizontalDistance(), 0.3D)
                : Math.max(0.78F - 0.25F * velocity.horizontalDistance(), 0.1D);
        this.rudder = MthCompat.clamp(this.rudder - this.wheelSteering, -0.8D, 0.8D) * 0.75F;
        double signedSpeed = velocity.dot(this.getViewVector(1));
        this.animateSwWheels(engine, velocity, track);
        double yaw = this.getYRot();
        if (ship && fluid) {
            double direct = (90.0D - this.swMotionAngle(velocity)) / 90.0D;
            this.setXRot((float) (this.getXRot() * 0.85F - direct * (this.onGround() ? 0 : 1) * engine.bodyPitchRate() * velocity.horizontalDistance()));
            yaw -= 20 * velocity.horizontalDistance() * this.wheelSteering * (this.enginePower > 0 ? 1 : -1);
            this.setRoll((float) (this.roll() - direct * this.wheelSteering * (this.onGround() ? 0 : 1) * engine.bodyRollRate() * 10 * velocity.horizontalDistance()));
        } else if (ship) this.setXRot(this.getXRot() * 0.99F);
        else if (track) yaw -= (fluid && !this.onGround() ? 2.5D : 6.0D) * this.wheelSteering + damagedSteering * signedSpeed;
        else yaw -= (fluid && !this.onGround() ? 6.0D : 12.0D) * velocity.horizontalDistance() * this.rudder * (this.enginePower > 0 ? 1 : -1) + damagedSteering * signedSpeed;
        this.setVehicleYawIfUnblocked((float) yaw);
        if (ship) this.setRoll(this.roll() * 0.85F);
        if (fluid || !ship && this.onGround()) {
            double waterRate = !ship && fluid && !this.onGround() ? 0.3D : 1.0D;
            velocity = velocity.add(this.getViewVector(1).scale(0.15D * waterRate * targetSpeed * this.enginePower));
        }
        if (!this.isNoGravity()) velocity = velocity.add(0, -0.06D, 0);
        double previousVelocity = this.swVelocity;
        this.swVelocity = Mth.lerp(.4D, this.swVelocity, velocity.horizontalDistance() * (90 - this.swMotionAngle(velocity)) / 90 * 20);
        this.moveGroundVehicle(velocity);
        this.tickSwTerrain(engine);
        this.setXRot((float) (this.getXRot() - .5F * (this.swVelocity - previousVelocity) * engine.inertiaRotateRate()));
        if (consumeEnergy) this.tickEngineSound();
    }

    private void tickSwHelicopterMovement(EngineInfo engine, boolean consumeEnergy) {
        Vec3 velocity = this.getDeltaMovement();
        boolean pilot = this.getControllingPassenger() != null;
        boolean up = pilot && (this.input.ascend() || this.input.forward());
        boolean down = pilot && this.input.descend();
        boolean back = pilot && this.input.backward();
        float rotor = this.propellerSpeed();
        double pitchSpeed = engine.pitchSpeed(), yawSpeed = engine.yawSpeed(), rollSpeed = engine.rollSpeed();
        if (!this.canHover() || back) this.entityData.set(DATA_HOVER_MODE, false);
        boolean hover = this.hoverMode();
        if (this.onGround()) velocity = velocity.multiply(0.8D, 1, 0.8D);
        else {
            this.setRoll(this.roll() * (back ? 0.9F : 0.99F));
            float drag = (float) MthCompat.clamp(0.95F - 0.015D * velocity.length() + 0.02F * Math.abs(90 - this.swMotionAngle(velocity)) / 90, 0.01D, 0.99D);
            velocity = velocity.add(this.getViewVector(1).scale((this.getXRot() < 0 ? -0.035D : this.getXRot() > 0 ? 0.035D : 0) * velocity.length())).multiply(drag, 0.95D, drag);
        }
        boolean hasEnergy = this.hasEngineEnergy(engine, true) && (this.maxVehicleEnergy() <= 0 || this.vehicleEnergy() > 0);
        if (this.isInWater()) velocity = velocity.scale(0.6D);
        this.setXRot(Mth.wrapDegrees(this.getXRot()));
        if (!this.isLowHealthDecayActive() && this.vehicleHealth() > 0.1F * this.maxVehicleHealth()) {
            Vec3 landing = back ? this.swLandingPosition() : null;
            if (!pilot) {
                this.holdTick = 0;
                this.setRoll(this.roll() * 0.98F);
                this.setXRot(this.getXRot() * 0.98F);
                if (this.hasPlayerPassenger()) this.enginePower *= 0.99F;
            } else {
                if (hover) {
                    // SW hover assist: level against drift, damp horizontal motion and soften pilot input.
                    this.setRoll(this.roll() * 0.97F - (float) (0.5D * velocity.dot(this.rotateLocalDirectionWithPose(1, 0, 0, 1))));
                    this.setXRot(this.getXRot() * 0.97F - (float) (0.5D * velocity.dot(this.getViewVector(1))));
                    rollSpeed *= 0.05D;
                    yawSpeed *= 0.5D;
                    pitchSpeed *= 0.2D;
                    velocity = velocity.multiply(0.95D, 1, 0.95D);
                }
                if (!back || landing == null) {
                    if (this.input.right() || this.input.left()) {
                        this.holdTick++;
                        this.wheelSteering += (this.input.right() ? -2 : 2) * Math.min(this.holdTick, 7) * this.enginePower;
                    } else this.holdTick = 0;
                    this.setXRot((float) (this.getXRot() + (this.onGround() ? 0 : 1.5F) * pitchSpeed * this.input.mouseY() * rotor));
                    this.setRoll((float) (this.roll() - rollSpeed * (this.wheelSteering + (this.onGround() ? 0 : 0.25F) * this.input.mouseX() * rotor)));
                }
                this.setYRot((float) (this.getYRot() + yawSpeed * MthCompat.clamp((this.onGround() ? 0.1F : 2) * this.input.mouseX() * rotor + (this.isSubEngineDamaged() ? 25 : 0) * rotor, -10, 10)));
                if (landing != null && !this.onGround()) {
                    velocity = velocity.multiply(0.975D, 0.99D, 0.975D);
                    Vec3 horizontal = landing.subtract(this.position()).multiply(1, 0, 1);
                    double distance = horizontal.length();
                    Vec3 direction = distance > 0 ? horizontal.normalize().yRot((float) Math.toRadians(this.getYRot())) : Vec3.ZERO;
                    float tilt = (float) Math.min(15, (distance - 5 * velocity.horizontalDistance()) * 2);
                    this.setXRot(this.getXRot() + 0.1F * Mth.wrapDegrees((float) (direction.z * tilt) - this.getXRot()));
                    this.setRoll(this.roll() + 0.1F * Mth.wrapDegrees((float) (-direction.x * tilt) - this.roll()));
                }
                if (this.onGround()) { this.setRoll(this.roll() * 0.98F); this.setXRot(this.getXRot() * 0.98F); }
            }
            if (!hasEnergy) {
                this.enginePower *= 0.995F;
                this.engineStart = false;
                this.engineStartOver = false;
            } else {
                if (!this.engineStart && up) {
                    this.engineStart = true;
                    if (consumeEnergy) {
                        SoundEvent sound = VehicleSoundHelper.engineStartSound(this);
                        if (sound != null) this.level().playSound(null, this, sound, this.getSoundSource(), 1.2F, 1);
                    }
                }
                if (up && this.engineStartOver) this.enginePower = Math.min(this.enginePower + 0.0007F * engine.increment() * Math.min(++this.holdPowerTick, 10), 0.12F);
                if (this.engineStartOver && (down || back)) this.enginePower = Math.max(this.enginePower - 0.001F * engine.decrement() * Math.min(++this.holdPowerTick, 5), this.onGround() ? 0 : (down ? 0.0225F : 0.055F) / engine.liftSpeed());
                if (this.engineStart && !this.engineStartOver) this.enginePower = Math.min(this.enginePower + 0.0012F * engine.increment(), 0.045F);
                if (!(up || down || back) && this.engineStartOver) {
                    if (hover) this.enginePower = MthCompat.clamp(this.enginePower - 0.01D * velocity.y, 0, 0.12D);
                    else this.enginePower = velocity.y < 0 ? Math.min(this.enginePower + 0.0002F, 0.12F) : Math.max(this.enginePower - (this.onGround() ? 0.00005F : 0.0002F), 0);
                    this.holdPowerTick = 0;
                }
            }
        } else if (!this.onGround() && this.engineStartOver) {
            this.enginePower = Math.max(this.enginePower - 0.0003F, 0.01F);
            this.destroyRot += 0.08F;
            this.setXRot(this.getXRot() + (45 - this.getXRot()) * 0.05F * rotor);
            this.setYRot(this.getYRot() + this.destroyRot);
            this.setRoll(this.roll() + (-20 - this.roll()) * 0.1F * rotor);
            velocity = velocity.add(0, -this.destroyRot * 0.004D, 0);
        }
        if (this.isEngineDamaged()) this.enginePower *= 0.98F;
        this.wheelSteering *= 0.9F;
        float nextRotor = Mth.lerp(0.18F, rotor, (float) this.enginePower) * 0.9995F;
        this.entityData.set(DATA_PROPELLER_SPEED, nextRotor);
        if (consumeEnergy && this.engineStart) this.consumeEngineEnergyCost(this.scaledEngineEnergyCost(engine, true, Math.max(8.3333D * Math.abs(this.enginePower), 1.0E-4D)));
        velocity = velocity.add(this.helicopterLiftVector(nextRotor * engine.liftSpeed())).add(0, -0.06D, 0);
        if (this.enginePower > 0.04F) this.engineStartOver = true;
        if (this.enginePower < 0.0004F) { this.engineStart = false; this.engineStartOver = false; }
        this.updateVehicleBoundingBox();
        this.moveHelicopter(velocity);
        this.tickSwTerrain(engine);
    }

    private Vec3 swLandingPosition() {
        var tag = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK, Reference.id("auto_landing"));
        BlockPos origin = this.blockPosition();
        Vec3 nearest = null;
        double best = Double.MAX_VALUE;
        for (int x = -30; x <= 30; x++) for (int z = -30; z <= 30; z++) for (int y = -30; y <= 0; y++) {
            if (x*x + y*y + z*z > 900) continue;
            BlockPos pos = origin.offset(x,y,z);
            if (!this.level().getBlockState(pos).is(tag)) continue;
            double distance = this.position().distanceToSqr(pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5);
            if (distance < best) { best = distance; nearest = Vec3.atCenterOf(pos); }
        }
        return nearest;
    }

    private void tickSwTerrain(EngineInfo engine) {
        if (this.onGround()) {
            Matrix4d wheels = new Matrix4d().translate(this.getX(),this.getY(),this.getZ()).rotate(Axis.YP.rotationDegrees(-this.getYRot()));
            for (Vec3 point : engine.terrainPoints()) {
                Vector4d world = wheels.transform(new Vector4d(point.x, point.y - .02, point.z, 1));
                Vec3 p = new Vec3(world.x, world.y, world.z);
                var hit = this.level().clip(new ClipContext(p, p.add(0,-512,0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
                BlockPos pos = BlockPos.containing(p);
                if (this.level().getBlockState(pos.above()).canOcclude()) pos = pos.above();
                var shape = this.level().getBlockState(pos).getCollisionShape(this.level(),pos);
                double height = !shape.isEmpty() ? p.y - shape.max(Direction.Axis.Y) - pos.getY()
                        : hit.getType() == HitResult.Type.BLOCK && this.level().noCollision(new AABB(p,p)) ? MthCompat.clamp(p.y - hit.getLocation().y,0,20) : 0;
                AABB bounds = this.getBoundingBox();
                Vec3 origin = this.position();
                var support = this.level().findSupportingBlock(this, new AABB(bounds.minX,bounds.minY - 1.0E-6D,bounds.minZ,bounds.maxX,bounds.minY,bounds.maxZ));
                if (support.isPresent()) origin = origin.add(Vec3.atCenterOf(support.get()).subtract(origin).scale(.6));
                Vec3 horizontal = p.subtract(origin).multiply(1,0,1);
                double distance = horizontal.length();
                Vec3 direction = distance > 0 ? horizontal.normalize().yRot((float) Math.toRadians(this.getYRot())) : Vec3.ZERO;
                float tilt = (float) Math.min(height * 9 * engine.terrainRotateRate() * distance,45);
                this.setXRot(this.getXRot() + .03F * Mth.wrapDegrees((float) (direction.z * tilt) - this.getXRot()));
                this.setRoll(this.roll() + .03F * Mth.wrapDegrees((float) (-direction.x * tilt) - this.roll()));
            }
        } else if (this.swSubmergedHeight() > 0) { this.setXRot(this.getXRot() * .9F); this.setRoll(this.roll() * .9F); }
    }

    public double enginePower() { return this.enginePower; }
    public double steeringPower() { return this.wheelSteering; }
    public double rudderPower() { return this.rudder; }
    public boolean engineStarted() { return this.engineStart; }
    public boolean engineReady() { return this.engineStartOver; }
    public VehicleWeaponInfo selectedVehicleWeaponInfo(Entity passenger) { return this.selectedWeapon(passenger); }
    public boolean isPassengerAiming(Entity passenger) {
        if (passenger.getVehicle() != this) return false;
        int seat = this.getSeatIndex(passenger);
        return seat >= 0 && seat < 31 && (this.entityData.get(DATA_AIMING_SEATS) & (1 << seat)) != 0;
    }

    public float partHealthFraction(OBBInfo.Part part) {
        float health = switch (part) {
            case WHEEL_LEFT -> this.entityData.get(DATA_LEFT_WHEEL_HEALTH);
            case WHEEL_RIGHT -> this.entityData.get(DATA_RIGHT_WHEEL_HEALTH);
            case MAIN_ENGINE -> this.entityData.get(DATA_ENGINE_HEALTH);
            case SUB_ENGINE -> this.entityData.get(DATA_SUB_ENGINE_HEALTH);
            case TURRET -> this.entityData.get(DATA_TURRET_HEALTH);
            default -> this.vehicleHealth() / Math.max(1.0F, this.maxVehicleHealth()) * PART_MAX_HEALTH;
        };
        return MthCompat.clamp(health / PART_MAX_HEALTH, 0, 1);
    }

    /** Snap control poses alongside teleports and forced server corrections. */
    public void snapControlInterpolation() {
        this.rollO = this.roll();
        this.swRudderO = this.rudder;
        this.turretYawO = this.turretYaw();
        this.turretPitchO = this.turretPitch();
    }

    public void syncAuthoritativeControls(double power, double steering, double rudder, float roll, boolean started, boolean ready) {
        if (!this.usesSwControls()) return;
        if (!Double.isFinite(power) || !Double.isFinite(steering) || !Double.isFinite(rudder) || !Float.isFinite(roll)) return;
        this.enginePower = power;
        this.wheelSteering = steering;
        this.rudder = rudder;
        this.setRoll(roll);
        this.engineStart = started;
        this.engineStartOver = ready;
    }

    private void animateSwWheels(EngineInfo engine, Vec3 velocity, boolean track) {
        double speed = velocity.dot(this.getViewVector(1));
        double differential = MthCompat.clamp(engine.wheelDifferential() * this.wheelSteering, -5, 5);
        this.swMotionAnimation[0] += (float) (-engine.wheelRotSpeed() * speed + (track ? differential : -differential * velocity.length()));
        this.swMotionAnimation[1] += (float) (-engine.wheelRotSpeed() * speed + (track ? -differential : differential * velocity.length()));
        if (track) {
            double offset = MthCompat.clamp(engine.trackDifferential() * Math.PI * this.wheelSteering, -5, 5);
            this.swMotionAnimation[2] += (float) (-engine.trackRotSpeed() * Math.PI * speed + offset);
            this.swMotionAnimation[3] += (float) (-engine.trackRotSpeed() * Math.PI * speed - offset);
        }
    }

    public float swWheelRotation(boolean left, float partialTick) {
        int index = left ? 0 : 1;
        return Mth.lerp(partialTick, this.swMotionAnimation[index + 4], this.swMotionAnimation[index]);
    }

    public float swTrackPhase(boolean left, int index, float partialTick) {
        int side = left ? 2 : 3;
        float phase = Mth.lerp(partialTick, this.swMotionAnimation[side + 4], this.swMotionAnimation[side]) + 2 * index;
        return (phase % 100 + 100) % 100;
    }

    public float swRudderRotation(float partialTick) { return (float) Mth.lerp(partialTick, this.swRudderO, this.rudder); }

    public float swCameraRoll(Entity passenger, float cameraYaw, float partialTick) {
        float angle = Mth.wrapDegrees(cameraYaw - Mth.rotLerp(partialTick, this.yRotO, this.getYRot()));
        if ("vehicleflat".equalsIgnoreCase(this.seatForPassenger(passenger, this.getPassengers().indexOf(passenger)).transform())) angle = 0;
        float rollRate = (Math.abs(angle) - 90) / 90;
        float pitchRate = Math.abs(angle) <= 90 ? angle / 90 : angle < 0 ? -(180 + angle) / 90 : (180 - angle) / 90;
        // Camera quaternion is inverted for the view matrix; SW's render-stage Z rotation has the opposite sign.
        return rollRate * this.roll(partialTick) + pitchRate * Mth.lerp(partialTick, this.xRotO, this.getXRot());
    }

    public Vec3 swAircraftCameraPosition(Entity passenger, float partialTick, double freeYaw, double freePitch, double distance) {
        CameraPos camera = this.seatForPassenger(passenger, this.getPassengers().indexOf(passenger)).zoomCamera();
        Vec3 origin = this.interpolatedVehiclePosition(partialTick).add(0,this.rotateOffsetHeight(),0);
        Matrix4d transform = new Matrix4d().translate(origin.x,origin.y,origin.z)
                .rotate(Axis.YP.rotationDegrees((float) (-Mth.rotLerp(partialTick,this.yRotO,this.getYRot()) + freeYaw)))
                .rotate(Axis.XP.rotationDegrees((float) (Mth.lerp(partialTick,this.xRotO,this.getXRot()) + freePitch)));
        Vector4d world = transform.transform(new Vector4d(camera.aircraftX(),camera.aircraftY()+.1D*distance,camera.aircraftZ()-distance,1));
        Vec3 desired = new Vec3(world.x,world.y,world.z);
        Vec3 direction = desired.subtract(origin).normalize();
        var hit = this.level().clip(new ClipContext(origin,desired.add(direction),ClipContext.Block.VISUAL,ClipContext.Fluid.NONE,passenger));
        return hit.getType() == HitResult.Type.MISS ? desired : hit.getLocation().subtract(direction);
    }
}
