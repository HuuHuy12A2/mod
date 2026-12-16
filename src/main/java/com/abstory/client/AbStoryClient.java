package com.abstory.client;

import com.abstory.AbStory;
import com.abstory.CompanionEntity;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.util.Identifier;

public class AbStoryClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(AbStory.COMPANION, Renderer::new);
    }

    static class Renderer extends BipedEntityRenderer<CompanionEntity, PlayerEntityModel<CompanionEntity>> {
        Renderer(EntityRendererFactory.Context ctx) {
            super(ctx, new PlayerEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER_SLIM), true), 0.5f);
            addFeature(new ArmorFeatureRenderer<>(this,
                    new BipedEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER_SLIM_INNER_ARMOR)),
                    new BipedEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER_SLIM_OUTER_ARMOR)),
                    ctx.getModelManager()));
        }

        @Override
        public Identifier getTexture(CompanionEntity entity) {
            return new Identifier("textures/entity/player/slim/alex.png");
        }
    }
}
