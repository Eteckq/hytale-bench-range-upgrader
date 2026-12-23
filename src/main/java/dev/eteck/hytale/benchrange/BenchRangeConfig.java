package dev.eteck.hytale.benchrange;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;
import com.hypixel.hytale.server.core.inventory.MaterialQuantity;
import java.util.Arrays;
import java.util.List;

public class BenchRangeConfig {

    public static final BuilderCodec<BenchRangeConfig> CODEC =
        BuilderCodec.builder(BenchRangeConfig.class, BenchRangeConfig::new)
            .append(new KeyedCodec<>("BaseHorizontalRange", Codec.INTEGER),
                (config, value) -> config.baseHorizontalRange = value, config -> config.baseHorizontalRange).add()
            .append(new KeyedCodec<>("BaseVerticalRange", Codec.INTEGER),
                (config, value) -> config.baseVerticalRange = value, config -> config.baseVerticalRange).add()
            .append(new KeyedCodec<>("BlocksPerLevel", Codec.INTEGER),
                (config, value) -> config.blocksPerLevel = value, config -> config.blocksPerLevel).add()
            .append(new KeyedCodec<>("PreviewSeconds", Codec.INTEGER),
                (config, value) -> config.previewSeconds = value, config -> config.previewSeconds).add()
            .append(new KeyedCodec<>("Levels", new ArrayCodec<>(Level.CODEC, Level[]::new)),
                (config, value) -> config.levels = value, config -> config.levels).add()
            .build();

    private int baseHorizontalRange = 12;
    private int baseVerticalRange = 4;
    private int blocksPerLevel = 5;
    private int previewSeconds = 10;
    private Level[] levels = {
        new Level(new Cost("Ingredient_Voidheart", 1), new Cost("Ingredient_Crystal_Void", 5)),
        new Level(new Cost("Ingredient_Voidheart", 2), new Cost("Ingredient_Crystal_Void", 10)),
        new Level(new Cost("Ingredient_Voidheart", 3), new Cost("Ingredient_Crystal_Void", 15)),
    };

    public int getHorizontalRange(int level) {
        return Math.max(0, baseHorizontalRange + level * blocksPerLevel);
    }

    public int getVerticalRange(int level) {
        return Math.max(0, baseVerticalRange + level * blocksPerLevel);
    }

    public int getPreviewSeconds() {
        return Math.max(1, previewSeconds);
    }

    public int getMaxLevel() {
        return levels.length;
    }

    public List<MaterialQuantity> getUpgradeCost(int level) {
        return Arrays.stream(levels[level].material)
            .filter(cost -> cost.quantity > 0)
            .map(cost -> new MaterialQuantity(cost.itemId, null, null, cost.quantity, null))
            .toList();
    }

    public static class Level {
        public static final BuilderCodec<Level> CODEC = BuilderCodec.builder(Level.class, Level::new)
            .append(new KeyedCodec<>("Material", new ArrayCodec<>(Cost.CODEC, Cost[]::new)),
                (level, value) -> level.material = value, level -> level.material).add()
            .build();

        private Cost[] material;

        public Level(Cost... material) {
            this.material = material;
        }
    }

    public static class Cost {
        public static final BuilderCodec<Cost> CODEC = BuilderCodec.builder(Cost.class, Cost::new)
            .append(new KeyedCodec<>("ItemId", Codec.STRING),
                (cost, value) -> cost.itemId = value, cost -> cost.itemId).add()
            .append(new KeyedCodec<>("Quantity", Codec.INTEGER),
                (cost, value) -> cost.quantity = value, cost -> cost.quantity).add()
            .build();

        private String itemId;
        private int quantity;

        public Cost() {
            this("Ingredient_Voidheart", 1);
        }

        public Cost(String itemId, int quantity) {
            this.itemId = itemId;
            this.quantity = quantity;
        }
    }
}
