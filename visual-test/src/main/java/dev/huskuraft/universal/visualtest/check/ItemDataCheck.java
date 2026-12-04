package dev.huskuraft.universal.visualtest.check;

import java.util.ArrayList;
import java.util.List;

import dev.huskuraft.universal.api.core.BlockItem;
import dev.huskuraft.universal.api.core.BlockPosition;
import dev.huskuraft.universal.api.core.ItemStack;
import dev.huskuraft.universal.api.core.Player;
import dev.huskuraft.universal.api.core.World;
import dev.huskuraft.universal.api.platform.Server;
import dev.huskuraft.universal.api.tag.ListTag;
import dev.huskuraft.universal.api.tag.RecordTag;

// applyItemData in a real world (effortless #210), plus the item data API the picker relies on
public final class ItemDataCheck {

    public static final List<String> GIVE_COMMANDS = List.of(
            "clear @a",
            // 1.20.5+: data components
            "give @a minecraft:shulker_box[minecraft:container=[{slot:0,item:{id:\"minecraft:diamond\",count:3}}]] 1",
            // up to 1.20.4: NBT
            "give @a minecraft:shulker_box{BlockEntityTag:{Items:[{Slot:0b,id:\"minecraft:diamond\",Count:3b}]}} 1");

    // behind the camera, so no scene sees them
    private static final BlockPosition FILLED = new BlockPosition(0, 100, 12);
    private static final BlockPosition EMPTY = new BlockPosition(2, 100, 12);

    private ItemDataCheck() {
    }

    public static List<CheckResult> run(Server server) {
        var players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) {
            return List.of(CheckResult.fail("item_data_filled", "no player on the server"));
        }
        var player = players.get(0);
        var world = player.getWorld();
        var given = findShulkerBox(player);
        if (given == null) {
            return List.of(CheckResult.fail("item_data_filled", "/give produced no shulker box"));
        }
        var blockItem = (BlockItem) given.getItem();
        var results = new ArrayList<CheckResult>();

        var filled = place(world, player, blockItem, FILLED, given);
        results.add(CheckResult.of("item_data_filled", List.of("minecraft:diamond").equals(filled), "placed box holds " + filled));

        var empty = place(world, player, blockItem, EMPTY, blockItem.getDefaultStack());
        results.add(CheckResult.of("item_data_empty", List.of().equals(empty), "placed box holds " + empty));

        results.add(CheckResult.of("item_data_item_kept", given.getCount() == 1, "source item count " + given.getCount()));

        var sameAsCopy = given.isSameItemSameData(given.copy());
        var sameAsPlain = given.isSameItemSameData(blockItem.getDefaultStack());
        results.add(CheckResult.of("item_same_data", sameAsCopy && !sameAsPlain, "same as its copy: " + sameAsCopy + ", same as an empty box: " + sameAsPlain));

        var loaded = world.loadItemStack(world.saveItemStack(given));
        results.add(CheckResult.of("item_save_load", isSame(loaded, given), "loaded back as " + loaded));

        var stamped = world.saveItemStack(given).getIntOrElse(World.DATA_VERSION_KEY, -1);
        results.add(CheckResult.of("item_data_version", stamped == world.getDataVersion(), "saved with DataVersion " + stamped + ", this game is " + world.getDataVersion()));

        var newer = world.saveItemStack(given);
        newer.putInt(World.DATA_VERSION_KEY, world.getDataVersion() + 1);
        var newerLoaded = world.loadItemStack(newer);
        results.add(CheckResult.of("item_newer_version", !world.canLoadItemStack(newer) && (newerLoaded == null || newerLoaded.isEmpty()), "loaded as " + newerLoaded));

        // a box 1.17.1 saved upgrades through vanilla's data fixer to the /give'n box
        var upgraded = world.loadItemStack(savedBy1171());
        results.add(CheckResult.of("item_upgrade", isSame(upgraded, given), "loaded as " + upgraded));

        return results;
    }

    private static boolean isSame(ItemStack itemStack, ItemStack expected) {
        return itemStack != null && !itemStack.isEmpty() && itemStack.isSameItemSameData(expected);
    }

    private static ItemStack findShulkerBox(Player player) {
        for (var itemStack : player.getInventory().getItems()) {
            if (!itemStack.isEmpty() && itemStack.getItem() instanceof BlockItem && itemStack.getItem().getId().getString().equals("minecraft:shulker_box")) {
                return itemStack;
            }
        }
        return null;
    }

    // null: no block entity
    private static List<String> place(World world, Player player, BlockItem blockItem, BlockPosition position, ItemStack itemStack) {
        // a box left by an earlier run would keep its block entity and pass without applyItemData
        world.removeBlock(position, false);
        world.setBlockAndUpdate(position, blockItem.getBlock().getDefaultBlockState());
        blockItem.applyItemData(world, player, position, itemStack);
        var blockEntity = world.getBlockEntity(position);
        if (blockEntity == null) {
            return null;
        }
        var items = blockEntity.getTag().getTags().get("Items");
        if (items == null) {
            return List.of();
        }
        return items.asList().stream().map(item -> item.asRecord().getString("id")).toList();
    }

    private static RecordTag savedBy1171() {
        var diamond = RecordTag.newRecord();
        diamond.putByte("Slot", (byte) 0);
        diamond.putString("id", "minecraft:diamond");
        diamond.putByte("Count", (byte) 3);
        var blockEntity = RecordTag.newRecord();
        blockEntity.putTag("Items", ListTag.of(List.of(diamond)));
        var tag = RecordTag.newRecord();
        tag.putTag("BlockEntityTag", blockEntity);
        var itemStack = RecordTag.newRecord();
        itemStack.putString("id", "minecraft:shulker_box");
        itemStack.putByte("Count", (byte) 1);
        itemStack.putTag("tag", tag);
        itemStack.putInt(World.DATA_VERSION_KEY, 2730);
        return itemStack;
    }

}
