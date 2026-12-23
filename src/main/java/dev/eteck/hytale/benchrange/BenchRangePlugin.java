package dev.eteck.hytale.benchrange;

import com.hypixel.hytale.builtin.crafting.component.BenchBlock;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.Page;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.Config;
import java.util.UUID;
import org.joml.Vector3i;

public class BenchRangePlugin extends JavaPlugin {

    private static BenchRangePlugin instance;

    private final Config<BenchRangeConfig> config = withConfig("BenchRange", BenchRangeConfig.CODEC);
    private ComponentType<ChunkStore, BenchRangeComponent> componentType;

    public BenchRangePlugin(JavaPluginInit init) {
        super(init);
        instance = this;
    }

    public static BenchRangePlugin get() {
        return instance;
    }

    public BenchRangeConfig getConfig() {
        return config.get();
    }

    public ComponentType<ChunkStore, BenchRangeComponent> getComponentType() {
        return componentType;
    }

    @Override
    protected void setup() {
        componentType = getChunkStoreRegistry()
            .registerComponent(BenchRangeComponent.class, "BenchRange", BenchRangeComponent.CODEC);
        ChestLockIndexSystem chestLockIndex = new ChestLockIndexSystem(getChunkStoreRegistry()
            .registerComponent(ChestLockComponent.class, "BenchChestLock", ChestLockComponent.CODEC));
        getChunkStoreRegistry().registerSystem(chestLockIndex);
        getEntityStoreRegistry().registerSystem(new ChestLockToggleSystem(chestLockIndex));
        config.save();
        BenchBlock.setOpenGate(this::onBenchOpen);
    }

    @Override
    protected void shutdown() {
        BenchBlock.setOpenGate((player, commands, bench, pos) -> true);
    }

    private boolean onBenchOpen(Ref<EntityStore> ref, CommandBuffer<EntityStore> commands,
                                Ref<ChunkStore> benchRef, Vector3i pos) {
        Player player = commands.getComponent(ref, Player.getComponentType());
        PlayerRef playerRef = commands.getComponent(ref, PlayerRef.getComponentType());
        if (player == null || playerRef == null) {
            return true;
        }
        BenchTarget target = BenchTarget.resolve(commands.getExternalData().getWorld(), benchRef, pos);
        if (target == null) {
            return true;
        }

        Store<EntityStore> store = ref.getStore();
        MovementStatesComponent movement = commands.getComponent(ref, MovementStatesComponent.getComponentType());
        if (movement != null && movement.getMovementStates().crouching) {
            player.getPageManager().openCustomPage(ref, store, new BenchRangePage(playerRef, target));
            return false;
        }
        RangedCraftingWindow window = new RangedCraftingWindow(target);
        UUID playerId = playerRef.getUuid();
        if (target.bench().getWindows().putIfAbsent(playerId, window) == null) {
            window.registerCloseEvent(event -> target.bench().getWindows().remove(playerId, window));
        }
        player.getPageManager().setPageWithWindows(ref, store, Page.Bench, true, window);
        return false;
    }
}
