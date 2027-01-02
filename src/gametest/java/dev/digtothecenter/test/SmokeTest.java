package dev.digtothecenter.test;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

import dev.digtothecenter.client.ForgeScreen;
import dev.digtothecenter.client.WheelScreen;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.game.Debug;
import dev.digtothecenter.game.Sites;
import dev.digtothecenter.net.Payloads;
import dev.digtothecenter.game.Trials;

/** Запускает настоящую игру, проходит по основным местам и снимает скриншоты. */
@SuppressWarnings("UnstableApiUsage")
public class SmokeTest implements FabricClientGameTest {
	private static volatile boolean loaded;

	@Override
	public void runTest(ClientGameTestContext context) {
		watchdog();
		// На программном рендере сервер вечно «отстаёт» и не грузит чанки. Пока мир
		// загружается, даём ему длинный тик.
		ServerLifecycleEvents.SERVER_STARTING.register(server -> server.tickRateManager().setTickRate(4));
		// Снимки на русском: на нём играют, и строки длиннее.
		context.runOnClient(client -> {
			client.getLanguageManager().setSelected("ru_ru");
			client.options.languageCode = "ru_ru";
			client.reloadResourcePacks();
		});
		context.waitTicks(100);
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			loaded = true;
			game.getServer().runCommand("tick rate 20");
			game.getClientWorld().waitForChunksRender();
			game.getServer().runCommand("difficulty easy");
			game.getServer().runCommand("gamemode survival @a");
			dtc(game, "start");
			context.waitTicks(200);
			shot(context, game, "01_camp_shaft");
			game.getServer().runCommand("execute as @a at @s run tp @s 0.5 201 5.5 0 5");
			shot(context, game, "02_camp_shop_wheel");

			dtc(game, "money 100000");
			context.waitTicks(20);
			// Крутить можно только рядом с колесом.
			game.getServer().runCommand("execute as @a at @s run tp @s -5.5 201 10.5 0 0");
			context.waitTicks(10);
			context.setScreen(WheelScreen::new);
			context.waitTicks(20);
			context.takeScreenshot("07_wheel");
			context.runOnClient(client -> ClientPlayNetworking.send(new Payloads.Action("wheel", 10)));
			context.waitTicks(30);
			context.takeScreenshot("08_wheel_spinning");
			context.waitTicks(200);
			context.takeScreenshot("09_wheel_result");
			context.setScreen(() -> null);
			int i = 30;
			for (ForgeScreen.Tab tab : ForgeScreen.Tab.values()) {
				context.runOnClient(client -> ForgeScreen.open(tab));
				context.waitTicks(10);
				context.takeScreenshot(String.format("%02d_forge_%s", i++, tab.name().toLowerCase()));
				context.setScreen(() -> null);
			}

			for (int zone = 0; zone < 6; zone++) {
				dtc(game, "debug zone " + zone);
				shot(context, game, "1" + zone + "_zone");
			}
			play(context, game);
		}
	}

	/** Настоящая игра: копание, способности, испытание печати и бой с Ядром. */
	private void play(ClientGameTestContext context, TestSingleplayerContext game) {
		guardian(context, game);
		mobs(context, game);
		dtc(game, "debug zone 0");
		game.getServer().runCommand("execute as @a at @s run tp @s ~ ~ ~ 180 75");
		context.waitTicks(40);
		long before = mined(game);
		context.getInput().holdMouse(0);
		context.waitTicks(120);
		context.getInput().releaseMouse(0);
		context.waitTicks(10);
		long dug = mined(game);
		check(dug > before, "pickaxe mined nothing");
		context.takeScreenshot("16_dug");

		dtc(game, "debug gear 4");
		context.waitTicks(20);
		context.getInput().pressKey(InputConstants.KEY_Z);
		context.waitTicks(60);
		long blasted = mined(game);
		check(blasted > dug, "dynamite mined nothing");
		context.getInput().pressKey(InputConstants.KEY_X);
		context.waitTicks(10);
		context.getInput().pressKey(InputConstants.KEY_C);
		context.waitTicks(12);
		context.takeScreenshot("17_black_hole");
		context.waitTicks(60);
		context.takeScreenshot("18_after_abilities");
		check(mined(game) > blasted, "laser and black hole mined nothing");
		context.getInput().pressKey(InputConstants.KEY_B);
		context.waitTicks(8);
		context.takeScreenshot("19_lightning");

		// Испытание первой печати.
		game.getServer().runCommand("gamemode creative @a");
		dtc(game, "debug hall 0");
		context.waitTicks(20);
		game.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			Debug.shards(player);
			Trials.start(player, new BlockPos(0, Shaft.yOf(Shaft.altarRow(0)), 0));
		});
		context.waitTicks(80);
		context.takeScreenshot("20_trial");
		for (int i = 0; i < 6; i++) {
			game.getServer().runCommand("execute in digtothecenter:mine run kill @e[tag=dttc_trial]");
			context.waitTicks(30);
		}
		check(opened(game) == 1, "seal did not open after the trial");
		context.waitTicks(20);
		context.takeScreenshot("21_relic");
		context.setScreen(() -> null);
		context.waitTicks(10);
		context.takeScreenshot("22_seal_open");

		// Ядро: снимаем пилоны, бьём, повторяем по фазам.
		dtc(game, "debug zone 6");
		context.waitTicks(20);
		context.setScreen(() -> null);
		// С края арены, лицом к Хранителю, пока он не начал атаковать.
		game.getServer().runCommand("execute as @a at @s run tp @s 0.5 " + (Shaft.yOf(Shaft.FLOOR_ROW) + 1) + " 9.5 180 -5");
		context.waitTicks(25);
		game.getClientWorld().waitForChunksRender();
		context.takeScreenshot("23_boss");
		context.waitTicks(100);
		context.takeScreenshot("23b_boss_attacks");
		// Стоящий столбом игрок в режиме выживания должен получать урон.
		game.getServer().runCommand("effect clear @a minecraft:resistance");
		game.getServer().runCommand("gamemode survival @a");
		float taken = 0;
		float last = health(game);
		for (int i = 0; i < 60; i++) {
			context.waitTicks(5);
			float now = health(game);
			taken += Math.max(0, last - now);
			last = now;
			if (i % 12 == 11) {
				context.takeScreenshot("23c_boss_fight" + i / 12);
			}
		}
		System.out.println("SMOKE boss damage to an idle player in 15 s: " + taken);
		check(taken > 0, "the warden never hurt the player");
		game.getServer().runCommand("gamemode creative @a");
		game.getServer().runCommand("execute as @a at @s run tp @s 0.5 " + (Shaft.yOf(Shaft.FLOOR_ROW) + 1) + " 9.5 180 -5");
		context.waitTicks(20);
		int y = Shaft.yOf(Shaft.FLOOR_ROW);
		for (int phase = 0; phase < 6 && !dead(game); phase++) {
			for (int x : new int[] {-6, 6}) {
				for (int z : new int[] {-6, 6}) {
					game.getServer().runCommand("execute in digtothecenter:mine run fill " + x + " " + (y + 1) + " " + z
							+ " " + x + " " + (y + 3) + " " + z + " air");
				}
			}
			context.waitTicks(30);
			for (int i = 0; i < 40; i++) {
				game.getServer().runOnServer(server -> Debug.coreHit(server.getPlayerList().getPlayers().getFirst()));
			}
			context.waitTicks(10);
		}
		check(dead(game), "the Core did not die");
		context.waitTicks(40);
		context.takeScreenshot("24_victory");
	}

	/** Кузница первой зоны: страж появляется, после его гибели инструмент у команды. */
	private void guardian(ClientGameTestContext context, TestSingleplayerContext game) {
		dtc(game, "debug zone 0");
		context.waitTicks(20);
		// Стражи бьют по-настоящему, но тест не должен от этого умирать.
		game.getServer().runCommand("effect give @a resistance infinite 4 true");
		BlockPos pos = game.getServer().computeOnServer(server -> Debug.site(server.getPlayerList().getPlayers().getFirst(), 0, 0));
		context.waitTicks(40);
		game.getClientWorld().waitForChunksRender();
		context.takeScreenshot("14a_forge_vault");
		game.getServer().runOnServer(server -> Sites.touch(server.getPlayerList().getPlayers().getFirst(), pos));
		context.waitTicks(50);
		context.takeScreenshot("14b_guardian");
		for (int i = 0; i < 4 && claimed(game) == 0; i++) {
			game.getServer().runCommand("execute in digtothecenter:mine run kill @e[tag=dttc_guard]");
			context.waitTicks(30);
		}
		check(claimed(game) != 0, "the forge was not claimed after the guardian died");
		context.takeScreenshot("14c_claimed");
	}

	/** Все свои враги в ряд, замершие, чтобы их рассмотреть. */
	private void mobs(ClientGameTestContext context, TestSingleplayerContext game) {
		dtc(game, "debug zone 1");
		context.waitTicks(40);
		int y = Shaft.yOf(Shaft.ZONE_HEIGHT + 12);
		String[] kinds = {"crawler", "miner", "golem", "wraith"};
		double[] xs = {-2.2, -0.8, 1.0, 2.8};
		for (int i = 0; i < kinds.length; i++) {
			game.getServer().runCommand("execute in digtothecenter:mine run summon digtothecenter:" + kinds[i] + " " + xs[i]
					+ " " + y + " -1.5 {NoAI:1b,Rotation:[0f,0f],Tags:[\"dttc_show\"]}");
		}
		game.getServer().runCommand("execute as @a at @s run tp @s 0.5 " + y + " 3.5 180 5");
		shot(context, game, "15a_mobs");
		game.getServer().runCommand("execute in digtothecenter:mine run kill @e[tag=dttc_show]");
		context.waitTicks(30);
	}

	private static int claimed(TestSingleplayerContext game) {
		return game.getServer().computeOnServer(server -> ModData.team(server).claimed());
	}

	private static float health(TestSingleplayerContext game) {
		return game.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getHealth());
	}

	private static long mined(TestSingleplayerContext game) {
		return game.getServer().computeOnServer(server -> ModData.get(server.getPlayerList().getPlayers().getFirst()).blocks());
	}

	private static int opened(TestSingleplayerContext game) {
		return game.getServer().computeOnServer(server -> ModData.team(server).opened());
	}

	private static boolean dead(TestSingleplayerContext game) {
		return game.getServer().computeOnServer(server -> ModData.team(server).coreDead());
	}

	private static void check(boolean ok, String problem) {
		if (!ok) {
			throw new AssertionError(problem);
		}
	}

	/** Если мир не загрузился за 40 секунд, печатает стеки потоков в лог. */
	private static void watchdog() {
		Thread thread = new Thread(() -> {
			try {
				Thread.sleep(40_000);
			} catch (InterruptedException e) {
				return;
			}
			if (loaded) {
				return;
			}
			Thread.getAllStackTraces().forEach((t, stack) -> {
				if (t.getName().contains("Server") || t.getName().contains("Worker") || t.getName().contains("Render")) {
					System.out.println("WATCHDOG thread " + t.getName() + " " + t.getState());
					for (int i = 0; i < Math.min(25, stack.length); i++) {
						System.out.println("WATCHDOG   " + stack[i]);
					}
				}
			});
		});
		thread.setDaemon(true);
		thread.start();
	}

	private static void dtc(TestSingleplayerContext game, String command) {
		game.getServer().runCommand("execute as @a at @s run dtc " + command);
	}

	private static void shot(ClientGameTestContext context, TestSingleplayerContext game, String name) {
		context.waitTicks(40);
		game.getClientWorld().waitForChunksRender();
		context.takeScreenshot(name);
	}
}
