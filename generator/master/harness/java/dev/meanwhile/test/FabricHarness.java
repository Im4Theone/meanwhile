//#if FABRIC
package dev.meanwhile.test;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public final class FabricHarness implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> Harness.clientTick());
		ClientLifecycleEvents.CLIENT_STARTED.register(client -> Harness.begin());
	}
}
//#endif
