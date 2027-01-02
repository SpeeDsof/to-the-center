package dev.digtothecenter.client;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

import dev.digtothecenter.DigToTheCenter;
import dev.digtothecenter.mob.MineMob;
import dev.digtothecenter.mob.MobKind;
import dev.digtothecenter.mob.ModMobs;

final class MobRender extends MobRenderer<MineMob, LivingEntityRenderState, MobModel> {
	private final Identifier texture;

	private MobRender(EntityRendererProvider.Context context, MobKind kind, ModelLayerLocation layer) {
		super(context, new MobModel(context.bakeLayer(layer), kind), kind.width * 0.55F);
		texture = DigToTheCenter.id("textures/entity/" + kind.id + ".png");
	}

	@Override
	public LivingEntityRenderState createRenderState() {
		return new LivingEntityRenderState();
	}

	@Override
	public Identifier getTextureLocation(LivingEntityRenderState state) {
		return texture;
	}

	static void register() {
		for (MobKind kind : MobKind.values()) {
			ModelLayerLocation layer = new ModelLayerLocation(DigToTheCenter.id(kind.id), "main");
			EntityModelLayerRegistry.registerModelLayer(layer, () -> MobShapes.layer(kind));
			EntityRendererRegistry.register(ModMobs.TYPES.get(kind), context -> new MobRender(context, kind, layer));
		}
	}
}
