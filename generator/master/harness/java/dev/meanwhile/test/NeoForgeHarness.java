//#if NEOFORGE
package dev.meanwhile.test;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
//#if MC>=12005
import net.neoforged.neoforge.client.event.ClientTickEvent;
//#else
import net.neoforged.neoforge.event.TickEvent;
//#endif

@Mod("meanwhile_harness")
public final class NeoForgeHarness {
	private boolean started;

	public NeoForgeHarness(IEventBus bus) {
		//#if MC>=12005
		NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> this.tick());
		//#else
		NeoForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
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
