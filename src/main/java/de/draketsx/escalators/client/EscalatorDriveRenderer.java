package de.draketsx.escalators.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.draketsx.escalators.CreateEscalators;
import de.draketsx.escalators.content.EscalatorDriveBlockEntity;
import de.draketsx.escalators.content.EscalatorPath;
import de.draketsx.escalators.content.EscalatorSegmentBlock;
import de.draketsx.escalators.content.Rails;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Zeichnet die laufenden Stufen/Lamellen der ganzen Strecke aus einem einzigen Renderer.
 * Rein clientseitig: der Server schickt nur die Drehzahl (macht Create ohnehin).
 */
public class EscalatorDriveRenderer implements BlockEntityRenderer<EscalatorDriveBlockEntity> {
    private static final ResourceLocation STEP = CreateEscalators.id("block/step");
    private static final ResourceLocation SLAT = CreateEscalators.id("block/slat");
    private static final ResourceLocation RISER = CreateEscalators.id("block/step_riser");
    private static final float PITCH = 0.25f;
    private static final float EPS = 0.002f;

    public EscalatorDriveRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(EscalatorDriveBlockEntity be, float partialTicks, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
        Level level = be.getLevel();
        if (level == null) return;
        // In Ponder-Szenen aendern sich die Bloecke ohne normalen Tick-Rhythmus -> dort jedes Bild neu pruefen
        if (level != Minecraft.getInstance().level)
            be.refreshPath();
        EscalatorPath path = be.getPath();
        if (path.isEmpty()) return;

        var atlas = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS);
        TextureAtlasSprite step = atlas.apply(STEP), slat = atlas.apply(SLAT), riser = atlas.apply(RISER);
        VertexConsumer vc = buffers.getBuffer(RenderType.cutout());

        double v = be.getEffectiveSpeed();
        // Hauptwelt: aufsummierter Weg (sanftes An-/Abfahren im Automatik-Modus); Ponder: aus der Animationszeit
        double travelled = level == Minecraft.getInstance().level
                ? be.getRenderTravel(partialTicks)
                : net.createmod.catnip.animation.AnimationTickHolder.getRenderTime(level) * v;
        float base = (float) (((travelled % PITCH) + PITCH) % PITCH); // 0..PITCH

