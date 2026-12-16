package dev.simulated_team.simulated.registrate.simulated_tab;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.simulated_team.simulated.client.sections.SimulatedSection;
import dev.simulated_team.simulated.index.SimResourceManagers;
import dev.simulated_team.simulated.mixin.accessor.CreativeModeInventoryScreenAccessor;
import dev.simulated_team.simulated.registrate.SimulatedRegistrate;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class SimulatedCreativeTab {
	private static final int ITEMS_PER_ROW = 9;

	// 1.20.1 没有 1.21 的 GUI 精灵图集（getGuiSprites()/blitSprite），banner.png 只能按普通纹理画。
	// 但直接 blit 资源路径是不安全的：GeckoLib 的 AnimatableTexture 会依据 mcmeta 的 animation 段把这个
	// 纹理改写成「每帧一帧大小」（162x18）的动画纹理，而它自己又不会被 tick，于是既画错（把 18 行当
	// 144 行采样，条幅被竖向拉长、下方出现白带）又不动（悬停不播）。所以这里自己把 PNG 读成
	// DynamicTexture 注册到独立路径，帧数直接取自图片高度，播放由本类按 BANNER_FRAME_TIME_MS 手动推进，
	// 与 1.21 的 sprite ticker + setPlaying 语义等价。
	private static final int BANNER_FRAME_HEIGHT = 18;
	private static final int BANNER_FRAME_TIME_MS = 150;
	private static final Map<ResourceLocation, BannerSprite> BANNER_SPRITES = new HashMap<>();

	/**
	 * 一张 banner 贴图：{@code location} 是自建纹理的注册路径，{@code frames} 是竖向帧数。
	 * <p>公开给推进工程（Propulsion）等外部渲染器复用，避免各自再写一套贴图加载逻辑。</p>
	 */
	public record BannerSprite(ResourceLocation location, int frames) {
	}

	public static int CURRENT_ROW = 0;
	public static final Object2IntOpenHashMap<ResourceLocation> SECTION_Y_VALUES = new Object2IntOpenHashMap<>();
	private static final IntList SECTION_ITEM_COUNTS = new IntArrayList();

	public static void renderBanners(final CreativeModeInventoryScreen screen, final GuiGraphics graphics, int mouseX, int mouseY) {
		final PoseStack ps = graphics.pose();
		ps.pushPose();

		RenderSystem.enableDepthTest();
		RenderSystem.setShaderColor(1, 1, 1, 1);
		int left = ((CreativeModeInventoryScreenAccessor) screen).getLeftPos() + 8;
		int top = ((CreativeModeInventoryScreenAccessor) screen).getTopPos() + 17;
		ps.translate(left, top, 0);

		final List<SimulatedSection> sections = SimResourceManagers.SIMULATED_SECTION.sortedEntries();

		for (final SimulatedSection section : sections) {
			ResourceLocation id = SimResourceManagers.SIMULATED_SECTION.getId(section);
			int yValue = SECTION_Y_VALUES.getInt(id);
			final int sectionRow = (yValue - CURRENT_ROW);
			if (sectionRow < 0 || sectionRow > 4) continue;

			Font font = Minecraft.getInstance().font;
			int x = 0;
			int y = sectionRow * 18;
			int w = 162;
			int h = 18;

			final BannerSprite banner = bannerSprite(section.sprite());
			final int bannerFrames = banner.frames();

			int frame = 0;
			if (section.animateOnHover()) {
				final boolean isHovering =
						mouseX >= left + x &&
								mouseX <= left + x + w &&
								mouseY >= top + y &&
								mouseY <= top + y + h;
				if (isHovering) {
					frame = (int) ((Util.getMillis() / BANNER_FRAME_TIME_MS) % bannerFrames);
				}
			}

			// 1.21: graphics.blitSprite(bannerTexture, x, y, w, h)（帧与播放由 sprite ticker 负责）
			// 1.20.1: 从整张竖向条带里按帧偏移采样
			graphics.blit(banner.location(), x, y, 0f, frame * (float) BANNER_FRAME_HEIGHT, w, h, w, bannerFrames * BANNER_FRAME_HEIGHT);

			Component text = section.title().text();
			int textWidth = font.width(text);

			// TODO(1.20.1 port): 1.21 的 Colorc 类型在 1.20.1 依赖中不存在，Section Title 颜色本就是 ARGB int
			int background = section.title().background();
			graphics.fill(x + 2, y + 2, x + textWidth + 8, y + h - 2, background);

			int light = section.title().color();
			int dark = section.title().secondaryColor()
					.orElse(darken(light, 0.2f));
			drawAuraText(graphics, text, dark, light, x + 5, y + 5);
		}
		ps.popPose();
		RenderSystem.disableDepthTest();
	}

	/** 供外部渲染器（如推进工程的创造栏）复用同一份 banner 贴图与帧数。 */
	public static BannerSprite bannerSprite(final SimulatedSection section) {
		return bannerSprite(section.sprite());
	}

	public static BannerSprite bannerSprite(final ResourceLocation sprite) {
		return BANNER_SPRITES.computeIfAbsent(sprite, SimulatedCreativeTab::loadBannerSprite);
	}

	/**
	 * 把 banner 贴图读成自建的 {@link DynamicTexture}：帧数取自 PNG 真实高度（每帧 18px），
	 * 播放由 {@link #renderBanners} 按 {@link #BANNER_FRAME_TIME_MS} 推进，从而绕开 GeckoLib 的
	 * {@code AnimatableTexture} 对同一路径的接管（那会把它压成单帧、不 tick、且把 UV 算错）。
	 */
	private static BannerSprite loadBannerSprite(final ResourceLocation sprite) {
		// 1.21 的 sprite id（simulated:banner）在 1.20.1 对应原始纹理路径
		final ResourceLocation png = new ResourceLocation(sprite.getNamespace(), "textures/gui/sprites/" + sprite.getPath() + ".png");
		try {
			final Minecraft minecraft = Minecraft.getInstance();
			final Optional<Resource> resource = minecraft.getResourceManager().getResource(png);
			if (resource.isPresent()) {
				final NativeImage image;
				try (InputStream stream = resource.get().open()) {
					image = NativeImage.read(stream);
				}
				final int frames = Math.max(1, image.getHeight() / BANNER_FRAME_HEIGHT);
				// 自建路径，避免任何模组按资源路径接管这个纹理
				final ResourceLocation own = new ResourceLocation("simulated",
						"banner_frames/" + sprite.getNamespace() + "/" + sprite.getPath().replace('/', '_'));
				final DynamicTexture texture = new DynamicTexture(image);
				texture.setFilter(false, false);
				minecraft.getTextureManager().register(own, texture);
				// DynamicTexture 注册后必须真正上传一次，否则 getId() 只会分配一个空纹理
				texture.upload();
				return new BannerSprite(own, frames);
			}
		} catch (final IOException | RuntimeException ignored) {
			// 贴图缺失/不可读时退回原始路径，按单帧绘制，绝不中断渲染
		}
		return new BannerSprite(png, 1);
	}

	private static int darken(final int argb, final float amount) {
		final int alpha = (argb >>> 24) & 0xFF;
		final float factor = 1.0f - amount;
		final int red = Math.round(((argb >>> 16) & 0xFF) * factor);
		final int green = Math.round(((argb >>> 8) & 0xFF) * factor);
		final int blue = Math.round((argb & 0xFF) * factor);
		return (alpha << 24) | (red << 16) | (green << 8) | blue;
	}

	public static void drawAuraText(GuiGraphics graphics, Component text, int color1, int color2, int x, int y) {
		Font font = Minecraft.getInstance().font;
		Window window = Minecraft.getInstance().getWindow();
		float scale = (float) window.getGuiScale();

		graphics.drawString(font, text, x, y, color1, true);

		PoseStack ps = graphics.pose();
		ps.pushPose();
		ps.translate(0, 0, 1);
		Matrix4f pose = new Matrix4f(ps.last().pose());
		Vector3f position = pose.transformPosition(new Vector3f(x, y, 0));
		Vector3f corner = pose.transformPosition(new Vector3f(x + font.width(text), y + font.lineHeight / 1.8f, 0));

		position.mul(scale);
		corner.mul(scale);
		int height = (int) (corner.y - position.y);
		int width = (int) (corner.x - position.x);
		RenderSystem.enableScissor(
				(int) position.x,
				window.getHeight() - (int) position.y - height,
				width,
				height
		);

		graphics.drawString(font, text, x, y, color2, false);

		RenderSystem.disableScissor();

		ps.popPose();
	}

	public static void processItems(final Consumer<ItemStack> displayItems, final Consumer<ItemStack> searchItems) {
		final Map<SimulatedSection, List<ItemStack>> sectionMap = new HashMap<>();

		for (final Supplier<Item> entry : SimulatedRegistrate.TAB_ITEMS) {
			final Item item = entry.get();
			final ItemStack stack = item.getDefaultInstance();

			final ResourceLocation sectionId = SimulatedRegistrate.sectionOf(item);
			if(sectionId == null)
				continue;

			final SimulatedSection section = SimResourceManagers.SIMULATED_SECTION.get(sectionId);
			sectionMap.computeIfAbsent(section, (s) -> new LinkedList<>()).add(stack);
		}

		SECTION_Y_VALUES.clear();
		SECTION_ITEM_COUNTS.clear();

		int y = 0;
		final List<SimulatedSection> sectionKeys = sectionMap.keySet().stream().sorted().toList();
		for (final SimulatedSection key : sectionKeys) {

			int itemCount = 0;
			final List<ItemStack> sectionItems = sectionMap.get(key);

			for (ItemStack item : sectionItems) {
				item = CreativeTabItemTransforms.applyTransform(item);

				if (CreativeTabItemTransforms.VisibilityType.SEARCH_ONLY.has(item.getItem())) {
					searchItems.accept(item);
				} else if (!CreativeTabItemTransforms.VisibilityType.INVISIBLE.has(item.getItem())) {
					displayItems.accept(item);
					searchItems.accept(item);
					itemCount++;
				}
			}

			ResourceLocation id = SimResourceManagers.SIMULATED_SECTION.getId(key);
			SECTION_Y_VALUES.put(id, y);
			SECTION_ITEM_COUNTS.add(itemCount);
			final int rowCount = (itemCount + ITEMS_PER_ROW - 1) / ITEMS_PER_ROW; // TODO(1.20.1 port): Java 17 没有 Math.ceilDiv
			y += rowCount + 1;
		}
	}

	public static void padMenuItems(final List<ItemStack> items) {
		if (SECTION_ITEM_COUNTS.isEmpty())
			return;

		int expectedItemCount = 0;
		for (final int sectionItemCount : SECTION_ITEM_COUNTS) {
			expectedItemCount += sectionItemCount;
		}

		if (items.size() != expectedItemCount)
			return;

		final List<ItemStack> padded = new ObjectArrayList<>();
		addEmptySlots(padded, ITEMS_PER_ROW);

		int itemIndex = 0;
		for (int sectionIndex = 0; sectionIndex < SECTION_ITEM_COUNTS.size(); sectionIndex++) {
			final int sectionItemCount = SECTION_ITEM_COUNTS.get(sectionIndex);
			final int nextItemIndex = itemIndex + sectionItemCount;
			padded.addAll(items.subList(itemIndex, nextItemIndex));
			itemIndex = nextItemIndex;

			if (sectionIndex < SECTION_ITEM_COUNTS.size() - 1) {
				final int slotsToFinishRow = (ITEMS_PER_ROW - sectionItemCount % ITEMS_PER_ROW) % ITEMS_PER_ROW;
				addEmptySlots(padded, slotsToFinishRow + ITEMS_PER_ROW);
			}
		}

		items.clear();
		items.addAll(padded);
	}

	private static void addEmptySlots(final List<ItemStack> items, final int count) {
		for (int i = 0; i < count; i++) {
			items.add(ItemStack.EMPTY);
		}
	}
}


