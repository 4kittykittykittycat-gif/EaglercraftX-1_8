package eaglercraftonline;

import net.lax1dude.eaglercraft.v1_8.internal.PlatformApplication;

/**
 * Eaglercraft Online 1.8.8: the page side lives in eaglercraft-online-net.js (window.__eaglercraftOnline*), the same
 * script the 1.14.4 build uses, so Realms, regions and accounts behave the same in every version.
 */
public final class EaglercraftOnlineNet {
	private EaglercraftOnlineNet() {
	}

	public static String call(String fn, String arg) {
		try {
			return PlatformApplication.eaglercraftOnlineCall(fn, arg == null ? "" : arg);
		} catch (Throwable t) {
			return null;
		}
	}
}
