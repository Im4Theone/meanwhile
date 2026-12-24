package dev.meanwhile.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.TreeMap;
import net.fabricmc.loader.api.FabricLoader;

public final class Config {
	static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("meanwhile");
	private static final Path FILE = DIR.resolve("settings.json");

	public boolean message = true;
	public int volume = 60;
	public boolean furnaces = true;
	public boolean brewing = true;
	public boolean crops = true;
	public boolean waypoints = true;
	/** Input item to output item, learned by looking into furnaces. Covers datapacks and other mods. */
	public TreeMap<String, String> learned = new TreeMap<>();

	static Config load() {
		Config config = read(FILE, Config.class);
		if (config == null) {
			config = new Config();
		}
		if (config.learned == null) {
			config.learned = new TreeMap<>();
		}
		config.volume = Math.clamp(config.volume, 0, 100);
		return config;
	}

	void save() {
		write(FILE, this);
	}

	static <T> T read(Path file, Class<T> type) {
		if (!Files.exists(file)) {
			return null;
		}
		try (Reader reader = Files.newBufferedReader(file)) {
			return GSON.fromJson(reader, type);
		} catch (IOException | RuntimeException e) {
			MeanwhileClient.LOG.warn("Could not read {}, starting fresh", file, e);
			return null;
		}
	}

	/** Writes to a temporary file first so a crash cannot leave a half-written one behind. */
	static void write(Path file, Object value) {
		try {
			Files.createDirectories(file.getParent());
			Path temp = file.resolveSibling(file.getFileName() + ".tmp");
			Files.writeString(temp, GSON.toJson(value));
			Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			MeanwhileClient.LOG.warn("Could not save {}", file, e);
		}
	}
}
