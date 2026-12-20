package eaglercraftonline;

import java.util.ArrayList;
import java.util.List;

import net.lax1dude.eaglercraft.v1_8.EagRuntime;
import net.lax1dude.eaglercraft.v1_8.Keyboard;
import net.lax1dude.eaglercraft.v1_8.opengl.GlStateManager;
import net.lax1dude.eaglercraft.v1_8.profile.EaglerProfile;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;

/**
 * Eaglercraft Online: Edit Profile > Sign in with Microsoft (as in 1.14.4). Pick how you play: your Eaglercraft Online
 * profile (name and skin from Edit Profile), Java (Microsoft) or Offline. Accounts are shared with the launcher and
 * every version, and there is no sign out.
 */
public class AccountsScreen extends GuiScreen {
	private final GuiScreen parent;
	private List<String[]> accounts = new ArrayList<>();
	private String note = "";
	private int noteColor = 0xA0A0A0;
	private boolean launcherMode;

	public AccountsScreen(GuiScreen parent) {
		this.parent = parent;
	}

	static String kindName(String k) {
		if ("java".equals(k)) return "Java";
		if ("offline".equals(k)) return "Offline";
		return "Eaglercraft Online profile";
	}

	public void initGui() {
		this.buttonList.clear();
		this.accounts = EaglercraftOnlineAccounts.list();
		int cx = this.width / 2;
		this.launcherMode = EaglercraftOnlineAccounts.inLauncher();
		if (this.launcherMode) {
			// inside the launcher, the account is picked on its Accounts page and comes to the game from there
			this.buttonList.add(new GuiButton(10, cx - 100, this.height / 2 + 4, 200, 20, "Open Accounts in the launcher"));
			this.buttonList.add(new GuiButton(0, cx - 100, this.height - 26, 200, 20, I18n.format("gui.done")));
			return;
		}
		int y = 46;
		this.buttonList.add(new GuiButton(1, cx - 100, y, 200, 20, "Use my Eaglercraft Online profile"));
		this.buttonList.add(new GuiButton(2, cx - 100, y + 24, 200, 20, "Login with Java"));
		this.buttonList.add(new GuiButton(3, cx - 100, y + 48, 200, 20, "Login with Offline"));
		int ay = y + 84;
		int shown = 0;
		for (String[] a : this.accounts) {
			if (ay + 20 > this.height - 30 || shown >= 6) break;
			boolean on = "1".equals(a[3]);
			this.buttonList.add(new GuiButton(100 + shown, cx - 100, ay, 200, 20, (on ? "\u00a7a" : "") + a[2] + " \u00a77(" + kindName(a[1]) + ")"));
			ay += 22;
			++shown;
		}
		this.buttonList.add(new GuiButton(0, cx - 100, this.height - 26, 200, 20, I18n.format("gui.done")));
	}

	protected void actionPerformed(GuiButton b) {
		switch (b.id) {
		case 0:
			this.mc.displayGuiScreen(this.parent);
			return;
		case 10:
			EaglercraftOnlineAccounts.openLauncherAccounts();
			return;
		case 1:
			EaglercraftOnlineAccounts.use("default");
			EaglercraftOnlineAccounts.applyName();
			this.done("Using your Eaglercraft Online profile name and skin");
			return;
		case 2:
			this.mc.displayGuiScreen(new SignInScreen(this, "java"));
			return;
		case 3:
			this.mc.displayGuiScreen(new OfflineScreen(this));
			return;
		default:
			int i = b.id - 100;
			if (i >= 0 && i < this.accounts.size()) {
				String[] a = this.accounts.get(i);
				EaglercraftOnlineAccounts.use(a[0]);
				EaglercraftOnlineAccounts.applyName();
				this.done("Playing as " + a[2]);
			}
		}
	}

	void done(String msg) {
		this.note = msg;
		this.noteColor = 0x55FF55;
		this.initGui();
	}

