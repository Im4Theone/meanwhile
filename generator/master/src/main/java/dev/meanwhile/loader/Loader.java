package dev.meanwhile.loader;

import java.nio.file.Path;
//#if FABRIC
import net.fabricmc.loader.api.FabricLoader;
//#elseif NEOFORGE
import net.neoforged.fml.loading.FMLPaths;
//#else
import net.minecraftforge.fml.loading.FMLPaths;
//#endif

/** The few things that only the mod loader knows. */
public final class Loader {
	private Loader() {
	}

	public static Path configDir() {
		//#if FABRIC
		return FabricLoader.getInstance().getConfigDir();
		//#else
		return FMLPaths.CONFIGDIR.get();
		//#endif
	}
}
