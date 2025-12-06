package dev.huskuraft.universal.vanilla.core;

import dev.huskuraft.universal.api.core.Inventory;
import dev.huskuraft.universal.api.core.ItemStack;

public record MinecraftInventory(net.minecraft.world.entity.player.Inventory refs) implements Inventory {

    @Override
    public ItemStack getItem(int index) {
        return new MinecraftContainer(refs).getItem(index);
    }

    @Override
    public void setItem(int index, ItemStack itemStack) {
        new MinecraftContainer(refs).setItem(index, itemStack);
    }

    @Override
    public int getBagSize() {
        return refs.getNonEquipmentItems().size();
    }

    @Override
    public int getArmorSize() {
        return refs.equipment.items.size() - 1;
    }

    @Override
    public int getOffhandSize() {
        return 1;
    }

    @Override
    public int getHotbarSize() {
        return net.minecraft.world.entity.player.Inventory.getSelectionSize();
    }

    @Override
    public int getSelected() {
        return refs.getSelectedSlot();
    }

}
