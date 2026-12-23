package dev.eteck.hytale.benchrange;

import com.hypixel.hytale.protocol.DebugShape;
import com.hypixel.hytale.protocol.packets.player.DisplayDebug;
import com.hypixel.hytale.server.core.modules.debug.DebugUtils;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import org.joml.Matrix4d;
import org.joml.Vector3d;
import org.joml.Vector3f;

final class RangePreview {

    private static final Vector3f COLOR = new Vector3f(0.55f, 0.3f, 1f);
    private static final float FILL_OPACITY = 0.12f;
    private static final float EDGE_OPACITY = 0.9f;
    private static final double EDGE_WIDTH = 0.12;

    private RangePreview() {
    }

    static void show(PlayerRef player, BenchTarget.Bounds bounds, float seconds) {
        Vector3d min = new Vector3d(bounds.min());
        Vector3d size = new Vector3d(bounds.max()).add(1, 1, 1).sub(min);
        Vector3d center = new Vector3d(size).div(2).add(min);

        drawBox(player, center, size, FILL_OPACITY, seconds);
        for (int axis = 0; axis < 3; axis++) {
            int second = (axis + 1) % 3;
            int third = (axis + 2) % 3;
            Vector3d edgeSize = new Vector3d(EDGE_WIDTH).setComponent(axis, size.get(axis) + EDGE_WIDTH);
            for (int corner = 0; corner < 4; corner++) {
                Vector3d edgeCenter = new Vector3d(center)
                    .setComponent(second, min.get(second) + (corner & 1) * size.get(second))
                    .setComponent(third, min.get(third) + (corner >> 1) * size.get(third));
                drawBox(player, edgeCenter, edgeSize, EDGE_OPACITY, seconds);
            }
        }
    }

    private static void drawBox(PlayerRef player, Vector3d center, Vector3d size, float opacity, float seconds) {
        float[] matrix = new Matrix4d().translate(center).scale(size).get(new float[16]);
        player.getPacketHandler().write(new DisplayDebug(
            DebugShape.Cube, matrix, COLOR, seconds, (byte) DebugUtils.FLAG_NO_WIREFRAME, null, opacity, null));
    }
}