	public void drawScreen(int mx, int my, float pt) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj, "Accounts", this.width / 2, 12, 0xFFFFFF);
		String[] a = EaglercraftOnlineAccounts.active();
		if (this.launcherMode) {
			String who = "default".equals(a[0]) || a[1] == null || a[1].isEmpty() ? "Playing with your Eaglercraft Online profile" : "Playing as " + a[1] + " (" + kindName(a[0]) + ")";
			this.drawCenteredString(this.fontRendererObj, who, this.width / 2, this.height / 2 - 34, 0xB070C0);
			this.drawCenteredString(this.fontRendererObj, "\u00a77Your account is chosen on the launcher's Accounts page.", this.width / 2, this.height / 2 - 18, 0xFFFFFF);
			super.drawScreen(mx, my, pt);
			return;
		}
		String who = "default".equals(a[0]) ? "Playing with your Eaglercraft Online profile" : "Playing as " + a[1] + " (" + kindName(a[0]) + ")";
		this.drawCenteredString(this.fontRendererObj, who, this.width / 2, 28, 0xB070C0);
		if (!this.accounts.isEmpty()) {
			this.drawCenteredString(this.fontRendererObj, "\u00a77Your accounts", this.width / 2, 46 + 72, 0xFFFFFF);
		}
		if (!this.note.isEmpty()) {
			this.drawCenteredString(this.fontRendererObj, this.note, this.width / 2, this.height - 40, this.noteColor);
		}
		super.drawScreen(mx, my, pt);
	}

	/** microsoft.com/link with a code. */
	public static class SignInScreen extends GuiScreen {
		private final AccountsScreen parent;
		private final String kind;
		private String[] st = new String[] { "busy", "", "", "Getting a code from Microsoft...", "" };
		private boolean opened;

		public SignInScreen(AccountsScreen parent, String kind) {
			this.parent = parent;
			this.kind = kind;
		}

		public void initGui() {
			this.buttonList.clear();
			if (!this.opened) {
				EaglercraftOnlineAccounts.start(this.kind);
				this.opened = true;
			}
			int cx = this.width / 2, cy = this.height / 2;
			this.buttonList.add(new GuiButton(1, cx - 100, cy + 18, 200, 20, "Open microsoft.com/link"));
			this.buttonList.add(new GuiButton(2, cx - 100, cy + 42, 98, 20, "Copy code"));
			this.buttonList.add(new GuiButton(3, cx + 2, cy + 42, 98, 20, I18n.format("gui.cancel")));
		}

		protected void actionPerformed(GuiButton b) {
			switch (b.id) {
			case 1:
				if ("wait".equals(this.st[0])) {
					EagRuntime.openLink(this.st[2] + (this.st[2].contains("?") ? "&" : "?") + "otc=" + this.st[1]);
				}
				break;
			case 2:
				if ("wait".equals(this.st[0])) GuiScreen.setClipboardString(this.st[1]);
				break;
			case 3:
				EaglercraftOnlineAccounts.cancel();
				this.mc.displayGuiScreen(this.parent);
				break;
			}
		}

		protected void keyTyped(char c, int key) {
			if (key == 1) {
				EaglercraftOnlineAccounts.cancel();
				this.mc.displayGuiScreen(this.parent);
			}
		}

		public void updateScreen() {
			this.st = EaglercraftOnlineAccounts.state();
			if ("done".equals(this.st[0])) {
				EaglercraftOnlineAccounts.cancel();
				EaglercraftOnlineAccounts.applyName();
				this.mc.displayGuiScreen(this.parent);
				this.parent.done("Signed in as " + this.st[4] + " (" + kindName(this.kind) + ")");
			}
		}

		public void drawScreen(int mx, int my, float pt) {
			this.drawDefaultBackground();
			int cx = this.width / 2, cy = this.height / 2;
			this.drawCenteredString(this.fontRendererObj, "Login with " + kindName(this.kind), cx, cy - 66, 0xFFFFFF);
			if ("wait".equals(this.st[0])) {
				this.drawCenteredString(this.fontRendererObj, "Go to \u00a7fmicrosoft.com/link\u00a77 and enter this code:", cx, cy - 46, 0xA0A0A0);
				int w = this.fontRendererObj.getStringWidth(this.st[1]) * 2 + 24;
				Gui.drawRect(cx - w / 2, cy - 32, cx + w / 2, cy + 4, 0xFF7B4DFF);
				Gui.drawRect(cx - w / 2 + 1, cy - 31, cx + w / 2 - 1, cy + 3, 0xE0202028);
				GlStateManager.pushMatrix();
				GlStateManager.translate((float) cx, (float) (cy - 22), 0.0F);
				GlStateManager.scale(2.0F, 2.0F, 1.0F);
				this.drawCenteredString(this.fontRendererObj, this.st[1], 0, 0, 0xFFFFFF);
				GlStateManager.popMatrix();
				this.drawCenteredString(this.fontRendererObj, "\u00a78This continues by itself once you've signed in", cx, cy + 68, 0xFFFFFF);
			} else if ("error".equals(this.st[0])) {
				this.drawCenteredString(this.fontRendererObj, this.st[3], cx, cy - 30, 0xFF5555);
			} else {
				this.drawCenteredString(this.fontRendererObj, this.st[3].isEmpty() ? "Please wait..." : this.st[3], cx, cy - 30, 0xA0A0A0);
			}
			super.drawScreen(mx, my, pt);
		}
	}

	public static class OfflineScreen extends GuiScreen {
		private final AccountsScreen parent;
		private GuiTextField field;
		private String error = "";

		public OfflineScreen(AccountsScreen parent) {
			this.parent = parent;
		}

		public void initGui() {
			Keyboard.enableRepeatEvents(true);
			this.buttonList.clear();
			int cx = this.width / 2, cy = this.height / 2;
			String old = this.field != null ? this.field.getText() : EaglerProfile.getName();
			this.field = new GuiTextField(0, this.fontRendererObj, cx - 100, cy - 20, 200, 20);
			this.field.setMaxStringLength(16);
			this.field.setText(old);
			this.field.setFocused(true);
			this.buttonList.add(new GuiButton(1, cx - 100, cy + 10, 98, 20, "Use"));
			this.buttonList.add(new GuiButton(2, cx + 2, cy + 10, 98, 20, I18n.format("gui.cancel")));
		}

		private void save() {
			if (!EaglercraftOnlineAccounts.useOffline(this.field.getText().trim())) {
				this.error = "3 to 16 letters, numbers or _";
				return;
			}
			EaglercraftOnlineAccounts.applyName();
			this.mc.displayGuiScreen(this.parent);
			this.parent.done("Playing offline as " + this.field.getText().trim());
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
			this.drawCenteredString(this.fontRendererObj, "Login with Offline", this.width / 2, this.height / 2 - 50, 0xFFFFFF);
			this.drawCenteredString(this.fontRendererObj, "\u00a77Cracked servers only. Premium servers need Java.", this.width / 2, this.height / 2 - 36, 0xFFFFFF);
			this.field.drawTextBox();
			if (!this.error.isEmpty()) this.drawCenteredString(this.fontRendererObj, this.error, this.width / 2, this.height / 2 + 36, 0xFF5555);
			super.drawScreen(mx, my, pt);
		}
	}
}
