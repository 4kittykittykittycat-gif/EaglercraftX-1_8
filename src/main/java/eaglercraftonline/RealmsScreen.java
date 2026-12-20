package eaglercraftonline;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.lax1dude.eaglercraft.v1_8.Keyboard;
import net.lax1dude.eaglercraft.v1_8.opengl.GlStateManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSlot;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.multiplayer.GuiConnecting;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;

/** Main menu > Realms: join with a code, or pick a public realm. Realms only show a code, never a world name. */
public class RealmsScreen extends GuiScreen {
	private final GuiScreen parent;
	private RealmList list;
	private GuiButton joinButton;
	private String lastText = null;
	private int refresh = 0;
	private final List<Entry> entries = new ArrayList<>();
	private int selected = -1;

	public RealmsScreen(GuiScreen parent) {
		this.parent = parent;
	}

	static String modeName(String m) {
		if (m == null || m.isEmpty()) return "Survival";
		return Character.toUpperCase(m.charAt(0)) + m.substring(1);
	}

	public void initGui() {
		this.buttonList.clear();
		this.list = new RealmList(this.mc, this.width, this.height, 48, this.height - 64, 36);
		int cx = this.width / 2;
		this.buttonList.add(this.joinButton = new GuiButton(1, cx - 154, this.height - 52, 150, 20, "Join Realm"));
		this.buttonList.add(new GuiButton(2, cx + 4, this.height - 52, 150, 20, "Join with Code"));
		this.buttonList.add(new GuiButton(3, cx - 154, this.height - 28, 150, 20, I18n.format("selectServer.refresh")));
		this.buttonList.add(new GuiButton(4, cx + 4, this.height - 28, 150, 20, I18n.format("gui.back")));
		this.lastText = null;
		this.reload();
	}

	protected void actionPerformed(GuiButton b) {
		switch (b.id) {
		case 1:
			this.joinSelected();
			break;
		case 2:
			this.mc.displayGuiScreen(new CodeScreen(this));
			break;
		case 3:
			this.lastText = null;
			this.refresh = 0;
			EaglercraftOnlineNet.call("__eaglercraftOnlineRealmList", "");
			break;
		case 4:
			this.mc.displayGuiScreen(this.parent);
			break;
		}
	}

	private void reload() {
		String t = EaglercraftOnlineNet.call("__eaglercraftOnlineRealmList", "");
		if (t == null) t = "";
		if (t.equals(this.lastText)) return;
		this.lastText = t;
		String sel = this.selected >= 0 && this.selected < this.entries.size() ? this.entries.get(this.selected).code : null;
		this.entries.clear();
		this.selected = -1;
		for (String line : t.split("\n")) {
			String[] p = line.split("\t", -1);
			if (p.length >= 5 && !p[0].isEmpty()) {
				Entry e = new Entry(p[0], p[1], p[2], p[3], p[4], p.length > 5 && "1".equals(p[5]), p.length > 6 ? p[6] : "");
				if (p[0].equals(sel)) this.selected = this.entries.size();
				this.entries.add(e);
			}
		}
	}

	void joinSelected() {
		if (this.selected >= 0 && this.selected < this.entries.size()) join(this.mc, this, this.entries.get(this.selected).code);
	}

	static void join(Minecraft mc, GuiScreen back, String code) {
		String addr = RealmHost.joinAddress(code);
		if (addr.isEmpty()) return;
		mc.displayGuiScreen(new GuiConnecting(back, mc, new ServerData("Realm " + code.toLowerCase(), addr, false)));
	}

	public void updateScreen() {
		if (++this.refresh % 20 == 0) this.reload();
		this.joinButton.enabled = this.selected >= 0 && this.selected < this.entries.size();
	}

	public void handleMouseInput() throws IOException {
		super.handleMouseInput();
		this.list.handleMouseInput();
	}

	public void handleTouchInput() throws IOException {
		super.handleTouchInput();
		this.list.handleTouchInput();
	}

	public void drawScreen(int mx, int my, float pt) {
		this.drawDefaultBackground();
		this.list.drawScreen(mx, my, pt);
		this.drawCenteredString(this.fontRendererObj, "Realms", this.width / 2, 14, 0xFFFFFF);
		this.drawCenteredString(this.fontRendererObj, "\u00a77Public realms from every version. Open your own from a world's pause menu.", this.width / 2, 28, 0xFFFFFF);
		if (this.entries.isEmpty()) {
			this.drawCenteredString(this.fontRendererObj, "No public realms right now", this.width / 2, this.height / 2 - 16, 0xFFFFFF);
			this.drawCenteredString(this.fontRendererObj, "\u00a77Got a code? Use Join with Code.", this.width / 2, this.height / 2, 0xFFFFFF);
		}
		super.drawScreen(mx, my, pt);
	}

