package eaglercraftonline;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.lax1dude.eaglercraft.v1_8.EaglerZLIB;
import net.lax1dude.eaglercraft.v1_8.internal.IPCPacketData;
import net.lax1dude.eaglercraft.v1_8.sp.SingleplayerServerController;
import net.lax1dude.eaglercraft.v1_8.sp.internal.ClientPlatformSingleplayer;
import net.lax1dude.eaglercraft.v1_8.sp.ipc.IPCPacket0CPlayerChannel;
import net.lax1dude.eaglercraft.v1_8.sp.ipc.IPCPacket17ConfigureLAN;
import net.lax1dude.eaglercraft.v1_8.sp.lan.LANServerController;
import net.minecraft.client.Minecraft;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.WorldSettings;

/**
 * Eaglercraft Online Realms (as in 1.14.4): shares the world running in this browser through the Realms hub.
 * Each player is a stream: Java protocol bytes from the hub become packets on an integrated-server player
 * channel ("realm-N"), and the server's packets go back as Java frames. Other versions are translated by the hub.
 */
public final class RealmHost {
	private RealmHost() {
	}

	public static final int PROTOCOL = 47;
	public static final String VERSION = "1.8.8";
	private static final String PREFIX = "realm-";
	private static final int FRAG = 0xFF00 - 1;

	/** IPCPacket17ConfigureLAN's ICE list carries these to the integrated server (never used as ICE servers). */
	public static final String MARK_OPEN = "eo:realm:open";
	public static final String MARK_SECURE = "eo:realm:secure";
	public static final String MARK_CLOSE = "eo:realm:close";

	private static boolean hosting = false;
	private static boolean isPublic = false;
	private static boolean isSecure = true;
	/** Secure mode choice on the Realms screen (on unless the host turns it off). */
	public static boolean secureChoice = true;
	private static String code = "";
	private static String error = "";
	private static long lastInfo = 0L;
	private static boolean iconSent = false;
	private static final Map<String, Stream> streams = new HashMap<>();

	private static final class Stream {
		final String id;
		byte[] buf = new byte[0];
		int loginStage = 0; // 0: Java handshake (dropped), 1: Login Start (rewritten), 2: forwarded as is
		List<byte[]> frags = new ArrayList<>();

		Stream(String id) {
			this.id = id;
		}
	}

	public static boolean isHosting() {
		return hosting;
	}

	public static boolean isPublic() {
		return isPublic;
	}

	public static boolean isSecure() {
		return isSecure;
	}

	public static String getCode() {
		return code;
	}

	public static String getError() {
		return error;
	}

	public static int players() {
		return streams.size() + 1;
	}

	private static void configure(int gamemode, String... marks) {
		List<String> list = new ArrayList<>();
		for (String m : marks) list.add(m);
		SingleplayerServerController.sendIPCPacket(new IPCPacket17ConfigureLAN(gamemode, false, list));
	}

	public static boolean start(boolean makePublic, boolean secureMode) {
		if (hosting) return true;
		Minecraft mc = Minecraft.getMinecraft();
		if (!SingleplayerServerController.isWorldRunning() || mc.playerController == null || mc.thePlayer == null) {
			error = "Open a world first.";
			return false;
		}
		if (LANServerController.isLANOpen()) {
			error = "Close the Shared World first.";
			return false;
		}
		WorldSettings.GameType gt = mc.playerController.getCurrentGameType();
		if (secureMode) configure(gt.getID(), MARK_OPEN, MARK_SECURE);
		else configure(gt.getID(), MARK_OPEN);
		String mode = gt.getName();
		String r = EaglercraftOnlineNet.call("__eaglercraftOnlineRealmHost", (makePublic ? "1" : "0") + "|" + PROTOCOL + "|" + VERSION + "|" + mode + "|8|" + (secureMode ? "1" : "0"));
		if (!"ok".equals(r)) {
			configure(gt.getID(), MARK_CLOSE);
			error = "busy".equals(r) ? "A realm is already open." : "Realms aren't available here.";
			return false;
		}
		hosting = true;
		isPublic = makePublic;
		isSecure = secureMode;
		iconSent = false;
		WorldIcon.reset();
		lastInfo = 0L;
		code = "";
		error = "";
		return true;
	}

	public static void stop() {
		if (!hosting) return;
		for (String ch : streams.keySet()) {
			SingleplayerServerController.sendIPCPacket(new IPCPacket0CPlayerChannel(ch, false));
		}
		streams.clear();
		EaglercraftOnlineNet.call("__eaglercraftOnlineRealmStop", "");
		hosting = false;
		code = "";
		restore();
	}

	private static void restore() {
		Minecraft mc = Minecraft.getMinecraft();
		int gm = mc.playerController != null ? mc.playerController.getCurrentGameType().getID() : 0;
		if (SingleplayerServerController.isWorldRunning()) configure(gm, MARK_CLOSE);
	}

