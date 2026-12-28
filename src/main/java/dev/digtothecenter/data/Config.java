package dev.digtothecenter.data;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.loader.api.FabricLoader;

/** config/digtothecenter.json на сервере (или в папке игры в одиночной). */
public final class Config {
	private static final Logger LOG = LoggerFactory.getLogger("digtothecenter");

	private static final class Values {
		boolean sharedBudget = false;
	}

	private static Values values = new Values();

	private Config() {
	}

	public static boolean sharedBudget() {
		return values.sharedBudget;
	}

	public static void load() {
		Path file = FabricLoader.getInstance().getConfigDir().resolve("digtothecenter.json");
		Gson gson = new GsonBuilder().setPrettyPrinting().create();
		try {
			if (Files.exists(file)) {
				Values read = gson.fromJson(Files.readString(file, StandardCharsets.UTF_8), Values.class);
				if (read != null) {
					values = read;
				}
			} else {
				Files.writeString(file, gson.toJson(values), StandardCharsets.UTF_8);
			}
		} catch (IOException | JsonParseException e) {
			LOG.error("Не удалось прочитать конфиг {}, используются значения по умолчанию", file, e);
		}
	}
}
