package de.xandarhd.gui;

import de.xandarhd.config.BlockRestrictorConfig;
import de.xandarhd.config.BlockRestrictorConfig.BlockListProfile;
import de.xandarhd.config.BlockRestrictorConfig.ConfigData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.List;

public class BlockRestrictorScreen extends Screen {
    private static final int PROFILE_VISIBLE_COUNT = 8;
    private static final int ENTRY_VISIBLE_COUNT = 10;

    private final Screen parent;
    private ConfigData configData;
    private int selectedProfileIndex = 0;
    private EditBox listNameField;
    private EditBox entryField;

    private int profileScrollOffset = 0;
    private int entryScrollOffset = 0;

    private int leftX;
    private int topY;
    private int leftWidth;
    private int rightX;
    private int rightWidth;
    private int bottomY;

    private int profileListX;
    private int profileListY;
    private int profileListWidth;
    private int profileListHeight;

    private int entryListX;
    private int entryListY;
    private int entryListWidth;
    private int entryListHeight;

    public BlockRestrictorScreen(Component title, Screen parent) {
        super(title);
        this.parent = parent;
        this.configData = BlockRestrictorConfig.copyData();
        ensureSelection();
    }

    @Override
    protected void init() {
        this.clearWidgets();
        ensureSelection();

        boolean compact = this.width < 780;
        this.leftX = 20;
        this.topY = 32;
        this.leftWidth = compact ? 170 : 190;
        this.rightX = this.leftX + this.leftWidth + 18;
        this.rightWidth = this.width - this.rightX - 20;
        this.bottomY = this.height - 28;

        this.profileListX = this.leftX;
        this.profileListY = this.topY + 30;
        this.profileListWidth = this.leftWidth;
        this.profileListHeight = PROFILE_VISIBLE_COUNT * 22;

        this.entryListX = this.rightX;
        this.entryListY = this.topY + 34;
        this.entryListWidth = this.rightWidth;
        this.entryListHeight = ENTRY_VISIBLE_COUNT * 22;

        this.listNameField = new EditBox(this.font, this.rightX, this.topY + 4, this.rightWidth - 110, 20, Component.literal("Listenname"));
        this.listNameField.setValue(getSelectedProfile() == null ? "" : getSelectedProfile().name);
        this.addRenderableWidget(this.listNameField);

        this.addRenderableWidget(Button.builder(Component.literal("Umbenennen"), button -> {
            BlockListProfile profile = getSelectedProfile();
            if (profile != null && !this.listNameField.getValue().isBlank()) {
                profile.name = this.listNameField.getValue().trim();
                saveAndRefresh(false);
            }
        }).bounds(this.rightX + this.rightWidth - 100, this.topY + 4, 100, 20).build());

        this.entryField = new EditBox(this.font, this.rightX, this.bottomY - 54, this.rightWidth - 220, 20, Component.literal("block id oder _wool"));
        this.entryField.setMaxLength(120);
        this.addRenderableWidget(this.entryField);

        this.addRenderableWidget(Button.builder(Component.literal("Eintrag +"), button -> addEntryFromField())
                .bounds(this.rightX + this.rightWidth - 210, this.bottomY - 54, 100, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Anvisierten Block"), button -> addTargetedBlock())
                .bounds(this.rightX + this.rightWidth - 105, this.bottomY - 54, 105, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Neue Liste"), button -> {
            BlockListProfile profile = new BlockListProfile();
            profile.name = BlockRestrictorConfig.nextProfileName();
            this.configData.profiles.add(profile);
            this.selectedProfileIndex = this.configData.profiles.size() - 1;
            adjustProfileScrollForSelection();
            this.entryScrollOffset = 0;
            saveAndRefresh(false);
        }).bounds(this.leftX, this.bottomY - 54, 92, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Liste löschen"), button -> {
            if (getSelectedProfile() != null) {
                this.configData.profiles.remove(this.selectedProfileIndex);
                if (this.configData.profiles.isEmpty()) {
                    BlockListProfile profile = new BlockListProfile();
                    profile.name = "Standard";
                    this.configData.profiles.add(profile);
                }
                ensureSelection();
                saveAndRefresh(false);
            }
        }).bounds(this.leftX + 98, this.bottomY - 54, 92, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Aktiv umschalten"), button -> {
            BlockListProfile profile = getSelectedProfile();
            if (profile != null) {
                profile.active = !profile.active;
                saveAndRefresh(false);
            }
        }).bounds(this.leftX, this.bottomY - 28, 124, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Alles deaktivieren"), button -> {
            for (BlockListProfile profile : this.configData.profiles) {
                profile.active = false;
            }
            saveAndRefresh(false);
        }).bounds(this.leftX + 130, this.bottomY - 28, 120, 20).build());

        int topButtonsY = this.height - 54;
        this.addRenderableWidget(Button.builder(Component.literal("Modus: " + BlockRestrictorConfig.getModeSummary()), button -> {
            this.configData.blacklistMode = !this.configData.blacklistMode;
            BlockRestrictorConfig.replaceData(this.configData.copy());
            refreshScreen();
        }).bounds(this.width - 420, topButtonsY, 150, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Overlay"), button ->
                this.minecraft.setScreen(new BlockRestrictorOverlayConfigScreen(this)))
                .bounds(this.width - 264, topButtonsY, 70, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Speichern"), button -> saveAndRefresh(false))
                .bounds(this.width - 190, this.bottomY, 90, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Fertig"), button -> onClose())
                .bounds(this.width - 95, this.bottomY, 75, 20).build());

        buildProfileButtons(this.profileListX, this.profileListY, this.profileListWidth);
        buildEntryButtons(this.entryListX, this.entryListY, this.entryListWidth);
    }

    private void buildProfileButtons(int leftX, int startY, int leftWidth) {
        int startIndex = this.profileScrollOffset;
        List<BlockListProfile> profiles = this.configData.profiles;

        for (int row = 0; row < PROFILE_VISIBLE_COUNT; row++) {
            int index = startIndex + row;
            int y = startY + (row * 22);
            if (index >= profiles.size()) {
                continue;
            }

            BlockListProfile profile = profiles.get(index);
            boolean selected = index == this.selectedProfileIndex;
            Component label = buildProfileLabel(profile, selected);
            this.addRenderableWidget(Button.builder(label, button -> {
                this.selectedProfileIndex = index;
                adjustProfileScrollForSelection();
                this.entryScrollOffset = 0;
                refreshScreen();
            }).bounds(leftX, y, leftWidth, 20).build());
        }
    }

    private void buildEntryButtons(int rightX, int startY, int rightWidth) {
        BlockListProfile profile = getSelectedProfile();
        if (profile == null) {
            return;
        }

        int startIndex = this.entryScrollOffset;
        List<String> entries = profile.entries == null ? new ArrayList<>() : profile.entries;

        for (int row = 0; row < ENTRY_VISIBLE_COUNT; row++) {
            int index = startIndex + row;
            int y = startY + (row * 22);
            if (index >= entries.size()) {
                continue;
            }

            String entry = entries.get(index);
            this.addRenderableWidget(Button.builder(Component.literal(entry), button -> this.entryField.setValue(entry))
                    .bounds(rightX, y, rightWidth - 50, 20).build());
            this.addRenderableWidget(Button.builder(Component.literal("X"), button -> {
                profile.entries.remove(index);
                ensureSelection();
                saveAndRefresh(false);
            }).bounds(rightX + rightWidth - 44, y, 44, 20).build());
        }
    }

    private Component buildProfileLabel(BlockListProfile profile, boolean selected) {
        var label = Component.empty();
        if (selected) {
            label.append(Component.literal("> "));
        }
        if (profile.active) {
            label.append(Component.literal("✔ ").withStyle(style -> style.withColor(0x55FF55)));
        } else {
            label.append(Component.literal("• ").withStyle(style -> style.withColor(0x777777)));
        }
        label.append(Component.literal(profile.name));
        return label;
    }

    private void addEntryFromField() {
        BlockListProfile profile = getSelectedProfile();
        if (profile == null) {
            return;
        }

        String value = this.entryField.getValue().trim();
        if (value.isEmpty()) {
            return;
        }

        if (!profile.entries.contains(value)) {
            profile.entries.add(value);
        }
        this.entryField.setValue("");
        saveAndRefresh(false);
    }

    private void addTargetedBlock() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }

        if (!(minecraft.hitResult instanceof BlockHitResult blockHitResult) || minecraft.hitResult.getType() != HitResult.Type.BLOCK) {
            return;
        }

        BlockPos pos = blockHitResult.getBlockPos();
        Identifier id = BuiltInRegistries.BLOCK.getKey(minecraft.level.getBlockState(pos).getBlock());
        if (id == null) {
            return;
        }

        this.entryField.setValue(id.toString());
        addEntryFromField();
    }

    private BlockListProfile getSelectedProfile() {
        ensureSelection();
        if (this.configData.profiles.isEmpty()) {
            return null;
        }
        return this.configData.profiles.get(this.selectedProfileIndex);
    }

    private void ensureSelection() {
        if (this.configData == null) {
            this.configData = BlockRestrictorConfig.copyData();
        }
        if (this.configData.profiles == null) {
            this.configData.profiles = new ArrayList<>();
        }
        if (this.configData.profiles.isEmpty()) {
            BlockListProfile profile = new BlockListProfile();
            profile.name = "Standard";
            this.configData.profiles.add(profile);
        }
        if (this.selectedProfileIndex < 0) {
            this.selectedProfileIndex = 0;
        }
        if (this.selectedProfileIndex >= this.configData.profiles.size()) {
            this.selectedProfileIndex = this.configData.profiles.size() - 1;
        }

        this.profileScrollOffset = clampInt(this.profileScrollOffset, 0, Math.max(0, this.configData.profiles.size() - PROFILE_VISIBLE_COUNT));

        BlockListProfile selected = this.configData.profiles.get(this.selectedProfileIndex);
        int entryCount = selected.entries == null ? 0 : selected.entries.size();
        this.entryScrollOffset = clampInt(this.entryScrollOffset, 0, Math.max(0, entryCount - ENTRY_VISIBLE_COUNT));

        adjustProfileScrollForSelection();
    }

    private void adjustProfileScrollForSelection() {
        if (this.selectedProfileIndex < this.profileScrollOffset) {
            this.profileScrollOffset = this.selectedProfileIndex;
        }
        if (this.selectedProfileIndex >= this.profileScrollOffset + PROFILE_VISIBLE_COUNT) {
            this.profileScrollOffset = this.selectedProfileIndex - PROFILE_VISIBLE_COUNT + 1;
        }
    }

    private void saveAndRefresh(boolean keepScreenOpenWithoutRefresh) {
        BlockRestrictorConfig.replaceData(this.configData.copy());
        if (!keepScreenOpenWithoutRefresh) {
            refreshScreen();
        }
    }

    public void refreshFromChild() {
        this.configData = BlockRestrictorConfig.copyData();
        ensureSelection();
        this.init(this.width, this.height);
        if (getSelectedProfile() != null && this.listNameField != null) {
            this.listNameField.setValue(getSelectedProfile().name);
        }
    }

    private void refreshScreen() {
        this.configData = BlockRestrictorConfig.copyData();
        ensureSelection();
        this.init(this.width, this.height);
        if (getSelectedProfile() != null && this.listNameField != null) {
            this.listNameField.setValue(getSelectedProfile().name);
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.renderBackground(graphics, mouseX, mouseY, delta);
        graphics.fill(16, 16, this.width - 16, this.height - 16, 0xB0101010);
        graphics.fill(this.leftX, 28, this.leftX + this.leftWidth, this.height - 66, 0x90202020);
        graphics.fill(this.rightX, 28, this.width - 20, this.height - 66, 0x90202020);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);

        graphics.drawCenteredString(this.font, this.title, this.width / 2, 18, 0xFFFFFF);
        graphics.drawString(this.font, Component.literal("Listen"), this.leftX + 4, 34, 0xFFFFFF, false);
        graphics.drawString(this.font, Component.literal("Einträge der ausgewählten Liste"), this.rightX + 4, 34, 0xFFFFFF, false);
        graphics.drawString(this.font, Component.literal("Aktiv: " + BlockRestrictorConfig.getActiveSummary()), this.leftX + 4, this.height - 86, 0xA0FFA0, false);
        graphics.drawString(this.font, Component.literal("Modus: " + BlockRestrictorConfig.getModeSummary()), this.leftX + 4, this.height - 74, 0xFFD080, false);
        graphics.drawString(this.font, Component.literal("Mausrad links/rechts scrollt nur die jeweilige Liste."), this.rightX + 4, this.height - 86, 0xA0D8FF, false);
        graphics.drawString(this.font, Component.literal("Tipp: _wool oder _ore fügt alle passenden Blocks hinzu."), this.rightX + 4, this.height - 74, 0xFFFFA0, false);

        drawScrollHint(graphics, this.profileListX, this.profileListY, this.profileListWidth, this.profileListHeight,
                this.profileScrollOffset, Math.max(0, this.configData.profiles.size() - PROFILE_VISIBLE_COUNT));

        BlockListProfile profile = getSelectedProfile();
        int entryCount = profile == null || profile.entries == null ? 0 : profile.entries.size();
        drawScrollHint(graphics, this.entryListX, this.entryListY, this.entryListWidth, this.entryListHeight,
                this.entryScrollOffset, Math.max(0, entryCount - ENTRY_VISIBLE_COUNT));
    }

    private void drawScrollHint(GuiGraphics graphics, int x, int y, int width, int height, int scrollOffset, int maxScroll) {
        if (maxScroll <= 0) {
            return;
        }

        int barX = x + width - 3;
        graphics.fill(barX, y, barX + 2, y + height - 2, 0x50505050);
        int knobHeight = Math.max(16, height / 4);
        int travel = Math.max(1, height - knobHeight - 2);
        int knobY = y + 1 + (int) ((scrollOffset / (double) maxScroll) * travel);
        graphics.fill(barX, knobY, barX + 2, knobY + knobHeight, 0xFF80FF80);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int direction = 0;
        if (verticalAmount < 0) {
            direction = 1;
        } else if (verticalAmount > 0) {
            direction = -1;
        }
        if (direction == 0) {
            return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
        }

        if (isInside(mouseX, mouseY, this.profileListX, this.profileListY, this.profileListWidth, this.profileListHeight)) {
            int maxScroll = Math.max(0, this.configData.profiles.size() - PROFILE_VISIBLE_COUNT);
            int newScroll = clampInt(this.profileScrollOffset + direction, 0, maxScroll);
            if (newScroll != this.profileScrollOffset) {
                this.profileScrollOffset = newScroll;
                refreshScreen();
            }
            return true;
        }

        BlockListProfile profile = getSelectedProfile();
        int entryCount = profile == null || profile.entries == null ? 0 : profile.entries.size();
        if (isInside(mouseX, mouseY, this.entryListX, this.entryListY, this.entryListWidth, this.entryListHeight)) {
            int maxScroll = Math.max(0, entryCount - ENTRY_VISIBLE_COUNT);
            int newScroll = clampInt(this.entryScrollOffset + direction, 0, maxScroll);
            if (newScroll != this.entryScrollOffset) {
                this.entryScrollOffset = newScroll;
                refreshScreen();
            }
            return true;
        }

        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        int keyCode = input.key();
        if (keyCode == 257 || keyCode == 335) {
            if (this.entryField != null && this.entryField.isFocused()) {
                addEntryFromField();
                return true;
            }
            if (this.listNameField != null && this.listNameField.isFocused()) {
                BlockListProfile profile = getSelectedProfile();
                if (profile != null && !this.listNameField.getValue().isBlank()) {
                    profile.name = this.listNameField.getValue().trim();
                    saveAndRefresh(false);
                    return true;
                }
            }
        }
        return super.keyPressed(input);
    }

    @Override
    public void onClose() {
        BlockRestrictorConfig.replaceData(this.configData.copy());
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }

    private static boolean isInside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    private static int clampInt(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
