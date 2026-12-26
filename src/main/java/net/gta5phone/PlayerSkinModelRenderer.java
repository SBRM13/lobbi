package net.gta5phone;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.EntityModelLoader;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

/**
 * Renders a rotating 3D player skin model directly from SkinTextures.
 * Works both for nearby players and for players outside render distance.
 */
public final class PlayerSkinModelRenderer {
    private static PlayerEntityModel<?> wideModel;
    private static PlayerEntityModel<?> slimModel;

    private PlayerSkinModelRenderer() {
    }

    private static PlayerEntityModel<?> getModel(MinecraftClient client, SkinTextures skin) {
        if (wideModel == null || slimModel == null) {
            EntityModelLoader loader = client.getEntityModelLoader();
            wideModel = new PlayerEntityModel<>(loader.getModelPart(EntityModelLayers.PLAYER), false);
            slimModel = new PlayerEntityModel<>(loader.getModelPart(EntityModelLayers.PLAYER_SLIM), true);
            wideModel.child = false;
            slimModel.child = false;
        }
        boolean slim = skin != null && skin.model() == SkinTextures.Model.SLIM;
        return slim ? slimModel : wideModel;
    }

    public static void render(DrawContext context, SkinTextures skin, int centerX, int centerY,
                              float scale, float yawDegrees, float bobOffset) {
        if (skin == null || skin.texture() == null) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) {
            return;
        }

        PlayerEntityModel<?> model = getModel(client, skin);
        model.setVisible(true);
        resetPose(model, yawDegrees);

        MatrixStack matrices = context.getMatrices();
        matrices.push();
        matrices.translate(centerX, centerY + bobOffset, 150.0f);
        matrices.scale(scale, scale, -scale);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-6.0f));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(yawDegrees));
        // PlayerEntityModel spans y = -0.5 (top of head) .. +1.5 (feet)
        matrices.translate(0.0f, -0.52f, 0.0f);

        DiffuseLighting.disableGuiDepthLighting();
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        VertexConsumerProvider.Immediate consumers = client.getBufferBuilders().getEntityVertexConsumers();
        VertexConsumer consumer = consumers.getBuffer(RenderLayer.getEntityTranslucent(skin.texture()));
        model.render(matrices, consumer, LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV);
        consumers.draw();

        RenderSystem.disableDepthTest();
        DiffuseLighting.enableGuiDepthLighting();
        matrices.pop();
    }

    private static void resetPose(PlayerEntityModel<?> model, float yawDegrees) {
        float idleRad = (float) Math.sin(Math.toRadians(yawDegrees * 2.0f)) * 0.035f;

        model.head.setAngles(0.0f, 0.0f, 0.0f);
        model.hat.setAngles(0.0f, 0.0f, 0.0f);
        model.body.setAngles(0.0f, 0.0f, 0.0f);
        model.jacket.setAngles(0.0f, 0.0f, 0.0f);

        model.leftArm.setAngles(idleRad, 0.0f, -0.06f);
        model.leftSleeve.setAngles(idleRad, 0.0f, -0.06f);
        model.rightArm.setAngles(-idleRad, 0.0f, 0.06f);
        model.rightSleeve.setAngles(-idleRad, 0.0f, 0.06f);

        model.leftLeg.setAngles(0.0f, 0.0f, 0.0f);
        model.leftPants.setAngles(0.0f, 0.0f, 0.0f);
        model.rightLeg.setAngles(0.0f, 0.0f, 0.0f);
        model.rightPants.setAngles(0.0f, 0.0f, 0.0f);
    }
}
