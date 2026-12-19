package noppes.npcs.blocks.custom.tiles;

import noppes.npcs.util.NbtCompat;

import net.minecraft.core.registries.BuiltInRegistries;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.state.BlockState;
import noppes.npcs.CustomBlocks;
import noppes.npcs.CustomNpcs;
import noppes.npcs.blocks.custom.CustomChest;
import noppes.npcs.containers.ContainerChestCustom;
import noppes.npcs.util.ValueUtil;

import javax.annotation.Nonnull;

public class CustomTileEntityChest extends BlockEntity implements net.minecraft.world.Container, net.minecraft.world.MenuProvider {

    protected @Nonnull SoundEvent sound_open;
    protected @Nonnull SoundEvent sound_close;
    protected String name;
    protected String blockName;
    public final CustomChest block;
    public Identifier chestTexture;
    public int guiColor;
    public int[] guiColorArr;
    public boolean isChest;

    private NonNullList<ItemStack> items;

    // For chest animation
    public float lidAngle;
    public float prevLidAngle;
    private int numPlayersUsing;

    private final ContainerOpenersCounter openersCounter = new ContainerOpenersCounter() {
        @Override
        protected void onOpen(@Nonnull Level level, @Nonnull BlockPos pos, @Nonnull BlockState state) {
            playSound(level, pos, state, sound_open);
        }

        @Override
        protected void onClose(@Nonnull Level level, @Nonnull BlockPos pos, @Nonnull BlockState state) {
            playSound(level, pos, state, sound_close);
        }

        @Override
        protected void openerCountChanged(@Nonnull Level level, @Nonnull BlockPos pos, @Nonnull BlockState state, int count, int openCount) {
            if (isChest) {
                level.blockEvent(pos, state.getBlock(), 1, openCount);
            }
        }

        @Override
        public boolean isOwnContainer(Player player) {
            if (player.containerMenu instanceof ContainerChestCustom container) {
                return container.getTileEntity() == CustomTileEntityChest.this;
            }
            return false;
        }
    };

    static void playSound(Level level, BlockPos pos, BlockState ignoredState, SoundEvent sound) {
        double d0 = (double) pos.getX() + 0.5D;
        double d1 = (double) pos.getY() + 0.5D;
        double d2 = (double) pos.getZ() + 0.5D;
        level.playSound(null, d0, d1, d2, sound, SoundSource.BLOCKS, 0.5F, level.getRandom().nextFloat() * 0.1F + 0.9F);
    }

    public CustomTileEntityChest(BlockPos pos, BlockState state) {
        super(CustomBlocks.tile_custom_chest, pos, state);
        this.block = ((CustomChest) state.getBlock());
        this.isChest = block.isChest;
        this.blockName = block.getCustomName();
        CompoundTag nbtData = block.getCustomNbt().getMCNBT();

        this.chestTexture = nbtData.isEmpty() ? null
                : Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "textures/entity/chest/" + blockName + ".png");

        if (nbtData.contains("Name")) {
            this.name = nbtData.getStringOr("Name", "");
        } else {
            this.name = "custom.chest." + blockName;
        }

        if (nbtData.contains("GUIColor")) {
            this.guiColor = nbtData.getIntOr("GUIColor", 0);
        } else {
            this.guiColor = -1;
        }

        if (nbtData.contains("GUIColor")) {
            this.guiColor = -1;
            this.guiColorArr = nbtData.getIntArray("GUIColor").orElse(new int[0]);
        } else {
            this.guiColorArr = null;
        }

        int size = nbtData.contains("Size") ? ValueUtil.correctInt(nbtData.getIntOr("Size", 0), 1, 189) : 9;
        this.items = NonNullList.withSize(size, ItemStack.EMPTY);

