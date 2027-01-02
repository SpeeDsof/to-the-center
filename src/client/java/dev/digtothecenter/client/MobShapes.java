// Сгенерировано tools/mob_models.py — не править руками.
package dev.digtothecenter.client;

import java.util.List;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

import dev.digtothecenter.mob.MobKind;

final class MobShapes {
	private MobShapes() {
	}

	static LayerDefinition layer(MobKind kind) {
		return switch (kind) {
			case CRAWLER -> crawler();
			case MINER -> miner();
			case GOLEM -> golem();
			case WRAITH -> wraith();
			case WARDEN -> warden();
		};
	}

	static List<String> parts(MobKind kind) {
		return switch (kind) {
			case CRAWLER -> List.of("body", "head", "cleg_0", "cleg_1", "cleg_2", "cleg_3", "cleg_4", "cleg_5");
			case MINER -> List.of("head", "body", "arm_0", "arm_1", "leg_0", "leg_1");
			case GOLEM -> List.of("body", "head", "arm_0", "arm_1", "leg_0", "leg_1");
			case WRAITH -> List.of("head", "body", "tail_0", "tail_1", "tail_2", "arm_0", "arm_1", "orbit_0", "orbit_1", "orbit_2");
			case WARDEN -> List.of("body", "head", "arm_0", "arm_1", "leg_0", "leg_1", "orbit_0", "orbit_1", "orbit_2");
		};
	}

