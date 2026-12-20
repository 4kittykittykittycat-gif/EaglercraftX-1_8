package eaglercraftonline;

/** Base64 for the page bridge (Realms streams and pictures). */
final class Base64 {
	private Base64() {
	}

	static byte[] decode(String s) {
		return net.lax1dude.eaglercraft.v1_8.Base64.decodeBase64(s);
	}

	static String encode(byte[] b, int off, int len) {
		byte[] c = b;
		if (off != 0 || len != b.length) {
			c = new byte[len];
			System.arraycopy(b, off, c, 0, len);
		}
		return net.lax1dude.eaglercraft.v1_8.Base64.encodeBase64String(c);
	}
}
