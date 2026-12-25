package dev.simulated_team.simulated.forge.asset;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Shown on the title screen when the player has not supplied the official asset archive yet.
 * It explains the setup and never blocks the player from continuing to the title screen.
 */
public final class AeroAssetNoticeScreen extends Screen {
    private static final Logger LOGGER = LoggerFactory.getLogger("Simulated/AeroAssets");
    private static final Component TITLE = Component.translatable(
            "aeronautics_reforged.aero_assets.title");
    private static final Component SUBTITLE = Component.translatable(
            "aeronautics_reforged.aero_assets.subtitle");
    private static final List<Component> PARAGRAPHS = List.of(
            Component.translatable("aeronautics_reforged.aero_assets.notice.license"),
            Component.translatable("aeronautics_reforged.aero_assets.notice.setup"),
            Component.translatable("aeronautics_reforged.aero_assets.notice.mount"),
            Component.translatable("aeronautics_reforged.aero_assets.notice.trouble"));

    private static final int TITLE_Y = 18;
    private static final int SUBTITLE_Y = 31;
    private static final int BODY_Y = 52;
    private static final int LINE_GAP = 2;
    private static final int BUTTON_HEIGHT = 20;
    private static final int BUTTON_GAP = 8;

    private final List<FormattedCharSequence> bodyLines = new ArrayList<>();
    private int buttonsY;

    public AeroAssetNoticeScreen() {
        super(TITLE);
    }

    @Override
    protected void init() {
        this.bodyLines.clear();
        final int widthLimit = Math.max(160, Math.min(420, this.width - 30));
        for (final Component paragraph : PARAGRAPHS) {
            this.bodyLines.addAll(this.font.split(paragraph, widthLimit));
        }

        final boolean twoColumns = this.width >= 360;
        final int buttonRowHeight = (twoColumns ? 2 : 3) * BUTTON_HEIGHT + (twoColumns ? 1 : 2) * BUTTON_GAP;
        final int bodyBottom = BODY_Y + this.bodyLines.size() * (this.font.lineHeight + LINE_GAP);
        this.buttonsY = Math.max(bodyBottom + 12, this.height - 14 - buttonRowHeight);

        if (twoColumns) {
            final int buttonWidth = Math.max(150, Math.min(190, (this.width - 30 - BUTTON_GAP) / 2));
            final int totalWidth = buttonWidth * 2 + BUTTON_GAP;
            final int rowX = (this.width - totalWidth) / 2;
            final Button openPage = Button.builder(
                            Component.translatable("aeronautics_reforged.aero_assets.button.official_page"),
                            ConfirmLinkScreen.confirmLink(AeroAssetPackService.OFFICIAL_PAGE_URL, this, true))
                    .bounds(rowX, this.buttonsY, buttonWidth, BUTTON_HEIGHT)
                    .build();
            final Button openFolder = Button.builder(
                            Component.translatable("aeronautics_reforged.aero_assets.button.open_resourcepacks"),
                            button -> this.openResourcePacksFolder())
                    .bounds(rowX + buttonWidth + BUTTON_GAP, this.buttonsY, buttonWidth, BUTTON_HEIGHT)
                    .build();
            final Button continueButton = Button.builder(
                            Component.translatable("aeronautics_reforged.aero_assets.button.continue"),
                            button -> this.closeToTitle())
                    .bounds((this.width - buttonWidth) / 2, this.buttonsY + BUTTON_HEIGHT + BUTTON_GAP,
                            buttonWidth, BUTTON_HEIGHT)
                    .build();
            this.addRenderableWidget(openPage);
            this.addRenderableWidget(openFolder);
            this.addRenderableWidget(continueButton);
        } else {
            final int buttonWidth = Math.max(120, Math.min(220, this.width - 30));
            final int buttonX = (this.width - buttonWidth) / 2;
            final Button openPage = Button.builder(
                            Component.translatable("aeronautics_reforged.aero_assets.button.official_page"),
                            ConfirmLinkScreen.confirmLink(AeroAssetPackService.OFFICIAL_PAGE_URL, this, true))
                    .bounds(buttonX, this.buttonsY, buttonWidth, BUTTON_HEIGHT)
                    .build();
            final Button openFolder = Button.builder(
                            Component.translatable("aeronautics_reforged.aero_assets.button.open_resourcepacks"),
                            button -> this.openResourcePacksFolder())
                    .bounds(buttonX, this.buttonsY + BUTTON_HEIGHT + BUTTON_GAP, buttonWidth, BUTTON_HEIGHT)
                    .build();
            final Button continueButton = Button.builder(
                            Component.translatable("aeronautics_reforged.aero_assets.button.continue"),
                            button -> this.closeToTitle())
                    .bounds(buttonX, this.buttonsY + 2 * (BUTTON_HEIGHT + BUTTON_GAP), buttonWidth, BUTTON_HEIGHT)
                    .build();
            this.addRenderableWidget(openPage);
            this.addRenderableWidget(openFolder);
            this.addRenderableWidget(continueButton);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        graphics.drawCenteredString(this.font, TITLE, this.width / 2, TITLE_Y, 0xFFFFFF);
        graphics.drawCenteredString(this.font, SUBTITLE, this.width / 2, SUBTITLE_Y, 0xFFD37F);

        int lineY = BODY_Y;
        for (final FormattedCharSequence line : this.bodyLines) {
            graphics.drawCenteredString(this.font, line, this.width / 2, lineY, 0xD9E2EA);
            lineY += this.font.lineHeight + LINE_GAP;
        }
    }

    @Override
    public void onClose() {
        this.closeToTitle();
    }

    private void closeToTitle() {
        this.minecraft.setScreen(new TitleScreen());
    }

    private void openResourcePacksFolder() {
        final Path resourcePacks = this.minecraft.gameDirectory.toPath().resolve("resourcepacks");
        try {
            Files.createDirectories(resourcePacks);
        } catch (IOException exception) {
            LOGGER.warn("[Aeronautics] Could not create the resourcepacks directory at {}: {}",
                    resourcePacks, exception.toString());
        }

        try {
            Util.getPlatform().openFile(resourcePacks.toFile());
        } catch (RuntimeException exception) {
            LOGGER.warn("[Aeronautics] Could not open the resourcepacks directory at {}: {}",
                    resourcePacks, exception.toString());
        }
    }
}
