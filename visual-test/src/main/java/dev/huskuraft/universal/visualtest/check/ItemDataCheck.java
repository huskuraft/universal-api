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

/**
 * {@code BlockItem#applyItemData} in a real world (effortless #210): a block placed the way a
 * build places it, {@code setBlockAndUpdate} then {@code applyItemData}, must hold what its item
 * carried. Uses a shulker box because its contents travel as block entity data up to 1.20.4 and
 * as a data component from 1.20.5, so one check covers both of the implementation's paths.
 *
 * <p>Also checks the item data API the picker relies on: {@code ItemStack#isSameItemSameData},
 * {@code World#saveItemStack}/{@code #loadItemStack}, and the data version they stamp and check:
 * data a newer Minecraft saved is refused, and a box 1.17.1 saved upgrades through vanilla's data
 * fixer to equal the box the {@code /give} made.
 *
 * <p>The runner gives the player a box holding three diamonds first, with both {@code /give}
 * syntaxes ({@link #GIVE_COMMANDS}); each version accepts exactly one. Run on the server thread.
 */
public final class ItemDataCheck {

    public static final List<String> GIVE_COMMANDS = List.of(
            "clear @a",
            // 1.20.5+: data components
            "give @a minecraft:shulker_box[minecraft:container=[{slot:0,item:{id:\"minecraft:diamond\",count:3}}]] 1",
            // up to 1.20.4: NBT
            "give @a minecraft:shulker_box{BlockEntityTag:{Items:[{Slot:0b,id:\"minecraft:diamond\",Count:3b}]}} 1");

    /** Behind the camera, which looks north from {@code WorldScene.CAMERA}, so no scene sees them. */
    private static final BlockPosition FILLED = new BlockPosition(0, 100, 12);
    private static final BlockPosition EMPTY = new BlockPosition(2, 100, 12);

    private ItemDataCheck() {
    }

    /** One result per check: {name, PASS or FAIL, detail}. */
    public static List<String[]> run(Server server) {
        var results = new ArrayList<String[]>();
        var players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) {
            results.add(new String[]{"item_data_filled", "FAIL", "no player on the server"});
            return results;
        }
        var player = players.get(0);
        var world = player.getWorld();
        var given = findShulkerBox(player);
        if (given == null) {
            results.add(new String[]{"item_data_filled", "FAIL", "/give produced no shulker box"});
            return results;
        }
        var blockItem = (BlockItem) given.getItem();

        var filled = place(world, player, blockItem, FILLED, given);
        results.add(filled.equals(List.of("minecraft:diamond"))
                ? new String[]{"item_data_filled", "PASS", "placed box holds " + filled}
                : new String[]{"item_data_filled", "FAIL", "placed box holds " + filled + ", expected [minecraft:diamond]"});

        var empty = place(world, player, blockItem, EMPTY, blockItem.getDefaultStack());
        results.add(empty != null && empty.isEmpty()
                ? new String[]{"item_data_empty", "PASS", "placed box is empty"}
                : new String[]{"item_data_empty", "FAIL", "placed box holds " + empty + ", expected nothing"});

        results.add(given.getCount() == 1
                ? new String[]{"item_data_item_kept", "PASS", "the source item is untouched"}
                : new String[]{"item_data_item_kept", "FAIL", "the source item count changed to " + given.getCount()});

        // ItemStack#isSameItemSameData: NBT up to 1.20.4, data components after.
        var plain = blockItem.getDefaultStack();
        var sameAsCopy = given.isSameItemSameData(given.copy());
        var sameAsPlain = given.isSameItemSameData(plain);
        results.add(sameAsCopy && !sameAsPlain
                ? new String[]{"item_same_data", "PASS", "a filled box matches its copy, not an empty box"}
                : new String[]{"item_same_data", "FAIL", "same as its copy: " + sameAsCopy + ", same as an empty box: " + sameAsPlain});