        SoundEvent soundOpen = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(nbtData.getStringOr("SoundOpen", "")));
        this.sound_open = soundOpen != null ? soundOpen : SoundEvents.CHEST_OPEN;

        SoundEvent soundClose = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(nbtData.getStringOr("SoundClose", "")));
        this.sound_close = soundClose != null ? soundClose : SoundEvents.CHEST_CLOSE;
    }

    // Client tick for lid animation
    public static void clientTick(Level ignoredLevel, BlockPos ignoredPos, BlockState ignoredState, CustomTileEntityChest tile) {
        tile.prevLidAngle = tile.lidAngle;
        // if (tile.numPlayersUsing > 0 && tile.lidAngle == 0.0F) { } // Sound is handled by ContainerOpenersCounter
        if (tile.numPlayersUsing == 0 && tile.lidAngle > 0.0F || tile.numPlayersUsing > 0 && tile.lidAngle < 1.0F) {
            if (tile.numPlayersUsing > 0) {
                tile.lidAngle += 0.1F;
            } else {
                tile.lidAngle -= 0.1F;
            }
            if (tile.lidAngle > 1.0F) {
                tile.lidAngle = 1.0F;
            }
            // if (tile.lidAngle < 0.5F && f2 >= 0.5F) { } // Close sound handled by counter
            if (tile.lidAngle < 0.0F) {
                tile.lidAngle = 0.0F;
            }
        }
    }

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public @Nonnull ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public @Nonnull ItemStack removeItem(int slot, int amount) {
        return ContainerHelper.removeItem(items, slot, amount);
    }

    @Override
    public @Nonnull ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, @Nonnull ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) {
            stack.setCount(getMaxStackSize());
        }
        setChanged();
    }

    @Override
    public boolean stillValid(@Nonnull Player player) {
        if (level == null || level.getBlockEntity(worldPosition) != this) {
            return false;
        }
        return player.distanceToSqr((double) worldPosition.getX() + 0.5D, (double) worldPosition.getY() + 0.5D, (double) worldPosition.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    @Override
    public @Nonnull Component getDisplayName() {
        if (name.isEmpty()) { return Component.translatable("custom.chest.chestexample"); }
        return Component.translatable(name);
    }

    @Override
    protected void loadAdditional(@Nonnull net.minecraft.world.level.storage.ValueInput input) {
        super.loadAdditional(input);
        CompoundTag compound = NbtCompat.toCompound(input);
        if (!compound.contains("Items")) { return; }
        this.isChest = compound.getBooleanOr("IsChest", false);
        this.guiColor = -1;
        this.guiColorArr = null;
        this.name = compound.getStringOr("CustomName", "");

        if (compound.contains("Texture")) {
            this.chestTexture = Identifier.parse(compound.getStringOr("Texture", ""));
        } else {
            this.chestTexture = null;
        }

        if (compound.contains("GUIColor")) {
            this.guiColorArr = compound.getIntArray("GUIColor").orElse(new int[0]);
        } else if (compound.contains("GUIColor")) {
            this.guiColor = compound.getIntOr("GUIColor", 0);
        }

        SoundEvent soundOpen = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(compound.getStringOr("SoundOpen", "")));
        this.sound_open = soundOpen != null ? soundOpen : SoundEvents.CHEST_OPEN;

        SoundEvent soundClose = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(compound.getStringOr("SoundClose", "")));
        this.sound_close = soundClose != null ? soundClose : SoundEvents.CHEST_CLOSE;

        int size = compound.contains("Size") ? ValueUtil.correctInt(compound.getIntOr("Size", 0), 1, 189) : 9;
        if (size != items.size()) {
            items = NonNullList.withSize(size, ItemStack.EMPTY);
        }
        items.clear();
        ContainerHelper.loadAllItems(input, items);
    }

    @Override
    protected void saveAdditional(@Nonnull net.minecraft.world.level.storage.ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag compound = new CompoundTag();
        compound.putBoolean("IsChest", this.isChest);
        compound.putInt("Size", this.items.size());
        compound.putString("CustomName", this.name.isEmpty() ? "custom.chest.chestexample" : this.name);
        if (this.chestTexture != null) {
            compound.putString("Texture", this.chestTexture.toString());
        }
        if (this.guiColor != -1) {
            compound.putInt("GUIColor", this.guiColor);
        }
        if (this.guiColorArr != null) {
            compound.putIntArray("GUIColor", this.guiColorArr);
        }
        compound.putString("SoundOpen", this.sound_open.location().toString());
        compound.putString("SoundClose", this.sound_close.location().toString());
        output.store(compound);
        ContainerHelper.saveAllItems(output, this.items);
    }

    @Override
    public boolean triggerEvent(int type, int variant) {
        if (type == 1) {
            this.numPlayersUsing = variant;
            return true;
        }
        return super.triggerEvent(type, variant);
    }

    @Override
    public void startOpen(@Nonnull net.minecraft.world.entity.ContainerUser user) {
        if (!remove && !user.getLivingEntity().isSpectator() && level != null) {
            openersCounter.incrementOpeners(user.getLivingEntity(), level, getBlockPos(), getBlockState(), user.getContainerInteractionRange());
        }
    }

    @Override
    public void stopOpen(@Nonnull net.minecraft.world.entity.ContainerUser user) {
        if (!remove && !user.getLivingEntity().isSpectator() && level != null) {
            openersCounter.decrementOpeners(user.getLivingEntity(), level, getBlockPos(), getBlockState());
        }
    }

    @Override
    public @Nonnull AbstractContainerMenu createMenu(int containerId, @Nonnull Inventory inv, @Nonnull Player player) {
        return new ContainerChestCustom(containerId, inv, this);
    }

    // Lock support
    private String lockCode = "";

    public boolean isLocked() {
        return !lockCode.isEmpty();
    }

    public boolean canUnlock(Player player) {
        return lockCode.isEmpty() || lockCode.contains(player.getName().getString()) || player.isCreative();
    }

    @SuppressWarnings("unused")
    public void setLockCode(String code) {
        this.lockCode = code;
    }

    public String getLockCode() {
        return lockCode;
    }

    public float getOpenNess(float partialTicks) {
        return prevLidAngle + (lidAngle - prevLidAngle) * partialTicks;
    }

}