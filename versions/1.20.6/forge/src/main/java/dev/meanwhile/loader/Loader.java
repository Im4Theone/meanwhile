package dev.meanwhile.loader;

import java.nio.file.Path;
import net.minecraftforge.fml.loading.FMLPaths;

/** The few things that only the mod loader knows. */
public final class Loader {
	private Loader() {
	}

	public static Path configDir() {
		return FMLPaths.CONFIGDIR.get();
	}
}