	private static LayerDefinition crawler() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-5, -3, -5, 10, 7, 12)
				.texOffs(44, 0).addBox(-4, 3, -4, 8, 2, 9)
				.texOffs(114, 0).addBox(-4, -5, -2, 2, 3, 3)
				.texOffs(0, 19).addBox(2, -5, 1, 2, 3, 3)
				.texOffs(104, 0).addBox(-1, -6, 3, 2, 4, 3),
				PartPose.offset(0, 18, 0));
		root.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(78, 0).addBox(-4, -3, -5, 8, 6, 5)
				.texOffs(10, 19).addBox(-4, 1, -8, 2, 2, 3)
				.texOffs(20, 19).addBox(2, 1, -8, 2, 2, 3),
				PartPose.offset(0, 19, -5));
		root.addOrReplaceChild("cleg_0", CubeListBuilder.create()
				.texOffs(30, 19).addBox(0, -1, -1, 8, 2, 2),
				PartPose.offsetAndRotation(5, 19, -4, 0F, 0F, 0.62F));
		root.addOrReplaceChild("cleg_1", CubeListBuilder.create()
				.texOffs(50, 19).addBox(-8, -1, -1, 8, 2, 2),
				PartPose.offsetAndRotation(-5, 19, -4, 0F, 0F, -0.62F));
		root.addOrReplaceChild("cleg_2", CubeListBuilder.create()
				.texOffs(70, 19).addBox(0, -1, -1, 8, 2, 2),
				PartPose.offsetAndRotation(5, 19, 0, 0F, 0F, 0.62F));
		root.addOrReplaceChild("cleg_3", CubeListBuilder.create()
				.texOffs(90, 19).addBox(-8, -1, -1, 8, 2, 2),
				PartPose.offsetAndRotation(-5, 19, 0, 0F, 0F, -0.62F));
		root.addOrReplaceChild("cleg_4", CubeListBuilder.create()
				.texOffs(0, 25).addBox(0, -1, -1, 8, 2, 2),
				PartPose.offsetAndRotation(5, 19, 4, 0F, 0F, 0.62F));
		root.addOrReplaceChild("cleg_5", CubeListBuilder.create()
				.texOffs(20, 25).addBox(-8, -1, -1, 8, 2, 2),
				PartPose.offsetAndRotation(-5, 19, 4, 0F, 0F, -0.62F));
		return LayerDefinition.create(mesh, 128, 64);
	}

	private static LayerDefinition miner() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8)
				.texOffs(0, 16).addBox(-5, -10, -5, 10, 4, 10)
				.texOffs(88, 16).addBox(-2, -9, -6, 4, 3, 1),
				PartPose.offset(0, 0, 0));
		root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(32, 0).addBox(-4, 0, -2, 8, 12, 4)
				.texOffs(40, 16).addBox(-3, 1, 2, 6, 9, 3),
				PartPose.offset(0, 0, 0));
		root.addOrReplaceChild("arm_0", CubeListBuilder.create()
				.texOffs(56, 0).addBox(-3, -2, -2, 4, 12, 4),
				PartPose.offset(-5, 2, 0));
		root.addOrReplaceChild("arm_1", CubeListBuilder.create()
				.texOffs(72, 0).addBox(-1, -2, -2, 4, 12, 4)
				.texOffs(66, 16).addBox(0, 8, -10, 2, 2, 9)
				.texOffs(58, 16).addBox(0, 4, -11, 2, 10, 2),
				PartPose.offset(5, 2, 0));
		root.addOrReplaceChild("leg_0", CubeListBuilder.create()
				.texOffs(88, 0).addBox(-2, 0, -2, 4, 12, 4),
				PartPose.offset(-2, 12, 0));
		root.addOrReplaceChild("leg_1", CubeListBuilder.create()
				.texOffs(104, 0).addBox(-2, 0, -2, 4, 12, 4),
				PartPose.offset(2, 12, 0));
		return LayerDefinition.create(mesh, 128, 64);
	}

	private static LayerDefinition golem() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(60, 0).addBox(-10, -10, -6, 20, 14, 12)
				.texOffs(78, 51).addBox(-7, 4, -4, 14, 7, 8)
				.texOffs(20, 72).addBox(-9, -16, 1, 4, 8, 4)
				.texOffs(36, 72).addBox(-3, -15, 3, 3, 6, 3)
				.texOffs(0, 72).addBox(4, -17, 0, 5, 9, 5),
				PartPose.offset(0, -2, 0));
		root.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(40, 51).addBox(-5, -7, -6, 10, 8, 9),
				PartPose.offset(0, -12, -3));
		root.addOrReplaceChild("arm_0", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-4, -3, -4, 7, 20, 8)
				.texOffs(64, 28).addBox(-6, 15, -5, 10, 11, 10),
				PartPose.offset(-13, -8, 0));
		root.addOrReplaceChild("arm_1", CubeListBuilder.create()
				.texOffs(30, 0).addBox(-3, -3, -4, 7, 20, 8)
				.texOffs(0, 51).addBox(-4, 15, -5, 10, 11, 10),
				PartPose.offset(13, -8, 0));
		root.addOrReplaceChild("leg_0", CubeListBuilder.create()
				.texOffs(0, 28).addBox(-4, 0, -4, 8, 15, 8),
				PartPose.offset(-5, 9, 0));
		root.addOrReplaceChild("leg_1", CubeListBuilder.create()
				.texOffs(32, 28).addBox(-4, 0, -4, 8, 15, 8),
				PartPose.offset(5, 9, 0));
		return LayerDefinition.create(mesh, 128, 128);
	}

	private static LayerDefinition wraith() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-5, -9, -4, 10, 10, 9)
				.texOffs(0, 19).addBox(-2, -12, 0, 4, 3, 4),
				PartPose.offset(0, 2, 0));
		root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(38, 0).addBox(-5, 0, -3, 10, 9, 6),
				PartPose.offset(0, 3, 0));
		root.addOrReplaceChild("tail_0", CubeListBuilder.create()
				.texOffs(94, 0).addBox(-4, 0, -2, 8, 4, 4),
				PartPose.offset(0, 12, 0));
		root.addOrReplaceChild("tail_1", CubeListBuilder.create()
				.texOffs(16, 19).addBox(-3, 0, -2, 5, 4, 3),
				PartPose.offset(0, 16, 0));
		root.addOrReplaceChild("tail_2", CubeListBuilder.create()
				.texOffs(68, 19).addBox(-1, 0, -1, 2, 4, 2),
				PartPose.offset(0, 20, 0));
		root.addOrReplaceChild("arm_0", CubeListBuilder.create()
				.texOffs(70, 0).addBox(-3, -1, -2, 3, 12, 3),
				PartPose.offset(-6, 4, 0));
		root.addOrReplaceChild("arm_1", CubeListBuilder.create()
				.texOffs(82, 0).addBox(0, -1, -2, 3, 12, 3),
				PartPose.offset(6, 4, 0));
		root.addOrReplaceChild("orbit_0", CubeListBuilder.create()
				.texOffs(32, 19).addBox(9, -2, -1, 3, 4, 3),
				PartPose.offset(0, 8, 0));
		root.addOrReplaceChild("orbit_1", CubeListBuilder.create()
				.texOffs(44, 19).addBox(9, -2, -1, 3, 4, 3),
				PartPose.offset(0, 11, 0));
		root.addOrReplaceChild("orbit_2", CubeListBuilder.create()
				.texOffs(56, 19).addBox(9, -2, -1, 3, 4, 3),
				PartPose.offset(0, 5, 0));
		return LayerDefinition.create(mesh, 128, 64);
	}

	private static LayerDefinition warden() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-16, -13, -9, 32, 24, 18)
				.texOffs(60, 74).addBox(-11, 11, -7, 22, 7, 14)
				.texOffs(184, 74).addBox(-6, -8, -12, 12, 12, 3)
				.texOffs(160, 74).addBox(-14, -22, 2, 6, 10, 6)
				.texOffs(0, 101).addBox(-3, -20, 5, 5, 8, 5)
				.texOffs(132, 74).addBox(8, -23, 1, 7, 11, 7),
				PartPose.offset(0, -14, 0));
		root.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 74).addBox(-8, -12, -8, 16, 13, 14)
				.texOffs(214, 74).addBox(-12, -16, -3, 4, 10, 4)
				.texOffs(230, 74).addBox(8, -16, -3, 4, 10, 4)
				.texOffs(56, 101).addBox(-14, -22, -3, 3, 7, 3)
				.texOffs(68, 101).addBox(11, -22, -3, 3, 7, 3)
				.texOffs(96, 101).addBox(-6, -15, -8, 12, 3, 3),
				PartPose.offset(0, -27, -5));
		root.addOrReplaceChild("arm_0", CubeListBuilder.create()
				.texOffs(156, 42).addBox(-6, -5, -7, 11, 14, 14)
				.texOffs(196, 0).addBox(-4, 9, -5, 8, 22, 10)
				.texOffs(36, 42).addBox(-8, 30, -8, 14, 13, 16),
				PartPose.offset(-21, -22, 0));
		root.addOrReplaceChild("arm_1", CubeListBuilder.create()
				.texOffs(206, 42).addBox(-5, -5, -7, 11, 14, 14)
				.texOffs(0, 42).addBox(-4, 9, -5, 8, 22, 10)
				.texOffs(96, 42).addBox(-6, 30, -8, 14, 13, 16),
				PartPose.offset(21, -22, 0));
		root.addOrReplaceChild("leg_0", CubeListBuilder.create()
				.texOffs(100, 0).addBox(-6, -2, -6, 12, 22, 12),
				PartPose.offset(-8, 4, 0));
		root.addOrReplaceChild("leg_1", CubeListBuilder.create()
				.texOffs(148, 0).addBox(-6, -2, -6, 12, 22, 12),
				PartPose.offset(8, 4, 0));
		root.addOrReplaceChild("orbit_0", CubeListBuilder.create()
				.texOffs(20, 101).addBox(24, -3, -3, 5, 8, 5),
				PartPose.offset(0, -30, 0));
		root.addOrReplaceChild("orbit_1", CubeListBuilder.create()
				.texOffs(40, 101).addBox(26, -3, -3, 4, 7, 4),
				PartPose.offset(0, -14, 0));
		root.addOrReplaceChild("orbit_2", CubeListBuilder.create()
				.texOffs(80, 101).addBox(28, -3, -3, 4, 6, 4),
				PartPose.offset(0, -22, 0));
		return LayerDefinition.create(mesh, 256, 128);
	}
}
