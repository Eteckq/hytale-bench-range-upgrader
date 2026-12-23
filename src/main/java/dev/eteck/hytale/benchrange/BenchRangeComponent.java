package dev.eteck.hytale.benchrange;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;

public class BenchRangeComponent implements Component<ChunkStore> {

    public static final BuilderCodec<BenchRangeComponent> CODEC =
        BuilderCodec.builder(BenchRangeComponent.class, BenchRangeComponent::new)
            .append(new KeyedCodec<>("Level", Codec.INTEGER),
                (component, value) -> component.level = value, component -> component.level).add()
            .build();

    private int level;

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    @Override
    public BenchRangeComponent clone() {
        BenchRangeComponent copy = new BenchRangeComponent();
        copy.level = level;
        return copy;
    }
}
