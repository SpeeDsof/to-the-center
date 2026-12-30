package dev.digtothecenter.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

@SuppressWarnings("UnstableApiUsage")
public class SmokeTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			game.getClientWorld().waitForChunksRender();
			game.getServer().runCommand("gamemode survival @a");
			game.getServer().runCommand("execute as @a run dtc start");
			context.waitTicks(200);
			context.takeScreenshot("01_camp");
		}
	}
}
