package dev.eteck.hytale.benchrange;

import com.hypixel.hytale.builtin.crafting.CraftingPlugin;
import com.hypixel.hytale.builtin.crafting.window.SimpleCraftingWindow;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.ItemQuantity;
import com.hypixel.hytale.server.core.entity.entities.player.windows.MaterialExtraResourcesSection;
import com.hypixel.hytale.server.core.inventory.container.CombinedItemContainer;
import com.hypixel.hytale.server.core.inventory.container.DelegateItemContainer;
import com.hypixel.hytale.server.core.inventory.container.EmptyItemContainer;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.inventory.container.filter.FilterType;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class RangedCraftingWindow extends SimpleCraftingWindow {

    private final BenchTarget target;

    public RangedCraftingWindow(BenchTarget target) {
        super(target.world().getChunkStore(), target.pos().x, target.pos().y, target.pos().z,
            target.rotation(), target.blockType(), target.bench());
        this.target = target;
    }

    @Override
    protected boolean onOpen0(Ref<EntityStore> ref, Store<EntityStore> store) {
        boolean opened = super.onOpen0(ref, store);
        feed(super.getExtraResourcesSection());
        return opened;
    }

    @Override
    public MaterialExtraResourcesSection getExtraResourcesSection() {
        boolean outdated = !isValid();
        MaterialExtraResourcesSection section = super.getExtraResourcesSection();
        if (outdated) {
            feed(section);
        }
        return section;
    }

    private void feed(MaterialExtraResourcesSection section) {
        if (!target.ref().isValid()) {
            return;
        }
        List<ItemContainer> chests = target.findContainers();
        Map<String, ItemQuantity> materials = new LinkedHashMap<>();
        for (ItemContainer chest : chests) {
            chest.forEach((slot, stack) -> {
                if (CraftingPlugin.isValidUpgradeMaterialForBench(bench, getBenchTierLevel(), stack)
                    || CraftingPlugin.isValidCraftingMaterialForBench(bench, stack)) {
                    materials.computeIfAbsent(stack.getItemId(), id -> new ItemQuantity(id, 0)).quantity +=
                        stack.getQuantity();
                }
            });
        }
        section.setItemContainer(outputOnly(chests));
        section.setExtraMaterials(materials.values().toArray(new ItemQuantity[0]));
        section.setValid(true);

        int level = target.level();
        windowData.addProperty("nearbyChestCount", chests.size());
        windowData.addProperty("chestHorizontalRadius", target.horizontalRange(level));
        windowData.addProperty("chestVerticalRadius", target.verticalRange(level));
    }

    static ItemContainer outputOnly(List<ItemContainer> chests) {
        if (chests.isEmpty()) {
            return EmptyItemContainer.INSTANCE;
        }
        return new CombinedItemContainer(chests.stream().map(chest -> {
            DelegateItemContainer<ItemContainer> delegate = new DelegateItemContainer<>(chest);
            delegate.setGlobalFilter(FilterType.ALLOW_OUTPUT_ONLY);
            return delegate;
        }).toArray(ItemContainer[]::new));
    }
}
