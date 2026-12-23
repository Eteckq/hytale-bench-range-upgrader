package dev.eteck.hytale.benchrange;

import com.hypixel.hytale.builtin.crafting.window.BenchWindow;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.dependency.Dependency;
import com.hypixel.hytale.component.dependency.Order;
import com.hypixel.hytale.component.dependency.SystemDependency;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.windows.Window;
import com.hypixel.hytale.server.core.modules.block.BlockModule;
import com.hypixel.hytale.server.core.modules.block.components.ItemContainerBlock;
import com.hypixel.hytale.server.core.modules.block.system.ItemContainerBlockSpatialSystem;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps locked chests out of the index that every bench, including the vanilla ones, uses to find nearby chests.
 * Running first, it consumes the rebuild request, so the vanilla system does not add the locked chests back.
 */
public class ChestLockIndexSystem extends ItemContainerBlockSpatialSystem {

    private final ComponentType<ChunkStore, ChestLockComponent> lockType;
    private final Set<Store<ChunkStore>> changedStores = ConcurrentHashMap.newKeySet();

    public ChestLockIndexSystem(ComponentType<ChunkStore, ChestLockComponent> lockType) {
        super(BlockModule.get().getItemContainerSpatialResourceType());
        this.lockType = lockType;
    }

    /** Returns whether the chest is now locked. */
    public boolean toggle(Ref<ChunkStore> chest) {
        Store<ChunkStore> store = chest.getStore();
        boolean locked = !store.removeComponentIfExists(chest, lockType);
        if (locked) {
            store.ensureAndGetComponent(chest, lockType);
        }
        store.getComponent(chest, BlockModule.BlockStateInfo.getComponentType()).markNeedsSaving();
        store.getResource(BlockModule.BlockStateInfoNeedRebuild.getResourceType()).markAsNeedRebuild();
        changedStores.add(store);
        return locked;
    }

    @Override
    public void tick(float deltaTime, int systemIndex, Store<ChunkStore> store) {
        boolean changed = changedStores.remove(store);
        super.tick(deltaTime, systemIndex, store);
        if (changed) {
            refreshOpenBenches(store);
        }
    }

    private static void refreshOpenBenches(Store<ChunkStore> store) {
        World world = store.getExternalData().getWorld();
        Store<EntityStore> entities = world.getEntityStore().getStore();
        for (PlayerRef playerRef : world.getPlayerRefs()) {
            Ref<EntityStore> ref = playerRef.getReference();
            Player player = ref == null || !ref.isValid() ? null : entities.getComponent(ref, Player.getComponentType());
            if (player == null) {
                continue;
            }
            for (Window window : player.getWindowManager().getWindows()) {
                if (window instanceof BenchWindow bench) {
                    bench.invalidateExtraResources();
                }
            }
        }
    }

    @Override
    public Query<ChunkStore> getQuery() {
        return Query.and(ItemContainerBlock.getComponentType(), Query.not(lockType));
    }

    @Override
    public Set<Dependency<ChunkStore>> getDependencies() {
        return Set.of(new SystemDependency<>(Order.BEFORE, ItemContainerBlockSpatialSystem.class));
    }
}
