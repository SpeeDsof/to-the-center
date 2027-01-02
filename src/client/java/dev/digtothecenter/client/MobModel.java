package dev.digtothecenter.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

import dev.digtothecenter.mob.MobKind;

/** Общая модель мобов: как двигается часть, решает её имя. */
class MobModel extends EntityModel<LivingEntityRenderState> {
	private record Part(String name, int index, ModelPart part) {
	}

	private final List<Part> parts = new ArrayList<>();

	MobModel(ModelPart root, MobKind kind) {
		super(root);
		for (String name : MobShapes.parts(kind)) {
			int split = name.indexOf('_');
			parts.add(new Part(split < 0 ? name : name.substring(0, split),
					split < 0 ? 0 : Integer.parseInt(name.substring(split + 1)), root.getChild(name)));
		}
	}

	@Override
	public void setupAnim(LivingEntityRenderState state) {
		super.setupAnim(state);
		float walk = state.walkAnimationPos * 0.66F;
		float speed = Math.min(1.0F, state.walkAnimationSpeed);
		float age = state.ageInTicks;
		for (Part p : parts) {
			ModelPart part = p.part;
			float side = p.index % 2 == 0 ? 0 : Mth.PI;
			switch (p.name) {
				case "head" -> {
					part.yRot = state.yRot * Mth.DEG_TO_RAD;
					part.xRot = state.xRot * Mth.DEG_TO_RAD;
				}
				case "leg" -> part.xRot = Mth.cos(walk + side) * 1.2F * speed;
				// Лапки жука ходят вразнобой вперёд-назад.
				case "cleg" -> part.yRot += Mth.cos(walk * 2 + p.index * 1.9F) * 0.5F * speed;
				case "arm" -> {
					part.xRot = Mth.cos(walk + side + Mth.PI) * speed + Mth.sin(age * 0.067F) * 0.06F;
					part.zRot = (p.index == 0 ? 1 : -1) * (0.06F + Mth.cos(age * 0.09F) * 0.05F);
				}
				case "tail" -> {
					part.zRot = Mth.sin(age * 0.15F + p.index) * 0.22F;
					part.xRot = 0.15F * p.index + Mth.cos(age * 0.12F + p.index) * 0.12F;
				}
				case "orbit" -> {
					part.yRot = age * 0.06F + p.index * Mth.TWO_PI / 3;
					part.y += Mth.sin(age * 0.11F + p.index * 2) * 2;
				}
				default -> {
				}
			}
		}
	}
}
