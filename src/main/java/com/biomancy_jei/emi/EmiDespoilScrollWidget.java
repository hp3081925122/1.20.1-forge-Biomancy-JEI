package com.biomancy_jei.emi;

import com.biomancy_jei.jei.DespoilRecipe;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.api.widget.Widget;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import org.hp.hpslib.render.JeiScrollbarAssets;
import org.hp.hpslib.render.PanelRenderer;

import java.util.List;

// 在 EMI 信息页中裁剪、滚动并交互显示生物刷怪蛋。
public final class EmiDespoilScrollWidget extends Widget implements EmiScrollableWidget {
    private static final int SLOT_SIZE = 18;
    private static final int TARGET_COLUMNS = 8;
    private final EmiRecipe recipe;
    private final DespoilRecipe despoilRecipe;
    private final int x;
    private final int y;
    private final int width;
    private final int height;
    private final int contentHeight;
    private int scrollOffset;
    private boolean draggingScrollbar;
    private int scrollbarGrabOffset;

    public EmiDespoilScrollWidget(EmiRecipe recipe, DespoilRecipe despoilRecipe, int x, int y, int width, int height) {
        // 保存固定视口与掉落物对应的所有刷怪蛋。
        this.recipe = recipe;
        this.despoilRecipe = despoilRecipe;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        int rows = Math.max(1, (despoilRecipe.targets().size() + TARGET_COLUMNS - 1) / TARGET_COLUMNS);
        this.contentHeight = Math.max(height, rows * SLOT_SIZE);
    }

    @Override
    public Bounds getBounds() {
        return new Bounds(x, y, width, height);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float delta) {
        // 裁剪生物网格并绘制与 JEI 一致的面板和滚动条。
        PanelRenderer.drawPanel(guiGraphics, x, y, width, height);
        guiGraphics.enableScissor(x + 1, y + 1, x + width - JeiScrollbarAssets.SCROLLBAR_EXTRA_WIDTH, y + height - 1);
        for (int index = 0; index < despoilRecipe.targets().size(); index++) {
            int slotX = x + index % TARGET_COLUMNS * SLOT_SIZE;
            int slotY = y + index / TARGET_COLUMNS * SLOT_SIZE - scrollOffset;
            if (slotY + SLOT_SIZE < y || slotY > y + height) {
                continue;
            }
            new SlotWidget(EmiStack.of(despoilRecipe.targets().get(index)), slotX, slotY)
                    .drawBack(true)
                    .recipeContext(recipe)
                    .extractRenderState(guiGraphics, mouseX, mouseY, delta);
        }
        guiGraphics.disableScissor();
        drawScrollbar(guiGraphics);
    }

