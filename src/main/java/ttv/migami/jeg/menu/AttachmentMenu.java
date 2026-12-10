package ttv.migami.jeg.menu;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.jetbrains.annotations.NotNull;
import ttv.migami.jeg.Reference;
import ttv.migami.jeg.init.ModMenuTypes;
import ttv.migami.jeg.init.ModSounds;
import ttv.migami.jeg.item.GunItem;
import ttv.migami.jeg.item.attachment.AttachmentType;
import ttv.migami.jeg.item.attachment.GunAttachments;

public final class AttachmentMenu extends AbstractContainerMenu {
    private static final AttachmentType[] TYPES = AttachmentType.values();
    private static final int ATTACHMENT_SLOT_COUNT = TYPES.length;
    private static final int PLAYER_INVENTORY_START = ATTACHMENT_SLOT_COUNT;
    private static final int PLAYER_INVENTORY_END = PLAYER_INVENTORY_START + 27;
    private static final int HOTBAR_END = PLAYER_INVENTORY_END + 9;

    private final net.minecraft.world.entity.player.Player advancementPlayer;
    private final ItemStack weapon;
    private final int selectedSlot;
    private final Container attachments = new SimpleContainer(ATTACHMENT_SLOT_COUNT) {
        @Override
        public void setChanged() {
            super.setChanged();
            AttachmentMenu.this.writeAttachments();
        }
    };
    private boolean loaded;

    public AttachmentMenu(int containerId, Inventory playerInventory) {
        super(ModMenuTypes.ATTACHMENT_MENU.get(), containerId);
        this.weapon = playerInventory.getSelectedItem();
        this.advancementPlayer = playerInventory.player;
        this.selectedSlot = playerInventory.getSelectedSlot();
        this.loadAttachments();

        for (int index = 0; index < ATTACHMENT_SLOT_COUNT; index++) {
            AttachmentType type = TYPES[index];
            int y = type.isCosmetic()
                    ? 8 + 26 + index * 18 - 18
                    : 8 + index * 18 - 18;
            this.addSlot(new AttachmentSlot(this.attachments, this.weapon, type, playerInventory.player, index, -64, y));
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 102 + row * 18, Slot.Section.INVENTORY));
            }
        }

        for (int col = 0; col < 9; col++) {
            Slot slot = col == this.selectedSlot
                    ? new LockedSlot(playerInventory, col, 8 + col * 18, 160)
                    : new Slot(playerInventory, col, 8 + col * 18, 160, Slot.Section.HOTBAR);
            this.addSlot(slot);
        }
        this.loaded = true;
    }

    public static SimpleMenuProvider provider() {
        return new SimpleMenuProvider(
                (containerId, playerInventory, player) -> new AttachmentMenu(containerId, playerInventory),
                net.minecraft.network.chat.Component.translatable("container.jeg.attachments")
        );
    }

    public boolean isLoaded() {
        return this.loaded;
    }

    public AttachmentType typeAt(int index) {
        return TYPES[index];
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return player.getInventory().getSelectedItem() == this.weapon && this.weapon.getItem() instanceof GunItem;
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            copy = stack.copy();
            if (index < ATTACHMENT_SLOT_COUNT) {
                if (!this.moveItemStackTo(stack, PLAYER_INVENTORY_START, HOTBAR_END, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(stack, 0, ATTACHMENT_SLOT_COUNT, false)) {
                return ItemStack.EMPTY;
            }

            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return copy;
    }

    private void loadAttachments() {
        for (int index = 0; index < TYPES.length; index++) {
            AttachmentType type = TYPES[index];
            ItemStack stack = GunAttachments.stack(this.weapon, type).orElse(ItemStack.EMPTY);
            this.attachments.setItem(index, stack);
        }
    }

    private void writeAttachments() {
        if (!this.loaded) {
            return;
        }
        for (int index = 0; index < TYPES.length; index++) {
            AttachmentType type = TYPES[index];
            ItemStack stack = this.attachments.getItem(index);
            ItemStack previous = GunAttachments.stack(this.weapon, type).orElse(ItemStack.EMPTY);
            if (stack.isEmpty()) {
                GunAttachments.clear(this.weapon, type);
            } else if (type.isCosmetic()) {
                GunAttachments.setCosmetic(this.weapon, type, stack);
            } else {
                GunAttachments.set(this.weapon, type, stack);
            }
            ItemStack written = GunAttachments.stack(this.weapon, type).orElse(ItemStack.EMPTY);
            if (!written.isEmpty() && !ItemStack.isSameItemSameComponents(previous, written)) {
                ttv.migami.jeg.advancement.GameplayActions.action(this.advancementPlayer, "attachment_install", net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(written.getItem()));
                if (type == AttachmentType.DYE) ttv.migami.jeg.advancement.GameplayActions.action(this.advancementPlayer, "gun_dye", net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(written.getItem()));
            }
        }
    }

    private static final class AttachmentSlot extends Slot {
        private final ItemStack weapon;
        private final AttachmentType type;
        private final Player player;

        private AttachmentSlot(Container container, ItemStack weapon, AttachmentType type, Player player, int index, int x, int y) {
            super(container, index, x, y, Slot.Section.EQUIPMENT);
            this.weapon = weapon;
            this.type = type;
            this.player = player;
        }

        @Override
        public boolean isActive() {
            return GunAttachments.canUseAttachmentSlot(this.weapon, this.type);
        }

        @Override
        public boolean mayPlace(@NotNull ItemStack stack) {
            return GunAttachments.canAttachStack(this.weapon, this.type, stack);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean mayPickup(@NotNull Player player) {
            ItemStack stack = this.getItem();
            return (stack.isEmpty() || player.getAbilities().instabuild || !hasBindingCurse(player, stack)) && super.mayPickup(player);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (!this.player.level().isClientSide()) {
                var holder = ModSounds.ALL.get(Reference.id("ui.weapon.attach"));
                if (holder != null) {
                    this.player.level().playSound(null, this.player.getX(), this.player.getY() + 1.0D, this.player.getZ(), holder.get(), SoundSource.PLAYERS, 0.5F, this.hasItem() ? 1.0F : 0.75F);
                }
            }
        }

        private static boolean hasBindingCurse(Player player, ItemStack stack) {
            HolderLookup.RegistryLookup<Enchantment> lookup = player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            return lookup.get(Enchantments.BINDING_CURSE)
                    .map((Holder.Reference<Enchantment> holder) -> EnchantmentHelper.getItemEnchantmentLevel(holder, stack) > 0)
                    .orElse(false);
        }
    }

    private static final class LockedSlot extends Slot {
        private LockedSlot(Container container, int index, int x, int y) {
            super(container, index, x, y, Slot.Section.HOTBAR);
        }

        @Override
        public boolean mayPickup(@NotNull Player player) {
            return false;
        }
    }
}
