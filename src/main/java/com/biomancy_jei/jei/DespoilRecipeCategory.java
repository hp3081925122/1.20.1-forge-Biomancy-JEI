package com.biomancy_jei.jei;

import com.biomancy_jei.BiomancyJei;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.hp.hpslib.jei.compat.AbstractJeiCategory;
import org.hp.hpslib.jei.compat.JeiRecipeKey;
import org.hp.hpslib.jei.compat.JeiSlotCompat;
import org.hp.hpslib.jei.widget.ScrollableSlotPanelWidget;
import org.hp.hpslib.jei.widget.SlotPlacement;
import org.hp.hpslib.layout.JeiLayout;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

// 定义血肉镰刀掉落分类的固定头部和可滚动刷怪蛋区域。
public final class DespoilRecipeCategory extends AbstractJeiCategory<DespoilRecipe> {
    public static final JeiRecipeKey<DespoilRecipe> RECIPE_KEY = JeiRecipeKey.create(BiomancyJei.MOD_ID, "despoil", DespoilRecipe.class);
    private static final int WIDTH = 164;
    private static final int CONTENT_X = 4;
    public static final int CONTENT_Y = 35;
    private static final int CONTENT_WIDTH = 160;
    public static final int CONTENT_HEIGHT = 101;
    public static final int MIN_CONTENT_HEIGHT = 36;
    public static final int TARGET_COLUMNS = 8;
    public static final int SLOT_SIZE = 18;
    private final ItemStack sickle;
    private final ItemStack despoilBook;

    public DespoilRecipeCategory(IGuiHelper guiHelper, ItemStack sickle, ItemStack despoilBook) {
        super(RECIPE_KEY, Component.translatable("jei.biomancy_jei.despoil"), guiHelper.createDrawableItemStack(sickle));
        this.sickle = sickle;
        this.despoilBook = despoilBook;
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return CONTENT_Y + getContentHeight(JeiLayout.maxRecipeHeight());
    }

    public static int getContentHeight(int availableHeight) {
        return JeiLayout.fitViewport(availableHeight, CONTENT_Y, MIN_CONTENT_HEIGHT, CONTENT_HEIGHT);
    }

    @Override
    protected @Nullable Identifier getRecipeId(DespoilRecipe recipe) {
        return recipe.id();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, DespoilRecipe recipe, IFocusGroup focuses) {
        // 固定展示血肉镰刀输入与当前掉落物输出。
        JeiSlotCompat.addItem(builder.addInputSlot(20, 14).setStandardSlotBackground(), sickle);
        JeiSlotCompat.addItem(builder.addInputSlot(50, 14).setStandardSlotBackground(), despoilBook);
        JeiSlotCompat.addItem(builder.addOutputSlot(122, 14).setStandardSlotBackground(), recipe.drop());

        // 刷怪蛋槽位由滚动控件统一定位并绘制。
        for (ItemStack target : recipe.targets()) {
            JeiSlotCompat.addItem(builder.addSlot(RecipeIngredientRole.RENDER_ONLY, 0, 0).setStandardSlotBackground(), target);
        }

        // 为所有刷怪蛋保留 JEI 查询入口。
        JeiSlotCompat.addInvisibleItems(builder, RecipeIngredientRole.INPUT, recipe.targets());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, DespoilRecipe recipe, IFocusGroup focuses) {
        List<IRecipeSlotDrawable> slots = builder.getRecipeSlots().getSlots();
        List<IRecipeSlotDrawable> targetSlots = slots.size() <= 3
                ? List.of()
                : new ArrayList<>(slots.subList(3, slots.size()));
        ScrollableSlotPanelWidget.builder(CONTENT_X, CONTENT_Y, CONTENT_WIDTH, getHeight() - CONTENT_Y)
                .contentHeight(getTargetContentHeight(recipe))
                .slots(targetSlots, getTargetPlacements(recipe))
                .build()
                .register(builder, targetSlots);
    }

    @Override
    public void draw(DespoilRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphicsExtractor guiGraphics, double mouseX, double mouseY) {
        // 绘制固定头部，刷怪蛋列表底板由滚动控件按实际高度绘制。
        Component or = Component.translatable("jei.biomancy_jei.despoil.or");
        guiGraphics.text(Minecraft.getInstance().font, or, 44 - Minecraft.getInstance().font.width(or) / 2, 20, 0xFF404040, false);
    }

    // 计算每个刷怪蛋在滚动内容中的固定网格坐标。
    public static List<SlotPlacement> getTargetPlacements(DespoilRecipe recipe) {
        List<SlotPlacement> placements = new ArrayList<>();
        for (int index = 0; index < recipe.targets().size(); index++) {
            placements.add(new SlotPlacement(index % TARGET_COLUMNS * SLOT_SIZE, index / TARGET_COLUMNS * SLOT_SIZE));
        }
        return placements;
    }

    // 根据刷怪蛋总数计算未裁剪内容的高度。
    public static int getTargetContentHeight(DespoilRecipe recipe) {
        int rows = Math.max(1, (recipe.targets().size() + TARGET_COLUMNS - 1) / TARGET_COLUMNS);
        return rows * SLOT_SIZE;
    }
}
