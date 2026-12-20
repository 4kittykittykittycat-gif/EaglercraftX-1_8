package eaglercraftonline;

import net.lax1dude.eaglercraft.v1_8.opengl.GlStateManager;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;

/** Pause menu > Realms (was Open to LAN): open this world as a Private (code) or Public (listed) realm. */
public class RealmHostScreen extends GuiScreen {
	private final GuiScreen parent;
	private boolean wasHosting;

	public RealmHostScreen(GuiScreen parent) {
		this.parent = parent;
	}

	public void initGui() {
		this.buttonList.clear();
		this.wasHosting = RealmHost.isHosting();
		int cx = this.width / 2, cy = this.height / 2;
		if (RealmHost.isHosting()) {
			this.buttonList.add(new GuiButton(1, cx - 100, cy + 24, 98, 20, "Copy Code"));
			this.buttonList.add(new GuiButton(2, cx + 2, cy + 24, 98, 20, "Close Realm"));
			this.buttonList.add(new GuiButton(3, cx - 100, cy + 48, 200, 20, "Players & Bans"));
		} else {
			this.buttonList.add(new GuiButton(4, cx - 100, cy - 30, 200, 20, secureLabel()));
			this.buttonList.add(new GuiButton(5, cx - 100, cy + 14, 98, 20, "Private"));
			this.buttonList.add(new GuiButton(6, cx + 2, cy + 14, 98, 20, "Public"));
		}
		int doneY = this.height / 4 + 120 + 24 > this.height - 26 ? this.height - 26 : this.height / 4 + 144;
		this.buttonList.add(new GuiButton(0, cx - 100, doneY, 200, 20, I18n.format("gui.done")));
	}

	private static String secureLabel() {
		return "Secure Mode: " + (RealmHost.secureChoice ? "\u00a7aON" : "\u00a7cOFF");
	}

	protected void actionPerformed(GuiButton b) {
		switch (b.id) {
		case 0:
			this.mc.displayGuiScreen(this.parent);
			break;
		case 1:
			GuiScreen.setClipboardString(RealmHost.getCode().toLowerCase() + ".eaglerhost.xyz");
			break;
		case 2:
			RealmHost.stop();
			this.initGui();
			break;
		case 3:
			this.mc.displayGuiScreen(new RealmPlayersScreen(this));
			break;
		case 4:
			RealmHost.secureChoice = !RealmHost.secureChoice;
			b.displayString = secureLabel();
			break;
		case 5:
			RealmHost.start(false, RealmHost.secureChoice);
			this.initGui();
			break;
		case 6:
			RealmHost.start(true, RealmHost.secureChoice);
			this.initGui();
			break;
		}
	}

	public void updateScreen() {
		if (RealmHost.isHosting() != this.wasHosting) this.initGui();
	}

	public void drawScreen(int mx, int my, float pt) {
		this.drawDefaultBackground();
		int cx = this.width / 2, cy = this.height / 2;
		this.drawCenteredString(this.fontRendererObj, "Realms", cx, 20, 0xFFFFFF);
		if (RealmHost.isHosting()) {
			String code = RealmHost.getCode();
			this.drawCenteredString(this.fontRendererObj, RealmHost.isSecure() ? "\u00a7aSecure Mode on \u00a77- players must /register or /login" : "\u00a7eSecure Mode off", cx, cy - 66, 0xFFFFFF);
			this.drawCenteredString(this.fontRendererObj, RealmHost.isPublic() ? "\u00a7aPublic realm \u00a77- anyone can find it in Realms" : "\u00a7ePrivate realm \u00a77- only people with the code can join", cx, cy - 52, 0xFFFFFF);
			if (code.isEmpty()) {
				this.drawCenteredString(this.fontRendererObj, "\u00a77Opening...", cx, cy - 22, 0xFFFFFF);
			} else {
				GlStateManager.pushMatrix();
				GlStateManager.translate((float) cx, (float) (cy - 30), 0.0F);
				GlStateManager.scale(3.0F, 3.0F, 1.0F);
				this.drawCenteredString(this.fontRendererObj, code.toLowerCase(), 0, 0, 0xFFFFFF);
				GlStateManager.popMatrix();
			}
			this.drawCenteredString(this.fontRendererObj, "\u00a77Players: \u00a7f" + RealmHost.players() + "\u00a77   Any version can join, Java too: \u00a7f" + (code.isEmpty() ? "..." : code.toLowerCase() + ".eaglerhost.xyz"), cx, cy + 4, 0xFFFFFF);
		} else {
			this.drawCenteredString(this.fontRendererObj, "Let friends on any version join this world", cx, cy - 70, 0xFFFFFF);
			this.drawCenteredString(this.fontRendererObj, "\u00a77Private: share a code.   Public: listed in everyone's Realms.", cx, cy - 56, 0xFFFFFF);
			this.drawCenteredString(this.fontRendererObj, RealmHost.secureChoice
					? "\u00a77Players /register once, then /login each time. Accounts stay with this world."
					: "\u00a7eAnyone can join as any name. Turn Secure Mode on for public realms.", cx, cy - 6, 0xFFFFFF);
			if (!RealmHost.getError().isEmpty()) this.drawCenteredString(this.fontRendererObj, "\u00a7c" + RealmHost.getError(), cx, cy + 42, 0xFFFFFF);
		}
		super.drawScreen(mx, my, pt);
	}
}
