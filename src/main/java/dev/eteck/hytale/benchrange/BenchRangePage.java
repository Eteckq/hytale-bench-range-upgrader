package dev.eteck.hytale.benchrange;

import com.hypixel.hytale.builtin.crafting.window.BenchWindow;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.GameMode;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.MaterialQuantity;
import com.hypixel.hytale.server.core.inventory.container.CombinedItemContainer;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.inventory.transaction.ListTransaction;
import com.hypixel.hytale.server.core.inventory.transaction.MaterialSlotTransaction;
import com.hypixel.hytale.server.core.inventory.transaction.MaterialTransaction;
import com.hypixel.hytale.server.core.ui.Value;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class BenchRangePage extends InteractiveCustomUIPage<BenchRangePage.PageData> {

    private static final String UPGRADE = "Upgrade";
    private static final String PREVIEW = "Preview";
    private static final Value<String> ENOUGH_COLOR =
        Value.ref("Pages/AugmentUpgradePage.ui", "SatisfiedQuantityColor");
    private static final Value<String> MISSING_COLOR =
        Value.ref("Pages/AugmentUpgradePage.ui", "UnsatisfiedQuantityColor");

    private final BenchTarget target;

    public BenchRangePage(PlayerRef playerRef, BenchTarget target) {
        super(playerRef, CustomPageLifetime.CanDismissOrCloseThroughInteraction, PageData.CODEC);
        this.target = target;
    }

    @Override
    public void build(Ref<EntityStore> ref, UICommandBuilder ui, UIEventBuilder events, Store<EntityStore> store) {
        ui.append("Pages/BenchRangePage.ui");
        ui.set("#UpgradeButton.Text", text("upgrade"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#PreviewButton", EventData.of("Action", PREVIEW));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#UpgradeButton", EventData.of("Action", UPGRADE));
        if (!target.ref().isValid()) {
            ui.set("#UpgradeButton.Disabled", true);
            return;
        }

        int level = target.level();
        int maxLevel = config().getMaxLevel();
        if (target.blockType().getItem() != null) {
            ui.set("#Title.Text", target.blockType().getItem().getTranslationMessage());
        }
        ui.set("#State.Text", text("level").param("level", level).param("max", maxLevel));
        ui.set("#Current.Text", rangeText("current", level));

        if (level >= maxLevel) {
            ui.set("#Next.Text", text("maxed"));
            ui.set("#CostRow.Visible", false);
            ui.set("#UpgradeButton.Disabled", true);
            return;
        }
        ui.set("#Next.Text", rangeText("next", level + 1));

        List<MaterialQuantity> cost = config().getUpgradeCost(level);
        ItemContainer materials = availableMaterials(ref, store);
        for (int i = 0; i < cost.size(); i++) {
            MaterialQuantity material = cost.get(i);
            int owned = materials.countRemovableMaterial(material, true);
            boolean enough = owned >= material.getQuantity();
            String slot = "#CostList[" + i + "]";
            ui.append("#CostList", "Pages/AugmentCostSlot.ui");
            ui.set(slot + " #Item.ItemId", material.getItemId());
            ui.set(slot + " #Quantity.Text", Message.translation("server.customUI.augmentable.costCount")
                .param("have", owned).param("need", material.getQuantity()));
            ui.set(slot + " #Quantity.Style.TextColor", enough ? ENOUGH_COLOR : MISSING_COLOR);
            ui.set(slot + " #SlotValid.Visible", enough);
            ui.set(slot + " #SlotInvalid.Visible", !enough);
        }
        ui.set("#UpgradeButton.Disabled", !isCreative(ref, store) && !materials.canRemoveMaterials(cost));
    }

    @Override
    public void handleDataEvent(Ref<EntityStore> ref, Store<EntityStore> store, PageData data) {
        if (!target.ref().isValid()) {
            close();
            return;
        }
        if (PREVIEW.equals(data.action)) {
            RangePreview.show(playerRef, target.bounds(), config().getPreviewSeconds());
            close();
        } else if (UPGRADE.equals(data.action)) {
            upgrade(ref, store);
            rebuild();
        }
    }

    private void upgrade(Ref<EntityStore> ref, Store<EntityStore> store) {
        int level = target.level();
        if (level >= config().getMaxLevel()) {
            return;
        }
        if (!isCreative(ref, store)) {
            List<MaterialQuantity> cost = config().getUpgradeCost(level);
            ListTransaction<MaterialTransaction> payment = availableMaterials(ref, store).removeMaterials(cost);
            if (!payment.succeeded()) {
                return;
            }
            List<ItemStack> paid = payment.getList().stream()
                .flatMap(material -> material.getList().stream())
                .map(MaterialSlotTransaction::getOutput)
                .filter(stack -> !ItemStack.isEmpty(stack))
                .collect(Collectors.toCollection(ArrayList::new));
            target.bench().addUpgradeItems(paid);
        }
        target.setLevel(level + 1);
        target.bench().getWindows().values().forEach(BenchWindow::invalidateExtraResources);
    }

    private ItemContainer availableMaterials(Ref<EntityStore> ref, Store<EntityStore> store) {
        return new CombinedItemContainer(
            InventoryComponent.getCombined(store, ref, InventoryComponent.BACKPACK_STORAGE_HOTBAR),
            RangedCraftingWindow.outputOnly(target.findContainers()));
    }

    private Message rangeText(String key, int level) {
        return text(key)
            .param("horizontal", target.horizontalRange(level))
            .param("vertical", target.verticalRange(level));
    }

    private static Message text(String key) {
        return Message.translation("benchrange." + key);
    }

    private static BenchRangeConfig config() {
        return BenchRangePlugin.get().getConfig();
    }

    private static boolean isCreative(Ref<EntityStore> ref, Store<EntityStore> store) {
        Player player = store.getComponent(ref, Player.getComponentType());
        return player != null && player.getGameMode() == GameMode.Creative;
    }

    public static class PageData {
        public static final BuilderCodec<PageData> CODEC = BuilderCodec.builder(PageData.class, PageData::new)
            .append(new KeyedCodec<>("Action", Codec.STRING),
                (data, value) -> data.action = value, data -> data.action).add()
            .build();

        private String action;
    }
}
