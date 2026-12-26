//#if FORGE
package dev.meanwhile.test;

import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
//#if MC<12106
import net.minecraftforge.common.MinecraftForge;
//#endif

@Mod("meanwhile_harness")
public final class ForgeHarness {
	private boolean started;

	public ForgeHarness() {
		//#if MC>=12106
		TickEvent.ClientTickEvent.Post.BUS.addListener(event -> this.tick());
		//#else
		MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
			if (event.phase == TickEvent.Phase.END) {
				this.tick();
			}
		});
		//#endif
	}

	private void tick() {
		Harness.clientTick();
		if (!this.started) {
			this.started = true;
			Harness.begin();
		}
	}
}
//#endif
