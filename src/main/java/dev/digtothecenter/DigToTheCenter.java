package dev.digtothecenter;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import net.fabricmc.api.ModInitializer;

import dev.digtothecenter.content.ModContent;
import dev.digtothecenter.data.Config;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.game.GameEvents;
import dev.digtothecenter.mob.ModMobs;
import dev.digtothecenter.net.Payloads;

public class DigToTheCenter implements ModInitializer {
	public static final String MOD_ID = "digtothecenter";
	public static final ResourceKey<Level> MINE = ResourceKey.create(Registries.DIMENSION, id("mine"));

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		Config.load();
		ModData.initialize();
		ModContent.initialize();
		ModMobs.initialize();
		Payloads.register();
		GameEvents.register();
		ModCommands.register();
	}
}
