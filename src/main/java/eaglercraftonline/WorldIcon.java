package eaglercraftonline;

import net.lax1dude.eaglercraft.v1_8.EagRuntime;
import net.lax1dude.eaglercraft.v1_8.internal.buffer.ByteBuffer;
import net.lax1dude.eaglercraft.v1_8.opengl.EaglercraftGPU;
import net.minecraft.client.Minecraft;

import static net.lax1dude.eaglercraft.v1_8.internal.PlatformOpenGL._wglBindFramebuffer;

/**
 * The public Realms list's picture of a realm. 1.8 worlds have no world icon (1.14 uses that), so this is the
 * host's own view of the world: taken once, a moment after they are back in the game with no menu open, and
 * shrunk to 32x32 RGB.
 */
public final class WorldIcon {
	private WorldIcon() {
	}

	private static byte[] icon = null;
	private static long since = 0L;

	public static void reset() {
		icon = null;
		since = 0L;
	}

	public static byte[] current() {
		return icon;
	}

	/** Every frame while a public realm has no picture yet (after the world is drawn, before the frame is shown). */
	public static void maybeCapture() {
		if (icon != null) return;
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.theWorld == null || mc.thePlayer == null || mc.currentScreen != null) {
			since = 0L;
			return;
		}
		long now = EagRuntime.steadyTimeMillis();
		if (since == 0L) {
			since = now;
			return;
		}
		if (now - since < 1500L) return;
		try {
			icon = capture(mc.displayWidth, mc.displayHeight);
		} catch (Throwable t) {
			icon = new byte[0];
		}
	}

	private static byte[] capture(int w, int h) {
		if (w < 32 || h < 32) return new byte[0];
		// the middle square of the screen, so the hotbar and the sides are mostly left out
		int side = Math.min(w, h) * 3 / 4;
		int x0 = (w - side) / 2, y0 = (h - side) / 2 + side / 10;
		if (y0 + side > h) y0 = h - side;
		byte[] out = new byte[32 * 32 * 3];
		ByteBuffer row = EagRuntime.allocateByteBuffer(side * 4);
		try {
			_wglBindFramebuffer(0x8D40, null);
			for (int cy = 0; cy < 32; cy++) {
				// GL rows start at the bottom
				int y = y0 + side - 1 - (cy * side + side / 64) / 32;
				row.clear();
				EaglercraftGPU.glReadPixels(x0, y, side, 1, 0x1908, 0x1401, row);
				for (int cx = 0; cx < 32; cx++) {
					int a = cx * side / 32, b = Math.max(a + 1, (cx + 1) * side / 32);
					int r = 0, g = 0, bl = 0, n = 0;
					for (int x = a; x < b; x += Math.max(1, (b - a) / 4)) {
						r += row.get(x * 4) & 0xFF;
						g += row.get(x * 4 + 1) & 0xFF;
						bl += row.get(x * 4 + 2) & 0xFF;
						++n;
					}
					int o = (cy * 32 + cx) * 3;
					out[o] = (byte) (r / n);
					out[o + 1] = (byte) (g / n);
					out[o + 2] = (byte) (bl / n);
				}
			}
		} finally {
			EagRuntime.freeByteBuffer(row);
		}
		return out;
	}
}
