package dev.eteck.hytale.benchrange;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.protocol.packets.interface_.NotificationStyle;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.server.core.event.events.ecs.UseBlockEvent;
import com.hypixel.hytale.server.core.modules.block.BlockModule;
import com.hypixel.hytale.server.core.modules.block.components.ItemContainerBlock;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkGrid;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.NotificationUtil;
import org.joml.Vector3i;

/** Crouch + interact with a chest locks or unlocks it instead of opening it. */
public class ChestLockToggleSystem extends EntityEventSystem<EntityStore, UseBlockEvent.Pre> {

    private final ChestLockIndexSystem index;

    public ChestLockToggleSystem(ChestLockIndexSystem index) {
        super(UseBlockEvent.Pre.class);
        this.index = index;
    }

    @Override
    public void handle(int entity, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store,
                       CommandBuffer<EntityStore> commands, UseBlockEvent.Pre event) {
        if (event.getInteractionType() != InteractionType.Use
            || !chunk.getComponent(entity, MovementStatesComponent.getComponentType()).getMovementStates().crouching) {
            return;
        }
        Ref<ChunkStore> chest = findChest(event.getChunkGrid(), event.getTargetBlock());
        if (chest == null) {
            return;
        }
        event.setCancelled(true);
        boolean locked = index.toggle(chest);
        NotificationUtil.sendNotification(
            chunk.getComponent(entity, PlayerRef.getComponentType()).getPacketHandler(),
            Message.translation(locked ? "benchrange.chestLocked" : "benchrange.chestUnlocked"),
            locked ? NotificationStyle.Success : NotificationStyle.Default);
    }

    private static Ref<ChunkStore> findChest(ChunkGrid grid, Vector3i pos) {
        Ref<ChunkStore> section = grid.getChunkSectionReferenceAtBlock(pos.x, pos.y, pos.z);
        if (section == null || !section.isValid()) {
            return null;
        }
        Store<ChunkStore> store = grid.getStore();
        Ref<ChunkStore> block = BlockModule.getBlockEntity(store, section, pos.x, pos.y, pos.z);
        return block != null && store.getComponent(block, ItemContainerBlock.getComponentType()) != null
            ? block : null;
    }

    @Override
    public Query<EntityStore> getQuery() {
        return Query.and(PlayerRef.getComponentType(), MovementStatesComponent.getComponentType());
    }
}
