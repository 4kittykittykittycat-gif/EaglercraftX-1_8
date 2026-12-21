package eaglercraftonline;

import java.util.List;

import net.lax1dude.eaglercraft.v1_8.Keyboard;
import net.lax1dude.eaglercraft.v1_8.sp.gui.GuiScreenLANInfo;
import net.lax1dude.eaglercraft.v1_8.sp.gui.GuiScreenLANNotSupported;
import net.lax1dude.eaglercraft.v1_8.sp.gui.GuiScreenRelay;
import net.lax1dude.eaglercraft.v1_8.sp.lan.LANServerController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;

/**
 * Multiplayer > Regions, ported from 1.14.4. Picks the Wisp server that Java servers are joined through (shared with
 * every version by localStorage eaglercraftonline.wisp.url). LAN Relays... opens the stock relay screen.
 */
public class RegionsScreen extends GuiScreen {
	static final int CARD_W = 260;
	static final int CARD_H = 37;
	private final GuiScreen parent;
	private List<String[]> regions;
	private int refreshTicks;

	public RegionsScreen(GuiScreen parent) {
		this.parent = parent;
	}

	static String norm(String u) {
		String s = u == null ? "" : u.trim().toLowerCase();
		while (s.endsWith("/")) {
			s = s.substring(0, s.length() - 1);
		}
		return s;
	}

	static boolean isCurrent(String url) {
		return norm(url).equals(norm(EaglercraftOnlineNet.currentWisp()));
	}

	/** Name of the region in use, or "Custom Wisp". */
	public static String currentName() {
		String cur = EaglercraftOnlineNet.currentWisp();
		for (String[] r : EaglercraftOnlineNet.regions()) {
			if (norm(r[2]).equals(norm(cur))) {
				return r[1];
			}
		}
		return "Custom Wisp";
	}

	/** Small US flag, 14x8. */
	public static void drawFlag(int x, int y) {
		for (int i = 0; i < 8; ++i) {
			Gui.drawRect(x, y + i, x + 14, y + i + 1, (i & 1) == 0 ? 0xFFD03030 : 0xFFFFFFFF);
		}
		Gui.drawRect(x, y, x + 6, y + 4, 0xFF3C3B6E);
	}

	/** Small globe, 10x10. */
	public static void drawGlobe(int x, int y) {
		Gui.drawRect(x + 2, y, x + 8, y + 10, 0xFF3D8BE0);
		Gui.drawRect(x, y + 2, x + 10, y + 8, 0xFF3D8BE0);
		Gui.drawRect(x + 1, y + 1, x + 9, y + 9, 0xFF3D8BE0);
		Gui.drawRect(x + 2, y + 2, x + 5, y + 5, 0xFF4CC36A);
		Gui.drawRect(x + 5, y + 5, x + 8, y + 8, 0xFF4CC36A);
	}

	/** The Regions chip in the Multiplayer screen's top-left corner, as in 1.14.4. */
	public static boolean overChip(int mx, int my) {
		return mx >= 4 && mx < 146 && my >= 3 && my < 31;
	}

	public static void drawChip(GuiScreen s, int mx, int my) {
		Minecraft mc = Minecraft.getMinecraft();
		boolean hover = overChip(mx, my);
		Gui.drawRect(4, 3, 146, 31, hover ? 0xFFC8C8D8 : 0xFF6A6A7A);
		Gui.drawRect(5, 4, 145, 30, 0xD0202028);
		Gui.drawRect(4, 3, 6, 31, 0xFF7B4DFF);
		drawGlobe(11, 12);
		s.drawString(mc.fontRendererObj, "Regions", 27, 6, 0xA0A0A0);
		drawFlag(27, 18);
		s.drawString(mc.fontRendererObj, currentName(), 44, 18, 0xFFFFFF);
	}

	public static void click() {
		Minecraft.getMinecraft().getSoundHandler()
				.playSound(PositionedSoundRecord.create(new ResourceLocation("gui.button.press"), 1.0F));
	}

	private int cardX() {
		return this.width / 2 - CARD_W / 2;
	}

	private int cardY(int i) {
		return 56 + i * (CARD_H + 7);
	}

	public void initGui() {
		this.buttonList.clear();
		this.regions = EaglercraftOnlineNet.regions();
		int cx = this.width / 2;
		this.buttonList.add(new GuiButton(1, cx - 154, this.height - 52, 150, 20, "Custom Wisp..."));
		this.buttonList.add(new GuiButton(2, cx + 4, this.height - 52, 150, 20, "LAN Relays..."));
		this.buttonList.add(new GuiButton(0, cx - 100, this.height - 28, 200, 20, I18n.format("gui.done")));
	}

	protected void actionPerformed(GuiButton b) {
		if (b.id == 0) {
			this.mc.displayGuiScreen(this.parent);
		} else if (b.id == 1) {
			this.mc.displayGuiScreen(new CustomWispScreen(this));
		} else if (b.id == 2) {
			if (LANServerController.supported()) {
				this.mc.displayGuiScreen(GuiScreenLANInfo.showLANInfoScreen(new GuiScreenRelay(this)));
			} else {
				this.mc.displayGuiScreen(new GuiScreenLANNotSupported(this));
			}
		}
	}

	public void updateScreen() {
		if (++this.refreshTicks % 40 == 0) {
			this.regions = EaglercraftOnlineNet.regions();
		}
	}