        // World#saveItemStack / #loadItemStack: what keeps a picked box in presets and packets.
        var loaded = world.loadItemStack(world.saveItemStack(given));
        results.add(loaded != null && !loaded.isEmpty() && loaded.isSameItemSameData(given)
                ? new String[]{"item_save_load", "PASS", "a filled box saves and loads with its contents"}
                : new String[]{"item_save_load", "FAIL", "loaded back as " + loaded});

        // Saved data carries the data version that saved it, as vanilla's own saves do.
        var stamped = world.saveItemStack(given).getIntOrElse(World.DATA_VERSION_KEY, -1);
        results.add(stamped == world.getDataVersion()
                ? new String[]{"item_data_version", "PASS", "saved with DataVersion " + stamped}
                : new String[]{"item_data_version", "FAIL", "saved with DataVersion " + stamped + ", expected " + world.getDataVersion()});

        // What a newer Minecraft saved cannot be read here: refused, not loaded as something else.
        var newer = world.saveItemStack(given);
        newer.putInt(World.DATA_VERSION_KEY, world.getDataVersion() + 1);
        var newerLoaded = world.loadItemStack(newer);
        results.add(!world.canLoadItemStack(newer) && (newerLoaded == null || newerLoaded.isEmpty())
                ? new String[]{"item_newer_version", "PASS", "data from a newer version is refused"}
                : new String[]{"item_newer_version", "FAIL", "can load: " + world.canLoadItemStack(newer) + ", loaded as " + newerLoaded});

        // What 1.17.1 saved loads in every later version, through vanilla's data fixer: the same box
        // the /give made, however this version stores its contents.
        var upgraded = world.loadItemStack(savedBy1171());
        results.add(upgraded != null && !upgraded.isEmpty() && upgraded.isSameItemSameData(given)
                ? new String[]{"item_upgrade", "PASS", "a box saved by 1.17.1 loads with its contents"}
                : new String[]{"item_upgrade", "FAIL", "a box saved by 1.17.1 loaded as " + upgraded + (upgraded == null || upgraded.isEmpty() ? "" : " with " + world.saveItemStack(upgraded).getTags())});
        return results;
    }

    /** The /give'n box as 1.17.1 saves it: NBT, its contents in {@code BlockEntityTag}, DataVersion 2730. */
    private static RecordTag savedBy1171() {
        var diamond = RecordTag.newRecord();
        diamond.putByte("Slot", (byte) 0);
        diamond.putString("id", "minecraft:diamond");
        diamond.putByte("Count", (byte) 3);
        var blockEntity = RecordTag.newRecord();
        blockEntity.putTag("Items", ListTag.of(List.of(diamond)));
        var data = RecordTag.newRecord();
        data.putTag("BlockEntityTag", blockEntity);
        var stack = RecordTag.newRecord();
        stack.putString("id", "minecraft:shulker_box");
        stack.putByte("Count", (byte) 1);
        stack.putTag("tag", data);
        stack.putInt(World.DATA_VERSION_KEY, 2730);
        return stack;
    }

    private static ItemStack findShulkerBox(Player player) {
        for (var stack : player.getInventory().getItems()) {
            if (!stack.isEmpty() && stack.getItem() instanceof BlockItem && stack.getItem().getId().getString().equals("minecraft:shulker_box")) {
                return stack;
            }
        }
        return null;
    }

    /** Places the box as a build does, then lists the item ids its block entity holds (null: no block entity). */
    private static List<String> place(World world, Player player, BlockItem blockItem, BlockPosition position, ItemStack stack) {
        // Cleared first: the world can outlive a run, and setting the same block again keeps the
        // old block entity, so a box left by an earlier run would pass without applyItemData.
        world.removeBlock(position, false);
        world.setBlockAndUpdate(position, blockItem.getBlock().getDefaultBlockState());
        blockItem.applyItemData(world, player, position, stack);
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

}