	private static final Map<String, ResourceLocation> ICONS = new HashMap<>();

	/** The realm's world picture (32x32 RGB, base64) as a texture, cached per code+picture. Null if none. */
	static ResourceLocation iconTexture(String code, String b64) {
		if (b64 == null || b64.isEmpty()) return null;
		String key = code + ":" + b64.hashCode();
		ResourceLocation cached = ICONS.get(key);
		if (cached != null) return cached;
		try {
			byte[] px = Base64.decode(b64);
			if (px.length != 32 * 32 * 3) return null;
			DynamicTexture tex = new DynamicTexture(32, 32);
			int[] data = tex.getTextureData();
			for (int i = 0; i < 32 * 32; i++) {
				int o = i * 3;
				data[i] = 0xFF000000 | ((px[o] & 0xFF) << 16) | ((px[o + 1] & 0xFF) << 8) | (px[o + 2] & 0xFF);
			}
			tex.updateDynamicTexture();
			ResourceLocation loc = Minecraft.getMinecraft().getTextureManager().getDynamicTextureLocation("eaglercraftonline_realm_icon", tex);
			ICONS.put(key, loc);
			return loc;
		} catch (Throwable t) {
			return null;
		}
	}

	static void drawLock(int x, int y) {
		Gui.drawRect(x + 21, y + 17, x + 30, y + 18, 0xFF404040);
		Gui.drawRect(x + 22, y + 13, x + 24, y + 18, 0xFF404040);
		Gui.drawRect(x + 27, y + 13, x + 29, y + 18, 0xFF404040);
		Gui.drawRect(x + 22, y + 12, x + 29, y + 14, 0xFF404040);
		Gui.drawRect(x + 20, y + 18, x + 31, y + 27, 0xFF303030);
		Gui.drawRect(x + 21, y + 19, x + 30, y + 26, 0xFFE8B830);
		Gui.drawRect(x + 25, y + 21, x + 26, y + 24, 0xFF6A4A10);
	}

	/** A little world picture (sky, sun, grass, dirt) tinted per realm, with a padlock for Secure realms. */
	static void drawIcon(int x, int y, String code, boolean secure) {
		int h = code.hashCode();
		int[] skies = { 0xFF6FA8FF, 0xFF7FB8F0, 0xFFF0A070, 0xFF8890E8, 0xFF60C0D8 };
		int sky = skies[(h & 0x7FFFFFFF) % skies.length];
		Gui.drawRect(x, y, x + 32, y + 32, 0xFF000000);
		Gui.drawRect(x + 1, y + 1, x + 31, y + 19, sky);
		Gui.drawRect(x + 1, y + 1, x + 31, y + 6, (sky & 0x00FFFFFF) | 0xFF000000 ^ 0x00101010);
		int sx = 5 + ((h >>> 3) & 15);
		Gui.drawRect(x + sx, y + 4, x + sx + 5, y + 9, 0xFFFFF070);
		Gui.drawRect(x + 1, y + 19, x + 31, y + 23, 0xFF5DA832);
		Gui.drawRect(x + 1, y + 23, x + 31, y + 31, 0xFF8B5A2B);
		for (int i = 0; i < 6; i++) {
			int px = 2 + (((h >>> (i * 4)) & 0xF) * 27 / 15), py = 24 + ((h >>> (i * 3 + 2)) & 5);
			Gui.drawRect(x + px, y + py, x + px + 2, y + py + 1, 0xFF6E4520);
		}
		for (int i = 0; i < 5; i++) {
			int gx = 2 + i * 6 + ((h >>> i) & 2);
			Gui.drawRect(x + gx, y + 18, x + gx + 2, y + 19, 0xFF4C8E28);
		}
		if (secure) drawLock(x, y);
	}

	static final class Entry {
		final String code, version, mode, players, max, icon;
		final boolean secure;
		ResourceLocation iconTex = null;
		boolean iconTried = false;

		Entry(String code, String version, String mode, String players, String max, boolean secure, String icon) {
			this.code = code;
			this.version = version;
			this.mode = mode;
			this.players = players;
			this.max = max;
			this.secure = secure;
			this.icon = icon;
		}
	}

	class RealmList extends GuiSlot {
		RealmList(Minecraft mc, int w, int h, int top, int bottom, int slot) {
			super(mc, w, h, top, bottom, slot);
		}

		protected int getSize() {
			return RealmsScreen.this.entries.size();
		}

		protected void elementClicked(int i, boolean doubleClick, int mx, int my) {
			RealmsScreen.this.selected = i;
			if (doubleClick) RealmsScreen.this.joinSelected();
		}

		protected boolean isSelected(int i) {
			return i == RealmsScreen.this.selected;
		}

		protected void drawBackground() {
		}

		public int getListWidth() {
			return 305;
		}