	/**
	 * Every frame while hosting (not only every 50 ms tick): realm players' packets move both ways as soon as
	 * they arrive, which takes up to ~100 ms off their ping.
	 */
	public static void frame() {
		if (!hosting) return;
		if (isPublic && !iconSent) WorldIcon.maybeCapture();
		tick();
	}

	/** Hub events in, players' packets to the integrated server. */
	public static void tick() {
		if (!hosting) return;
		if (!SingleplayerServerController.isWorldRunning()) {
			stop();
			return;
		}
		String ev = EaglercraftOnlineNet.call("__eaglercraftOnlineRealmPoll", "");
		if (ev != null && !ev.isEmpty()) {
			for (String line : ev.split("\n")) {
				String[] p = line.split("\t", 3);
				switch (p[0]) {
				case "code":
					code = p.length > 1 ? p[1] : "";
					break;
				case "error":
					error = p.length > 1 ? p[1] : "Realm closed.";
					hosting = false;
					for (String ch : streams.keySet()) {
						SingleplayerServerController.sendIPCPacket(new IPCPacket0CPlayerChannel(ch, false));
					}
					streams.clear();
					EaglercraftOnlineNet.call("__eaglercraftOnlineRealmStop", "");
					restore();
					return;
				case "open": {
					String ch = PREFIX + p[1];
					streams.put(ch, new Stream(p[1]));
					SingleplayerServerController.sendIPCPacket(new IPCPacket0CPlayerChannel(ch, true));
					break;
				}
				case "close": {
					String ch = PREFIX + p[1];
					if (streams.remove(ch) != null) SingleplayerServerController.sendIPCPacket(new IPCPacket0CPlayerChannel(ch, false));
					break;
				}
				case "data": {
					Stream s = streams.get(PREFIX + p[1]);
					if (s != null && p.length > 2) fromPlayer(PREFIX + p[1], s, Base64.decode(p[2]));
					break;
				}
				}
			}
		}
		long now = System.currentTimeMillis();
		if (!code.isEmpty() && now - lastInfo >= 5000L) { // only once the hub has answered (the tunnel is open)
			lastInfo = now;
			String icon = iconSent || !isPublic ? "" : worldIcon();
			if (!icon.isEmpty()) iconSent = true;
			EaglercraftOnlineNet.call("__eaglercraftOnlineRealmInfo", players() + (icon.isEmpty() ? "" : "|" + icon));
		}
	}

	private static void toServer(String ch, byte[] pkt) {
		int left = pkt.length, at = 0;
		do {
			int n = Math.min(left, FRAG);
			byte[] f = new byte[n + 1];
			f[0] = (byte) (left - n == 0 ? 0 : 1);
			System.arraycopy(pkt, at, f, 1, n);
			ClientPlatformSingleplayer.sendPacket(new IPCPacketData(ch, f));
			at += n;
			left -= n;
		} while (left > 0);
	}

	/** Java stream bytes -> whole packets -> the server's channel framing ([0] packet, or [1] fragments then [0]). */
	private static void fromPlayer(String ch, Stream s, byte[] data) {
		byte[] b = new byte[s.buf.length + data.length];
		System.arraycopy(s.buf, 0, b, 0, s.buf.length);
		System.arraycopy(data, 0, b, s.buf.length, data.length);
		int o = 0;
		for (;;) {
			int len = 0, shift = 0, i = o;
			boolean ok = false;
			while (i < b.length && shift < 35) {
				int x = b[i++] & 0xFF;
				len |= (x & 0x7F) << shift;
				shift += 7;
				if ((x & 0x80) == 0) {
					ok = true;
					break;
				}
			}
			if (!ok || len < 0 || len > 2097152) break;
			if (i + len > b.length) break;
			if (s.loginStage == 0) {
				// Player channels start in the login state (EaglerIntegratedServerWorker.startPlayerConnnection):
				// the player's own handshake is dropped
				s.loginStage = 1;
				o = i + len;
				continue;
			}
			if (s.loginStage == 1) {
				// The integrated server's Login Start also carries an Eaglercraft skin: add a default preset skin
				s.loginStage = 2;
				toServer(ch, loginStart(b, i, len));
				o = i + len;
				continue;
			}
			byte[] pkt = new byte[len];
			System.arraycopy(b, i, pkt, 0, len);
			toServer(ch, pkt);
			o = i + len;
		}
		s.buf = new byte[b.length - o];
		System.arraycopy(b, o, s.buf, 0, s.buf.length);
	}

