package dev.huskuraft.universal.vanilla.platform;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.google.auto.service.AutoService;

import dev.huskuraft.universal.api.core.ItemStack;
import dev.huskuraft.universal.api.input.KeyBinding;
import dev.huskuraft.universal.api.platform.ClientContentFactory;
import dev.huskuraft.universal.api.platform.SearchBy;
import dev.huskuraft.universal.api.platform.SearchTree;
import dev.huskuraft.universal.api.text.Text;
import dev.huskuraft.universal.vanilla.core.MinecraftItemStack;
import dev.huskuraft.universal.vanilla.input.MinecraftKeyBinding;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
//import net.minecraft.client.searchtree.PlainTextSearchTree;
//import net.minecraft.client.searchtree.SearchRegistry;
//import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTabs;

@AutoService(ClientContentFactory.class)
public class MinecraftClientContentFactory extends MinecraftContentFactory implements ClientContentFactory {

    @Override
    public SearchTree<ItemStack> searchItemStack(SearchBy searchBy) {
        var minecraftPlayer = Minecraft.getInstance().player;
        var minecraftSearchTrees = Minecraft.getInstance().getConnection().searchTrees();
        var registryAccess = minecraftPlayer.clientLevel.registryAccess();
        // Since 1.21 rebuilding the tabs no longer fills the search trees; the creative screen does,
        // and only when its rebuild returns true. Taking that rebuild without filling them left the
        // item pickers empty (effortless #211), so fill them here exactly as the screen would.
        if (CreativeModeTabs.tryRebuildTabContents(minecraftPlayer.connection.enabledFeatures(), true, registryAccess)) {
            var itemStacks = List.copyOf(CreativeModeTabs.searchTab().getDisplayItems());
            minecraftSearchTrees.updateCreativeTooltips(registryAccess, itemStacks);
            minecraftSearchTrees.updateCreativeTags(itemStacks);
        }
        var minecraftSearchTree = switch (searchBy) {
            case NAME -> minecraftSearchTrees.creativeNameSearch();
            case TAG -> minecraftSearchTrees.creativeTagSearch();
        };

        return query -> minecraftSearchTree.search(query).stream().map(itemStack -> new MinecraftItemStack(itemStack)).collect(Collectors.toList());
    }

    @Override
    public <T> SearchTree<T> search(List<T> list, Function<T, Stream<Text>> keyExtractor) {
        return null;
    }

    @Override
    public KeyBinding newKeyBinding(String name, String category, int code) {
        return new MinecraftKeyBinding(new KeyMapping(name, code, category));
    }

}