	protected void mouseClicked(int mx, int my, int button) {
		if (button == 0) {
			for (int i = 0; i < this.regions.size(); ++i) {
				int x = cardX(), y = cardY(i);
				if (mx >= x && mx < x + CARD_W && my >= y && my < y + CARD_H) {
					EaglercraftOnlineNet.setWisp(this.regions.get(i)[2]);
					click();
					return;
				}
			}
		}
		super.mouseClicked(mx, my, button);
	}

	protected void keyTyped(char c, int key) {
		if (key == 1) {
			this.mc.displayGuiScreen(this.parent);
			return;
		}
		super.keyTyped(c, key);
	}

	public void drawScreen(int mx, int my, float pt) {
		this.drawDefaultBackground();
		String t = "Regions";
		int tw = this.fontRendererObj.getStringWidth(t) + 14;
		drawGlobe(this.width / 2 - tw / 2, 14);
		this.drawString(this.fontRendererObj, t, this.width / 2 - tw / 2 + 14, 15, 0xFFFFFF);
		this.drawCenteredString(this.fontRendererObj,
				"Java servers connect through this region. Pick the one closest to you.", this.width / 2, 31, 0xA0A0A0);
		for (int i = 0; i < this.regions.size(); ++i) {
			String[] r = this.regions.get(i);
			int x = cardX(), y = cardY(i);
			boolean sel = isCurrent(r[2]);
			boolean hover = mx >= x && mx < x + CARD_W && my >= y && my < y + CARD_H;
			int border = sel ? 0xFF3CCB7F : (hover ? 0xFFC8C8D8 : 0xFF8A8A9A);
			Gui.drawRect(x, y, x + CARD_W, y + CARD_H, border);
			Gui.drawRect(x + 1, y + 1, x + CARD_W - 1, y + CARD_H - 1, 0xC0302838);
			if (!sel) {
				Gui.drawRect(x, y, x + 2, y + CARD_H, 0xFF7B4DFF);
			}
			drawFlag(x + 11, y + 9);
			this.drawString(this.fontRendererObj, r[1], x + 33, y + 8, 0xFFFFFF);
			this.drawString(this.fontRendererObj, "United States  \u00b7  Wisp", x + 33, y + 22, 0x9A9AAA);
			String players = ("-".equals(r[3]) ? "\u2013" : r[3]) + " players today";
			int pw = this.fontRendererObj.getStringWidth(players);
			this.drawString(this.fontRendererObj, players, x + CARD_W - 10 - pw, y + 22, 0x9A9AAA);
			Gui.drawRect(x + CARD_W - 10 - pw - 8, y + 24, x + CARD_W - 10 - pw - 4, y + 28, 0xFF8A8AAA);
			if (sel) {
				String s = "Selected";
				this.drawString(this.fontRendererObj, s, x + CARD_W - 10 - this.fontRendererObj.getStringWidth(s), y + 8,
						0x3CCB7F);
			}
		}
		super.drawScreen(mx, my, pt);
	}

	/** Custom Wisp... : any wss:// Wisp server. */
	public static class CustomWispScreen extends GuiScreen {
		private final GuiScreen parent;
		private GuiTextField field;
		private String error = "";

		public CustomWispScreen(GuiScreen parent) {
			this.parent = parent;
		}

		private static boolean isCustom() {
			String cur = EaglercraftOnlineNet.currentWisp();
			for (String[] r : EaglercraftOnlineNet.regions()) {
				if (norm(r[2]).equals(norm(cur))) {
					return false;
				}
			}
			return true;
		}

		public void initGui() {
			Keyboard.enableRepeatEvents(true);
			this.buttonList.clear();
			int cx = this.width / 2, cy = this.height / 2;
			String old = this.field != null ? this.field.getText()
					: (isCustom() ? EaglercraftOnlineNet.currentWisp() : "wss://");
			this.field = new GuiTextField(0, this.fontRendererObj, cx - 150, cy - 20, 300, 20);
			this.field.setMaxStringLength(256);
			this.field.setText(old);
			this.field.setFocused(true);
			this.buttonList.add(new GuiButton(1, cx - 154, cy + 20, 150, 20, "Use"));
			this.buttonList.add(new GuiButton(2, cx + 4, cy + 20, 150, 20, I18n.format("gui.cancel")));
		}

		private void save() {
			String u = this.field.getText().trim();
			String lc = u.toLowerCase();
			if (!(lc.startsWith("wss://") || lc.startsWith("ws://")) || u.length() < 8) {
				this.error = "A Wisp server starts with wss://";
				return;
			}
			EaglercraftOnlineNet.setWisp(u);
			this.mc.displayGuiScreen(this.parent);
		}

		protected void actionPerformed(GuiButton b) {
			if (b.id == 1) this.save();
			else if (b.id == 2) this.mc.displayGuiScreen(this.parent);
		}

		protected void keyTyped(char c, int key) {
			if (key == 28 || key == 156) {
				this.save();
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
		}

		public void onGuiClosed() {
			Keyboard.enableRepeatEvents(false);
		}

		public boolean blockPTTKey() {
			return this.field.isFocused();
		}

		public void drawScreen(int mx, int my, float pt) {
			this.drawDefaultBackground();
			this.drawCenteredString(this.fontRendererObj, "Custom Wisp", this.width / 2, this.height / 2 - 60, 0xFFFFFF);
			this.drawCenteredString(this.fontRendererObj, "Java servers will connect through this Wisp server.",
					this.width / 2, this.height / 2 - 44, 0xA0A0A0);
			this.field.drawTextBox();
			if (!this.error.isEmpty()) {
				this.drawCenteredString(this.fontRendererObj, this.error, this.width / 2, this.height / 2 + 6, 0xFF5555);
			}
			super.drawScreen(mx, my, pt);
		}
	}
}