	/** Login Start with a name that can't take over the host's player, plus a default preset skin. */
	private static byte[] loginStart(byte[] b, int at, int len) {
		String name = "Player";
		try {
			int p = at + 1, n = 0, shift = 0, x;
			do {
				x = b[p++] & 0xFF;
				n |= (x & 0x7F) << shift;
				shift += 7;
			} while ((x & 0x80) != 0 && shift < 35);
			name = new String(b, p, Math.min(n, at + len - p), java.nio.charset.StandardCharsets.UTF_8);
		} catch (Throwable t) {
		}
		name = name.replaceAll("[^A-Za-z0-9_]", "");
		if (name.isEmpty()) name = "Player";
		if (name.length() > 16) name = name.substring(0, 16);
		Minecraft mc = Minecraft.getMinecraft();
		String host = mc.getSession() != null ? mc.getSession().getProfile().getName() : null;
		if (host != null && name.equalsIgnoreCase(host)) name = (name.length() > 14 ? name.substring(0, 14) : name) + "_2";
		byte[] nb = name.getBytes(java.nio.charset.StandardCharsets.UTF_8);
		byte[] out = new byte[2 + nb.length + 6];
		out[0] = 0;
		out[1] = (byte) nb.length;
		System.arraycopy(nb, 0, out, 2, nb.length);
		out[2 + nb.length] = 5;
		out[3 + nb.length] = 1;
		out[7 + nb.length] = (byte) ((name.hashCode() & 0x7FFFFFFF) % 2);
		return out;
	}

	/** The server's packet frames for a realm channel -> Java frames to the hub. True if it was a realm channel. */
	public static boolean fromServer(String ch, byte[] data) {
		if (!ch.startsWith(PREFIX)) return false;
		Stream s = streams.get(ch);
		if (s == null || data.length == 0) return true;
		int type = data[0] & 0xFF;
		if (type == 1) {
			s.frags.add(data);
			return true;
		}
		byte[] whole;
		if (!s.frags.isEmpty()) {
			s.frags.add(data);
			int len = 0;
			for (byte[] f : s.frags) len += f.length - 1;
			whole = new byte[len + 1];
			whole[0] = (byte) type;
			int at = 1;
			for (byte[] f : s.frags) {
				System.arraycopy(f, 1, whole, at, f.length - 1);
				at += f.length - 1;
			}
			s.frags.clear();
		} else {
			whole = data;
		}
		byte[] pkt;
		if (type == 2) {
			int n = ((whole[1] & 0xFF) << 24) | ((whole[2] & 0xFF) << 16) | ((whole[3] & 0xFF) << 8) | (whole[4] & 0xFF);
			pkt = new byte[n];
			try {
				EaglerZLIB.inflateFull(whole, 5, whole.length - 5, pkt, 0, n);
			} catch (Throwable t) {
				return true;
			}
		} else {
			pkt = new byte[whole.length - 1];
			System.arraycopy(whole, 1, pkt, 0, pkt.length);
		}
		byte[] frame = new byte[pkt.length + 5];
		int v = pkt.length, p = 0;
		do {
			int x = v & 0x7F;
			v >>>= 7;
			if (v != 0) x |= 0x80;
			frame[p++] = (byte) x;
		} while (v != 0);
		System.arraycopy(pkt, 0, frame, p, pkt.length);
		p += pkt.length;
		EaglercraftOnlineNet.call("__eaglercraftOnlineRealmSend", s.id + "\t" + Base64.encode(frame, 0, p));
		return true;
	}

	/** The server closed a realm player's channel (kick or leave). */
	public static boolean channelClosed(String ch) {
		if (!ch.startsWith(PREFIX)) return false;
		Stream s = streams.remove(ch);
		if (s != null) EaglercraftOnlineNet.call("__eaglercraftOnlineRealmCloseStream", s.id);
		return true;
	}

	/** The world's spawn snapshot, shrunk to 32x32 RGB and base64'd for the public Realms list. Empty if none yet. */
	private static String worldIcon() {
		try {
			byte[] rgb = WorldIcon.current();
			return rgb == null || rgb.length != 32 * 32 * 3 ? "" : Base64.encode(rgb, 0, rgb.length);
		} catch (Throwable t) {
			return "";
		}
	}

	/** Banned names for the host's Players screen (filled by the server's reply to /realm bans). */
	public static List<String> bans = new ArrayList<>();
	public static long bansUpdated = 0L;

	/** The host's chat: hides (and reads) the server's ban list reply. True if it was consumed. */
	public static boolean onChat(IChatComponent c) {
		if (c == null) return false;
		String t = c.getUnformattedText();
		int i = t.indexOf("[eo-realm-bans]");
		if (i < 0) return false;
		String list = t.substring(i + "[eo-realm-bans]".length());
		List<String> b = new ArrayList<>();
		for (String n : list.split(",")) if (!n.trim().isEmpty()) b.add(n.trim());
		bans = b;
		bansUpdated = System.currentTimeMillis();
		return true;
	}

	/** Host tools: sends /realm ... from the host's player (handled by the integrated server, never shown). */
	public static void hostCommand(String cmd) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.thePlayer != null) mc.thePlayer.sendChatMessage("/realm " + cmd);
	}

	/** Address to join a realm by code. */
	public static String joinAddress(String c) {
		String a = EaglercraftOnlineNet.call("__eaglercraftOnlineRealmAddr", c);
		if (a == null || a.isEmpty()) {
			String code = c == null ? "" : c.toLowerCase().replaceAll("[^a-z0-9]", "");
			return code.isEmpty() ? "" : "java://" + code + ".eaglerhost.xyz:25565";
		}
		return a;
	}
}