    @Override
    public List<ClientTooltipComponent> getTooltip(int mouseX, int mouseY) {
        // 使用 EMI 原生槽位生成刷怪蛋提示。
        int targetIndex = getTargetIndex(mouseX, mouseY);
        if (targetIndex < 0) {
            return List.of();
        }
        int slotX = x + targetIndex % TARGET_COLUMNS * SLOT_SIZE;
        int slotY = y + targetIndex / TARGET_COLUMNS * SLOT_SIZE - scrollOffset;
        return new SlotWidget(EmiStack.of(despoilRecipe.targets().get(targetIndex)), slotX, slotY)
                .drawBack(true)
                .recipeContext(recipe)
                .getTooltip(mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(int mouseX, int mouseY, int button) {
        // 左键点击滑轨或滑块时开始滚动条拖拽。
        if (button == 0 && contentHeight > height && isOverScrollbar(mouseX, mouseY)) {
            draggingScrollbar = true;
            int thumbY = scrollbarThumbY();
            int thumbHeight = scrollbarThumbHeight();
            scrollbarGrabOffset = mouseY >= thumbY && mouseY < thumbY + thumbHeight
                    ? mouseY - thumbY
                    : thumbHeight / 2;
            updateScrollFromMouse(mouseY);
            return true;
        }
        int targetIndex = getTargetIndex(mouseX, mouseY);
        if (targetIndex < 0) {
            return false;
        }
        int slotX = x + targetIndex % TARGET_COLUMNS * SLOT_SIZE;
        int slotY = y + targetIndex / TARGET_COLUMNS * SLOT_SIZE - scrollOffset;
        return new SlotWidget(EmiStack.of(despoilRecipe.targets().get(targetIndex)), slotX, slotY)
                .drawBack(true)
                .recipeContext(recipe)
                .mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean biomancyJei$mouseScrolled(int mouseX, int mouseY, double delta) {
        // 鼠标位于视口且内容可滚动时消费滚轮，避免 EMI 切换配方页。
        if (!getBounds().contains(mouseX, mouseY) || contentHeight <= height) {
            return false;
        }
        scrollOffset = clamp(scrollOffset - (int) Math.signum(delta) * SLOT_SIZE, 0, contentHeight - height);
        return true;
    }

    @Override
    public boolean biomancyJei$mouseDragged(int mouseX, int mouseY, int button, double dragX, double dragY) {
        // 拖拽过程中即使鼠标离开视口也继续更新滑块。
        if (!draggingScrollbar || button != 0) {
            return false;
        }
        updateScrollFromMouse(mouseY);
        return true;
    }

    @Override
    public boolean biomancyJei$mouseReleased(int mouseX, int mouseY, int button) {
        // 左键释放后结束滑块拖拽状态。
        if (!draggingScrollbar || button != 0) {
            return false;
        }
        draggingScrollbar = false;
        return true;
    }

    // 将鼠标坐标映射为当前可见的刷怪蛋索引。
    private int getTargetIndex(int mouseX, int mouseY) {
        if (!getBounds().contains(mouseX, mouseY) || mouseX >= x + width - JeiScrollbarAssets.SCROLLBAR_EXTRA_WIDTH) {
            return -1;
        }
        int contentX = mouseX - x;
        int contentY = mouseY - y + scrollOffset;
        int column = contentX / SLOT_SIZE;
        if (column >= TARGET_COLUMNS) {
            return -1;
        }
        int row = contentY / SLOT_SIZE;
        int targetIndex = row * TARGET_COLUMNS + column;
        return targetIndex >= 0 && targetIndex < despoilRecipe.targets().size() ? targetIndex : -1;
    }

    // 通过 HPSlib 统一绘制 JEI 原生滚动条材质。
    private void drawScrollbar(GuiGraphicsExtractor guiGraphics) {
        int barX = x + width - JeiScrollbarAssets.SCROLLBAR_WIDTH;
        JeiScrollbarAssets.drawScrollbarTrack(guiGraphics, barX, y, JeiScrollbarAssets.SCROLLBAR_WIDTH, height);
        JeiScrollbarAssets.drawScrollbarThumb(guiGraphics, barX + 1, scrollbarThumbY(), JeiScrollbarAssets.SCROLLBAR_WIDTH - 2, scrollbarThumbHeight());
    }

    // 判断鼠标是否位于滚动条轨道。
    private boolean isOverScrollbar(int mouseX, int mouseY) {
        int barX = x + width - JeiScrollbarAssets.SCROLLBAR_WIDTH;
        return mouseX >= barX && mouseX < barX + JeiScrollbarAssets.SCROLLBAR_WIDTH && mouseY >= y && mouseY < y + height;
    }

    // 按视口与内容比例计算滑块高度。
    private int scrollbarThumbHeight() {
        return JeiScrollbarAssets.computeThumbHeight(height, height, contentHeight);
    }

    // 按当前滚动偏移计算滑块纵坐标。
    private int scrollbarThumbY() {
        int maxScroll = Math.max(0, contentHeight - height);
        float ratio = maxScroll <= 0 ? 0.0F : scrollOffset / (float) maxScroll;
        return JeiScrollbarAssets.computeThumbY(y, height, scrollbarThumbHeight(), ratio);
    }

    // 将拖拽位置换算成内容滚动偏移。
    private void updateScrollFromMouse(int mouseY) {
        int trackY = y + 1;
        int availableTrack = Math.max(1, (height - 2) - scrollbarThumbHeight());
        int thumbTop = clamp(mouseY - scrollbarGrabOffset, trackY, trackY + availableTrack);
        scrollOffset = clamp((thumbTop - trackY) * (contentHeight - height) / availableTrack, 0, Math.max(0, contentHeight - height));
    }

    // 将数值限制在给定范围。
    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
