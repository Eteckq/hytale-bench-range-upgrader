package dev.eteck.hytale.benchrange;

import com.hypixel.hytale.builtin.crafting.component.BenchBlock;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.shape.Box;
import com.hypixel.hytale.math.util.ChunkUtil;
import com.hypixel.hytale.protocol.BenchType;
import com.hypixel.hytale.server.core.asset.type.blockhitbox.BlockBoundingBoxes;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.modules.block.BlockModule;
import com.hypixel.hytale.server.core.modules.block.components.ItemContainerBlock;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.chunk.section.BlockSection;
import com.hypixel.hytale.server.core.universe.world.chunk.section.ChunkSection;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import java.util.ArrayList;
import java.util.List;
import org.joml.Vector3d;
import org.joml.Vector3i;

public record BenchTarget(
    World world, Ref<ChunkStore> ref, BenchBlock bench, Vector3i pos, BlockType blockType, int rotation) {

    public record Bounds(Vector3i min, Vector3i max) {
        boolean contains(int x, int y, int z) {
            return x >= min.x && x <= max.x && y >= min.y && y <= max.y && z >= min.z && z <= max.z;
        }
    }

    public static BenchTarget resolve(World world, Ref<ChunkStore> ref, Vector3i pos) {
        if (!ref.isValid() || !ref.equals(BlockModule.getBlockEntity(world, pos.x, pos.y, pos.z))) {
            return null;
        }
        Store<ChunkStore> store = ref.getStore();
        BenchBlock bench = store.getComponent(ref, BenchBlock.getComponentType());
        BlockModule.BlockStateInfo info = store.getComponent(ref, BlockModule.BlockStateInfo.getComponentType());
        if (bench == null || info == null || !info.getSectionRef().isValid()) {
            return null;
        }
        BlockSection section = store.getComponent(info.getSectionRef(), BlockSection.getComponentType());
        if (section == null) {
            return null;
        }
        BlockType blockType = BlockType.getAssetMap().getAsset(section.get(pos.x, pos.y, pos.z));
        if (blockType == null || blockType.getBench() == null
            || blockType.getBench().getType() != BenchType.Crafting) {
            return null;
        }
        int rotation = section.getRotationIndex(pos.x, pos.y, pos.z);
        return new BenchTarget(world, ref, bench, new Vector3i(pos), blockType, rotation);
    }

    public int level() {
        BenchRangePlugin plugin = BenchRangePlugin.get();
        BenchRangeComponent component = ref.getStore().getComponent(ref, plugin.getComponentType());
        return component == null ? 0 : Math.clamp(component.getLevel(), 0, plugin.getConfig().getMaxLevel());
    }

    public void setLevel(int level) {
        Store<ChunkStore> store = ref.getStore();
        store.ensureAndGetComponent(ref, BenchRangePlugin.get().getComponentType()).setLevel(level);
        store.getComponent(ref, BlockModule.BlockStateInfo.getComponentType()).markNeedsSaving();
    }

    public int horizontalRange(int level) {
        return BenchRangePlugin.get().getConfig().getHorizontalRange(level);
    }

    public int verticalRange(int level) {
        return BenchRangePlugin.get().getConfig().getVerticalRange(level);
    }

    public Bounds bounds() {
        int level = level();
        int h = horizontalRange(level);
        int v = verticalRange(level);
        Box box = hitbox();
        return new Bounds(
            new Vector3i(
                pos.x + (int) Math.floor(box.min.x) - h,
                pos.y + (int) Math.floor(box.min.y) - v,
                pos.z + (int) Math.floor(box.min.z) - h),
            new Vector3i(
                pos.x + (int) Math.ceil(box.max.x) - 1 + h,
                pos.y + (int) Math.ceil(box.max.y) - 1 + v,
                pos.z + (int) Math.ceil(box.max.z) - 1 + h));
    }

    public List<ItemContainer> findContainers() {
        Store<ChunkStore> store = world.getChunkStore().getStore();
        int limit = world.getGameplayConfig().getCraftingConfig().getBenchMaterialChestLimit();
        int level = level();
        Box box = hitbox();
        double margin = Math.max(box.width(), Math.max(box.depth(), box.height()));
        double h = horizontalRange(level) + margin;
        double v = verticalRange(level) + margin;

        List<Ref<ChunkStore>> candidates = new ArrayList<>();
        store.getResource(BlockModule.get().getItemContainerSpatialResourceType())
            .getSpatialStructure()
            .ordered3DAxis(new Vector3d(pos.x, pos.y, pos.z), h, v, h, candidates);

        Bounds bounds = bounds();
        List<ItemContainer> containers = new ArrayList<>();
        for (Ref<ChunkStore> candidate : candidates) {
            if (containers.size() >= limit) {
                break;
            }
            if (!candidate.isValid()) {
                continue;
            }
            ItemContainerBlock chest = store.getComponent(candidate, ItemContainerBlock.getComponentType());
            BlockModule.BlockStateInfo info =
                store.getComponent(candidate, BlockModule.BlockStateInfo.getComponentType());
            if (chest == null || chest.getItemContainer() == null || info == null || !info.getSectionRef().isValid()) {
                continue;
            }
            ChunkSection section = store.getComponent(info.getSectionRef(), ChunkSection.getComponentType());
            if (section == null) {
                continue;
            }
            int index = info.getIndex();
            int x = ChunkUtil.worldCoordFromLocalCoord(section.getX(), ChunkUtil.xFromIndex(index));
            int y = ChunkUtil.worldCoordFromLocalCoord(section.getY(), ChunkUtil.yFromIndex(index));
            int z = ChunkUtil.worldCoordFromLocalCoord(section.getZ(), ChunkUtil.zFromIndex(index));
            if (bounds.contains(x, y, z)) {
                containers.add(chest.getItemContainer());
            }
        }
        return containers;
    }

    private Box hitbox() {
        return BlockBoundingBoxes.getAssetMap().getAsset(blockType.getHitboxTypeIndex()).get(rotation).getBoundingBox();
    }
}
