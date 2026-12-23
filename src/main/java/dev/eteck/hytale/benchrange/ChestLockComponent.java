package dev.eteck.hytale.benchrange;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;

/** Marks a chest that benches must not take items from. */
public class ChestLockComponent implements Component<ChunkStore> {

    public static final BuilderCodec<ChestLockComponent> CODEC =
        BuilderCodec.builder(ChestLockComponent.class, ChestLockComponent::new).build();

    @Override
    public ChestLockComponent clone() {
        return new ChestLockComponent();
    }
}
