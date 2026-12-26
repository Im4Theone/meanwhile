package dev.meanwhile.loader;

import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** The few things that only the mod loader knows. */
public final class Loader {
	private Loader() {
	}

	public static Path configDir() {
		return FabricLoader.getInstance().getConfigDir();
	}
}