        BlockPos origin = be.getBlockPos();
        Direction frame = path.direction;
        for (EscalatorPath.Segment seg : path.segments) {
            BlockState state = level.getBlockState(seg.pos());
            if (!(state.getBlock() instanceof EscalatorSegmentBlock) || !seg.moving()) continue;
            Rails rails = state.getValue(EscalatorSegmentBlock.RAILS);
            Direction facing = state.getValue(EscalatorSegmentBlock.FACING);
            int segLight = LevelRenderer.getLightColor(level, seg.pos());

            // Balustraden sind relativ zur Blockausrichtung, gezeichnet wird in Laufrichtung
            boolean leftRail = rails.left, rightRail = rails.right;
            if (facing == frame.getOpposite()) { boolean t = leftRail; leftRail = rightRail; rightRail = t; }
            else if (facing != frame) { leftRail = true; rightRail = true; }
            float xMin = rightRail ? 2 / 16f : 0, xMax = leftRail ? 14 / 16f : 1;

            float in = (float) seg.inH(), slope = (float) seg.slope();

            ps.pushPose();
            ps.translate(seg.pos().getX() - origin.getX(), seg.pos().getY() - origin.getY(), seg.pos().getZ() - origin.getZ());
            ps.translate(0.5, 0, 0.5);
            ps.mulPose(Axis.YP.rotationDegrees(angle(frame)));
            ps.translate(-0.5, 0, -0.5);
            Matrix4f pose = ps.last().pose();
            Matrix3f normal = ps.last().normal();

            for (int k = -1; k < 4; k++) {
                float t = base + k * PITCH;
                if (!seg.steps()) {
                    // Lamellen: Laufband (eben) oder Rampe (geneigt)
                    float z0 = Math.max(0, t), z1 = Math.min(1, t + PITCH - 1 / 16f);
                    if (z1 <= z0) continue;
                    float v0 = (z0 - t) / PITCH * 16, v1 = (z1 - t) / PITCH * 16;
                    slope(vc, pose, normal, slat, xMin, xMax, in + slope * z0 + EPS, in + slope * z1 + EPS, z0, z1, v0, v1, segLight);
                } else {
                    float z0 = Math.max(0, t), z1 = Math.min(1, t + PITCH);
                    if (z1 <= z0) continue;
                    float v0 = (z0 - t) / PITCH * 16, v1 = (z1 - t) / PITCH * 16;
                    if (slope >= 0) {
                        // aufwaerts: Stufenoberkante am vorderen Ende, Setzstufe zeigt nach hinten (-Z)
                        float top = in + slope * (t + PITCH) + EPS;
                        up(vc, pose, normal, step, xMin, xMax, top, z0, z1, v0, v1, segLight);
                        if (t >= 0)
                            north(vc, pose, normal, riser, xMin, xMax, Math.max(0, in + slope * t), top, t + EPS * 0.5f, segLight);
                    } else {
                        // abwaerts: Stufenoberkante am hinteren Ende, Setzstufe zeigt nach vorn (+Z)
                        float top = in + slope * t + EPS;
                        up(vc, pose, normal, step, xMin, xMax, top, z0, z1, v0, v1, segLight);
                        float zr = t + PITCH;
                        if (zr <= 1)
                            south(vc, pose, normal, riser, xMin, xMax, in + slope * zr, top, zr - EPS * 0.5f, segLight);
                    }
                }
            }
            ps.popPose();
        }
    }

    private static float angle(Direction d) {
        return switch (d) {
            case EAST -> 90;
            case NORTH -> 180;
            case WEST -> -90;
            default -> 0;
        };
    }

    private static void up(VertexConsumer vc, Matrix4f pose, Matrix3f n, TextureAtlasSprite s,
                           float x0, float x1, float y, float z0, float z1, float v0, float v1, int light) {
        float u0 = s.getU(x0 * 16), u1 = s.getU(x1 * 16);
        float tv0 = s.getV(v0), tv1 = s.getV(v1);
        vertex(vc, pose, n, x0, y, z0, u0, tv0, light, 0, 1, 0);
        vertex(vc, pose, n, x0, y, z1, u0, tv1, light, 0, 1, 0);
        vertex(vc, pose, n, x1, y, z1, u1, tv1, light, 0, 1, 0);
        vertex(vc, pose, n, x1, y, z0, u1, tv0, light, 0, 1, 0);
    }

    /** Geneigte Flaeche (bei slope 0 eben). */
    private static void slope(VertexConsumer vc, Matrix4f pose, Matrix3f n, TextureAtlasSprite s,
                              float x0, float x1, float y0, float y1, float z0, float z1, float v0, float v1, int light) {
        float u0 = s.getU(x0 * 16), u1 = s.getU(x1 * 16);
        float tv0 = s.getV(v0), tv1 = s.getV(v1);
        vertex(vc, pose, n, x0, y0, z0, u0, tv0, light, 0, 1, 0);
        vertex(vc, pose, n, x0, y1, z1, u0, tv1, light, 0, 1, 0);
        vertex(vc, pose, n, x1, y1, z1, u1, tv1, light, 0, 1, 0);
        vertex(vc, pose, n, x1, y0, z0, u1, tv0, light, 0, 1, 0);
    }

    private static void south(VertexConsumer vc, Matrix4f pose, Matrix3f n, TextureAtlasSprite s,
                              float x0, float x1, float y0, float y1, float z, int light) {
        float u0 = s.getU(x0 * 16), u1 = s.getU(x1 * 16);
        float v0 = s.getV(0), v1 = s.getV(Math.min(16, (y1 - y0) / PITCH * 16));
        vertex(vc, pose, n, x0, y1, z, u0, v0, light, 0, 0, 1);
        vertex(vc, pose, n, x0, y0, z, u0, v1, light, 0, 0, 1);
        vertex(vc, pose, n, x1, y0, z, u1, v1, light, 0, 0, 1);
        vertex(vc, pose, n, x1, y1, z, u1, v0, light, 0, 0, 1);
    }

    private static void north(VertexConsumer vc, Matrix4f pose, Matrix3f n, TextureAtlasSprite s,
                              float x0, float x1, float y0, float y1, float z, int light) {
        float u0 = s.getU(x0 * 16), u1 = s.getU(x1 * 16);
        float v0 = s.getV(0), v1 = s.getV(Math.min(16, (y1 - y0) / PITCH * 16));
        vertex(vc, pose, n, x1, y1, z, u0, v0, light, 0, 0, -1);
        vertex(vc, pose, n, x1, y0, z, u0, v1, light, 0, 0, -1);
        vertex(vc, pose, n, x0, y0, z, u1, v1, light, 0, 0, -1);
        vertex(vc, pose, n, x0, y1, z, u1, v0, light, 0, 0, -1);
    }

    private static void vertex(VertexConsumer vc, Matrix4f pose, Matrix3f n, float x, float y, float z,
                               float u, float v, int light, float nx, float ny, float nz) {
        vc.vertex(pose, x, y, z).color(255, 255, 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light).normal(n, nx, ny, nz).endVertex();
    }

    @Override
    public boolean shouldRenderOffScreen(EscalatorDriveBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