		protected int getScrollBarX() {
			return this.width / 2 + 164;
		}

		protected void drawSlot(int i, int left, int top, int height, int mx, int my) {
			Entry e = RealmsScreen.this.entries.get(i);
			Minecraft mc = RealmsScreen.this.mc;
			if (!e.iconTried) {
				e.iconTried = true;
				e.iconTex = iconTexture(e.code, e.icon);
			}
			if (e.iconTex != null) {
				mc.getTextureManager().bindTexture(e.iconTex);
				GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
				Gui.drawModalRectWithCustomSizedTexture(left, top, 0.0F, 0.0F, 32, 32, 32.0F, 32.0F);
				if (e.secure) drawLock(left, top);
			} else {
				drawIcon(left, top, e.code, e.secure);
			}
			int width = getListWidth() - 4;
			mc.fontRendererObj.drawString("Realm " + e.code.toLowerCase(), left + 35, top + 1, 0xFFFFFF);
			mc.fontRendererObj.drawString("\u00a77" + e.version + "  \u00b7  " + modeName(e.mode), left + 35, top + 12, 0xFFFFFF);
			mc.fontRendererObj.drawString((e.secure ? "\u00a7aSecure \u00a78\u00b7 " : "\u00a76Not secure \u00a78\u00b7 ") + "\u00a78" + e.code.toLowerCase() + ".eaglerhost.xyz", left + 35, top + 23, 0xFFFFFF);
			String pl = "\u00a77" + e.players + "\u00a78/\u00a77" + e.max;
			mc.fontRendererObj.drawString(pl, left + width - 15 - mc.fontRendererObj.getStringWidth(pl), top + 1, 0xFFFFFF);
			Gui.drawRect(left + width - 12, top + 3, left + width - 10, top + 8, 0xFF55FF55);
			Gui.drawRect(left + width - 9, top + 1, left + width - 7, top + 8, 0xFF55FF55);
			Gui.drawRect(left + width - 6, top - 1, left + width - 4, top + 8, 0xFF55FF55);
		}
	}

	/** Join with Code */
	public static class CodeScreen extends GuiScreen {
		private final GuiScreen parent;
		private GuiTextField field;
		private GuiButton join;

		public CodeScreen(GuiScreen parent) {
			this.parent = parent;
		}

		public void initGui() {
			Keyboard.enableRepeatEvents(true);
			this.buttonList.clear();
			int cx = this.width / 2, cy = this.height / 2;
			String old = this.field != null ? this.field.getText() : "";
			this.field = new GuiTextField(0, this.fontRendererObj, cx - 100, cy - 10, 200, 20);
			this.field.setMaxStringLength(30);
			this.field.setText(old);
			this.field.setFocused(true);
			this.buttonList.add(this.join = new GuiButton(1, cx - 100, cy + 22, 98, 20, "Join"));
			this.buttonList.add(new GuiButton(2, cx + 2, cy + 22, 98, 20, I18n.format("gui.cancel")));
		}

		private String code() {
			String t = this.field.getText().toLowerCase().trim();
			int dot = t.indexOf('.');
			if (dot > 0) t = t.substring(0, dot); // accept a pasted foxmap.eaglerhost.xyz too
			return t.replaceAll("[^a-z0-9]", "");
		}

		private void go() {
			if (this.code().length() >= 4) join(this.mc, this.parent, this.code());
		}

		protected void actionPerformed(GuiButton b) {
			if (b.id == 1) this.go();
			else if (b.id == 2) this.mc.displayGuiScreen(this.parent);
		}

		protected void keyTyped(char c, int key) {
			if (key == 28 || key == 156) {
				this.go();
				return;
			}
			if (key == 1) {
				this.mc.displayGuiScreen(this.parent);
				return;
			}
			this.field.textboxKeyTyped(c, key);
		}

		protected void mouseClicked(int mx, int my, int button) {
			super.mouseClicked(mx, my, button);
			this.field.mouseClicked(mx, my, button);
		}

		public void updateScreen() {
			this.field.updateCursorCounter();
			this.join.enabled = this.code().length() >= 4;
		}

		public void onGuiClosed() {
			Keyboard.enableRepeatEvents(false);
		}

		public boolean blockPTTKey() {
			return this.field.isFocused();
		}

		public void drawScreen(int mx, int my, float pt) {
			this.drawDefaultBackground();
			this.drawCenteredString(this.fontRendererObj, "Join with Code", this.width / 2, this.height / 2 - 50, 0xFFFFFF);
			this.drawCenteredString(this.fontRendererObj, "\u00a77Type the code the host shared with you, like foxmap", this.width / 2, this.height / 2 - 34, 0xFFFFFF);
			this.field.drawTextBox();
			super.drawScreen(mx, my, pt);
		}
	}
}
