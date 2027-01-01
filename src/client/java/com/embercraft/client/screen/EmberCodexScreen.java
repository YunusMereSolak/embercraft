package com.embercraft.client.screen;

import com.embercraft.block.ModBlocks;
import com.embercraft.item.ModItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * Interactive two-page illustrated Embercraft Recipe Book (Codex).
 * Supports clickable table of contents, real ItemStack 3x3 crafting grids,
 * ritual/brewing displays, and hover tooltips on every slot.
 */
public class EmberCodexScreen extends Screen {
	private static final int BOOK_W = 286;
	private static final int BOOK_H = 192;

	private final List<CodexPage> pages = buildPages();
	private int pageIndex;
	private int tocPage;
	private final List<HoverSlot> currentHoverSlots = new ArrayList<>();
	private Button prevBtn;
	private Button nextBtn;
	private Button tocBtn;
	private Button tocToggleBtn;
	private final List<Button> chapterButtons = new ArrayList<>();

	public EmberCodexScreen() {
		super(Component.translatable("item.embercraft.ember_codex"));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	protected void init() {
		super.init();
		this.chapterButtons.clear();
		int left = (this.width - BOOK_W) / 2;
		int top = (this.height - BOOK_H) / 2;

		this.prevBtn = this.addRenderableWidget(
			Button.builder(Component.literal("<"), b -> setPage(this.pageIndex - 1))
				.bounds(left + 14, top + BOOK_H - 24, 24, 18).build()
		);
		this.tocBtn = this.addRenderableWidget(
			Button.builder(Component.translatable("codex.embercraft.toc"), b -> setPage(0))
				.bounds(left + BOOK_W / 2 - 36, top + BOOK_H - 24, 72, 18).build()
		);
		this.nextBtn = this.addRenderableWidget(
			Button.builder(Component.literal(">"), b -> setPage(this.pageIndex + 1))
				.bounds(left + BOOK_W - 38, top + BOOK_H - 24, 24, 18).build()
		);
		this.tocToggleBtn = this.addRenderableWidget(
			Button.builder(Component.translatable("codex.embercraft.toc.more"), b -> {
				this.tocPage = this.tocPage == 0 ? 1 : 0;
				updateButtonVisibility();
			}).bounds(left + BOOK_W / 2 - 56, top + 132, 112, 16).build()
		);

		// Clickable Table of Contents buttons (2 pages of 10 chapters each)
		for (int i = 1; i < this.pages.size(); i++) {
			final int target = i;
			int local = (i - 1) % 10;
			int col = local / 5;
			int row = local % 5;
			int bx = left + 16 + col * 130;
			int by = top + 30 + row * 20;
			Button btn = this.addRenderableWidget(
				Button.builder(Component.translatable(this.pages.get(i).titleKey), b -> setPage(target))
					.bounds(bx, by, 122, 18).build()
			);
			this.chapterButtons.add(btn);
		}
		updateButtonVisibility();
	}

	private void setPage(int idx) {
		this.pageIndex = Math.max(0, Math.min(this.pages.size() - 1, idx));
		updateButtonVisibility();
	}

	private void updateButtonVisibility() {
		this.prevBtn.active = this.pageIndex > 0;
		this.nextBtn.active = this.pageIndex < this.pages.size() - 1;
		this.tocBtn.active = this.pageIndex != 0;
		boolean showToc = this.pageIndex == 0;
		this.tocToggleBtn.visible = showToc;
		this.tocToggleBtn.setMessage(Component.translatable(this.tocPage == 0 ? "codex.embercraft.toc.more" : "codex.embercraft.toc.back"));
		for (int i = 0; i < this.chapterButtons.size(); i++) {
			this.chapterButtons.get(i).visible = showToc && ((i / 10) == this.tocPage);
		}
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.renderBackground(g, mouseX, mouseY, partialTick);
		int left = (this.width - BOOK_W) / 2;
		int top = (this.height - BOOK_H) / 2;

		// Ornate dark-leather & parchment book frame
		g.fill(left - 4, top - 4, left + BOOK_W + 4, top + BOOK_H + 4, 0xFF3B1A12);
		g.fill(left - 2, top - 2, left + BOOK_W + 2, top + BOOK_H + 2, 0xFFC98A2B);
		g.fill(left, top, left + BOOK_W, top + BOOK_H, 0xFFF5E6C8);
		// Center spine shadow on content pages
		if (this.pageIndex > 0) {
			g.fill(left + 138, top + 28, left + 140, top + BOOK_H - 30, 0x448B6B44);
		}

		CodexPage page = this.pages.get(this.pageIndex);
		// Header banner
		g.fill(left + 10, top + 8, left + BOOK_W - 10, top + 26, 0xFF5A2114);
		Component title = Component.translatable(page.titleKey);
		g.drawString(this.font, title, left + 18, top + 13, 0xFFFFDF8A, true);
		String pageNum = (this.pageIndex + 1) + "/" + this.pages.size();
		g.drawString(this.font, pageNum, left + BOOK_W - 18 - this.font.width(pageNum), top + 13, 0xFFE8C8A0, false);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.render(g, mouseX, mouseY, partialTick);
		int left = (this.width - BOOK_W) / 2;
		int top = (this.height - BOOK_H) / 2;
		this.currentHoverSlots.clear();

		CodexPage page = this.pages.get(this.pageIndex);

		if (this.pageIndex > 0) {
			// Left side: icon + wrapped subtitle + wrapped description text
			if (!page.icon.isEmpty()) {
				drawSlot(g, left + 14, top + 34, page.icon, 0xFF9C6D38);
				List<FormattedCharSequence> subLines = this.font.split(Component.translatable(page.subtitleKey), 98);
				int sy = subLines.size() > 1 ? top + 34 : top + 39;
				for (int i = 0; i < Math.min(2, subLines.size()); i++) {
					g.drawString(this.font, subLines.get(i), left + 38, sy + i * 9, 0xFF6B2A12, false);
				}
			}
			List<FormattedCharSequence> lines = this.font.split(Component.translatable(page.bodyKey), 118);
			int ly = top + 58;
			for (FormattedCharSequence line : lines) {
				if (ly > top + BOOK_H - 36) {
					break;
				}
				g.drawString(this.font, line, left + 14, ly, 0xFF2C1810, false);
				ly += 9;
			}

			// Right side: optional 3x3 crafting grid OR 3-slot smithing table display + secondary note
			if (page.grid != null) {
				g.drawString(this.font, Component.translatable(page.smithing ? "codex.embercraft.smithing" : "codex.embercraft.recipe"), left + 150, top + 33, 0xFF6B2A12, false);
				int gx = left + 152;
				int gy = top + 44;
				if (page.smithing && page.grid.length >= 3) {
					drawSlot(g, gx, gy + 18, page.grid[0], 0xFF8B7158);
					drawSlot(g, gx + 23, gy + 18, page.grid[1], 0xFF8B7158);
					drawSlot(g, gx + 46, gy + 18, page.grid[2], 0xFF8B7158);
					g.drawString(this.font, "→", gx + 70, gy + 24, 0xFF5A2114, false);
					drawSlot(g, gx + 84, gy + 18, page.result, 0xFFC98A2B);
				} else {
					for (int r = 0; r < 3; r++) {
						for (int c = 0; c < 3; c++) {
							ItemStack st = page.grid[r * 3 + c];
							drawSlot(g, gx + c * 22, gy + r * 22, st, 0xFF8B7158);
						}
					}
					g.drawString(this.font, "→", gx + 70, gy + 26, 0xFF5A2114, false);
					drawSlot(g, gx + 84, gy + 22, page.result, 0xFFC98A2B);
				}
			}

			if (page.extraKey != null) {
				List<FormattedCharSequence> extra = this.font.split(Component.translatable(page.extraKey), 124);
				int ey = page.grid != null ? (page.smithing ? top + 96 : top + 114) : top + 38;
				for (FormattedCharSequence line : extra) {
					if (ey > top + BOOK_H - 31) {
						break;
					}
					g.drawString(this.font, line, left + 148, ey, 0xFF3E2216, false);
					ey += 9;
				}
			}
		} else {
			List<FormattedCharSequence> welcome = this.font.split(Component.translatable("codex.embercraft.welcome"), BOOK_W - 28);
			int wy = top + 151;
			for (int i = 0; i < Math.min(2, welcome.size()); i++) {
				FormattedCharSequence line = welcome.get(i);
				int lx = left + (BOOK_W - this.font.width(line)) / 2;
				g.drawString(this.font, line, lx, wy + i * 9, 0xFF5A2114, false);
			}
		}

		// Hover tooltips for all rendered ItemStacks
		for (HoverSlot hs : this.currentHoverSlots) {
			if (!hs.stack.isEmpty() && mouseX >= hs.x && mouseX < hs.x + 18 && mouseY >= hs.y && mouseY < hs.y + 18) {
				g.renderTooltip(this.font, hs.stack, mouseX, mouseY);
				break;
			}
		}
	}

	private void drawSlot(GuiGraphics g, int x, int y, ItemStack stack, int border) {
		g.fill(x, y, x + 20, y + 20, border);
		g.fill(x + 1, y + 1, x + 19, y + 19, 0xFFD9C3A3);
		if (!stack.isEmpty()) {
			g.renderItem(stack, x + 2, y + 2);
			g.renderItemDecorations(this.font, stack, x + 2, y + 2);
			this.currentHoverSlots.add(new HoverSlot(x + 1, y + 1, stack));
		}
	}

	private static ItemStack s(net.minecraft.world.level.ItemLike item) {
		return item == null ? ItemStack.EMPTY : new ItemStack(item);
	}

	private static List<CodexPage> buildPages() {
		List<CodexPage> p = new ArrayList<>();
		ItemStack ing = s(ModItems.BLAZING_INGOT);
		ItemStack cry = s(ModItems.EMBER_CRYSTAL);
		ItemStack blk = s(ModBlocks.BLAZING_BLOCK);
		ItemStack rod = s(Items.BLAZE_ROD);
		ItemStack pwd = s(Items.BLAZE_POWDER);
		ItemStack str = s(Items.STRING);
		ItemStack e = ItemStack.EMPTY;

		p.add(new CodexPage("codex.embercraft.toc.title", "", "", ItemStack.EMPTY, null, ItemStack.EMPTY, null));

		p.add(new CodexPage(
			"codex.embercraft.p1.title", "codex.embercraft.p1.sub", "codex.embercraft.p1.body",
			s(ModItems.BLAZING_INGOT),
			new ItemStack[]{cry, cry, e, s(Items.IRON_INGOT), s(Items.COAL), e, e, e, e},
			ing, "codex.embercraft.p1.extra"
		));
		p.add(new CodexPage(
			"codex.embercraft.p2.title", "codex.embercraft.p2.sub", "codex.embercraft.p2.body",
			s(ModItems.INFERNO_BLADE),
			new ItemStack[]{e, ing, e, cry, ing, cry, e, s(Items.STICK), e},
			s(ModItems.INFERNO_BLADE), "codex.embercraft.p2.extra"
		));
		p.add(new CodexPage(
			"codex.embercraft.p3.title", "codex.embercraft.p3.sub", "codex.embercraft.p3.body",
			s(ModItems.CINDER_HAMMER),
			new ItemStack[]{ing, blk, ing, ing, rod, ing, e, rod, e},
			s(ModItems.CINDER_HAMMER), "codex.embercraft.p3.extra"
		));
		p.add(new CodexPage(
			"codex.embercraft.p4.title", "codex.embercraft.p4.sub", "codex.embercraft.p4.body",
			s(ModItems.EMBER_BOW),
			new ItemStack[]{e, ing, str, cry, e, str, e, ing, str},
			s(ModItems.EMBER_BOW), "codex.embercraft.p4.extra"
		));
		p.add(new CodexPage(
			"codex.embercraft.p5.title", "codex.embercraft.p5.sub", "codex.embercraft.p5.body",
			s(ModItems.EMBER_GAUNTLET),
			new ItemStack[]{ing, cry, ing, ing, pwd, ing, e, ing, e},
			s(ModItems.EMBER_GAUNTLET), "codex.embercraft.p5.extra"
		));
		p.add(new CodexPage(
			"codex.embercraft.p6.title", "codex.embercraft.p6.sub", "codex.embercraft.p6.body",
			s(ModItems.EMBER_CHESTPLATE),
			new ItemStack[]{ing, e, ing, ing, cry, ing, ing, ing, ing},
			s(ModItems.EMBER_CHESTPLATE), "codex.embercraft.p6.extra"
		));
		p.add(new CodexPage(
			"codex.embercraft.p7.title", "codex.embercraft.p7.sub", "codex.embercraft.p7.body",
			s(ModBlocks.EMBER_BRAZIER),
			new ItemStack[]{e, cry, e, cry, blk, cry, e, cry, e},
			s(ModItems.EMBER_CORE), "codex.embercraft.p7.extra"
		));
		p.add(new CodexPage(
			"codex.embercraft.p8.title", "codex.embercraft.p8.sub", "codex.embercraft.p8.body",
			s(ModItems.EMBER_FLASK),
			new ItemStack[]{s(Items.GLASS_BOTTLE), cry, s(Items.GUNPOWDER), e, e, e, e, e, e},
			new ItemStack(ModItems.EMBER_FLASK, 3), "codex.embercraft.p8.extra"
		));
		p.add(new CodexPage(
			"codex.embercraft.p9.title", "codex.embercraft.p9.sub", "codex.embercraft.p9.body",
			s(ModItems.ETERNAL_FLAME_CHARM),
			new ItemStack[]{e, s(ModItems.UNDYING_EMBER_HEART), e, ing, s(ModItems.FLAME_CHARM), ing, e, ing, e},
			s(ModItems.ETERNAL_FLAME_CHARM), "codex.embercraft.p9.extra"
		));
		p.add(new CodexPage(
			"codex.embercraft.p10.title", "codex.embercraft.p10.sub", "codex.embercraft.p10.body",
			s(ModItems.PHOENIX_HEART),
			null, ItemStack.EMPTY, "codex.embercraft.p10.extra"
		));
		// Embercraft 3.0 chapters (p11 - p20)
		p.add(new CodexPage(
			"codex.embercraft.p11.title", "codex.embercraft.p11.sub", "codex.embercraft.p11.body",
			s(ModBlocks.MAGMA_VENT),
			new ItemStack[]{s(Items.BASALT), cry, s(Items.BASALT), s(Items.MAGMA_BLOCK), s(Items.IRON_BARS), s(Items.MAGMA_BLOCK), s(Items.BASALT), s(Items.REDSTONE), s(Items.BASALT)},
			s(ModBlocks.MAGMA_VENT), "codex.embercraft.p11.extra"
		));
		p.add(new CodexPage(
			"codex.embercraft.p12.title", "codex.embercraft.p12.sub", "codex.embercraft.p12.body",
			s(ModItems.PHOENIX_MANTLE),
			new ItemStack[]{s(ModItems.PHOENIX_HEART), s(Items.ELYTRA), ing},
			s(ModItems.PHOENIX_MANTLE), "codex.embercraft.p12.extra", true
		));
		p.add(new CodexPage(
			"codex.embercraft.p13.title", "codex.embercraft.p13.sub", "codex.embercraft.p13.body",
			s(ModItems.CINDER_SALAMANDER_SPAWN_EGG),
			null, ItemStack.EMPTY, "codex.embercraft.p13.extra"
		));
		p.add(new CodexPage(
			"codex.embercraft.p14.title", "codex.embercraft.p14.sub", "codex.embercraft.p14.body",
			s(ModItems.AEGIS_OF_EMBERS),
			new ItemStack[]{ing, cry, ing, ing, s(Items.SHIELD), ing, e, ing, e},
			s(ModItems.AEGIS_OF_EMBERS), "codex.embercraft.p14.extra"
		));
		p.add(new CodexPage(
			"codex.embercraft.p15.title", "codex.embercraft.p15.sub", "codex.embercraft.p15.body",
			s(ModBlocks.EMBER_CRUCIBLE),
			new ItemStack[]{ing, e, ing, s(Items.OBSIDIAN), s(Items.CAULDRON), s(Items.OBSIDIAN), s(Items.OBSIDIAN), cry, s(Items.OBSIDIAN)},
			s(ModBlocks.EMBER_CRUCIBLE), "codex.embercraft.p15.extra"
		));
		ItemStack soulBlade = s(ModItems.INFERNO_BLADE);
		soulBlade.set(com.embercraft.registry.ModDataComponents.SOULFIRE_INFUSED, true);
		p.add(new CodexPage(
			"codex.embercraft.p16.title", "codex.embercraft.p16.sub", "codex.embercraft.p16.body",
			s(ModItems.SOUL_EMBER),
			new ItemStack[]{s(ModItems.SOUL_EMBER), s(ModItems.INFERNO_BLADE), cry},
			soulBlade, "codex.embercraft.p16.extra", true
		));
		p.add(new CodexPage(
			"codex.embercraft.p17.title", "codex.embercraft.p17.sub", "codex.embercraft.p17.body",
			s(ModItems.ASHBERRY),
			new ItemStack[]{ing, ing, ing, ing, s(ModItems.BLAZEBLOOM_POLLEN), ing, ing, ing, ing},
			new ItemStack(ModBlocks.EMBER_LANTERN, 2), "codex.embercraft.p17.extra"
		));
		p.add(new CodexPage(
			"codex.embercraft.p18.title", "codex.embercraft.p18.sub", "codex.embercraft.p18.body",
			s(ModBlocks.HEARTHSTONE_ANCHOR),
			new ItemStack[]{s(Items.OBSIDIAN), s(ModItems.EMBER_CORE), s(Items.OBSIDIAN), ing, s(Items.LODESTONE), ing, s(Items.OBSIDIAN), s(ModBlocks.EMBER_BRAZIER), s(Items.OBSIDIAN)},
			s(ModBlocks.HEARTHSTONE_ANCHOR), "codex.embercraft.p18.extra"
		));
		p.add(new CodexPage(
			"codex.embercraft.p19.title", "codex.embercraft.p19.sub", "codex.embercraft.p19.body",
			s(ModBlocks.EMBER_CRUCIBLE),
			null, ItemStack.EMPTY, "codex.embercraft.p19.extra"
		));
		p.add(new CodexPage(
			"codex.embercraft.p20.title", "codex.embercraft.p20.sub", "codex.embercraft.p20.body",
			s(ModItems.EMBER_SKIFF),
			new ItemStack[]{ing, e, ing, s(Items.CRYING_OBSIDIAN), s(Items.OAK_BOAT), s(Items.CRYING_OBSIDIAN), s(Items.CRYING_OBSIDIAN), s(Items.CRYING_OBSIDIAN), s(Items.CRYING_OBSIDIAN)},
			s(ModItems.EMBER_SKIFF), "codex.embercraft.p20.extra"
		));
		return p;
	}

	private record CodexPage(
		String titleKey,
		String subtitleKey,
		String bodyKey,
		ItemStack icon,
		ItemStack[] grid,
		ItemStack result,
		String extraKey,
		boolean smithing
	) {
		CodexPage(String titleKey, String subtitleKey, String bodyKey, ItemStack icon, ItemStack[] grid, ItemStack result, String extraKey) {
			this(titleKey, subtitleKey, bodyKey, icon, grid, result, extraKey, false);
		}
	}

	private record HoverSlot(int x, int y, ItemStack stack) {
	}
}
