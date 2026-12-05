package com.biomancy_jei.jei;

import com.biomancy_jei.BiomancyJei;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.hp.hpslib.jei.compat.AbstractJeiCategory;
import org.hp.hpslib.jei.compat.JeiRecipeKey;
import org.hp.hpslib.jei.compat.JeiSlotCompat;
import org.hp.hpslib.jei.widget.ScrollableSlotPanelWidget;
import org.hp.hpslib.jei.widget.SlotPlacement;
import org.hp.hpslib.layout.JeiLayout;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

// 定义原初摇篮页面的固定布局和滚动区域。
public final class CradleRecipeCategory extends AbstractJeiCategory<CradleRecipe> {
    private static final Logger LOGGER = LoggerFactory.getLogger(CradleRecipeCategory.class);
    public static final JeiRecipeKey<CradleRecipe> RECIPE_KEY = JeiRecipeKey.create(BiomancyJei.MOD_ID, "primordial_cradle", CradleRecipe.class);
    public static final int WIDTH = 164;
    public static final int ACTIVATION_Y = 20;
    public static final int OUTPUT_Y = 42;
    public static final int MOB_X = 4;
    public static final int MOB_Y = 53;
    public static final int MOB_WIDTH = 160;
    public static final int MOB_HEIGHT = 18;
    public static final int TRIBUTE_X = 4;
    public static final int TRIBUTES_Y = 73;
    public static final int TRIBUTE_Y = 83;
    public static final int TRIBUTE_WIDTH = 160;
    public static final int TRIBUTE_HEIGHT = 97;
    public static final int MIN_TRIBUTE_HEIGHT = 36;
    public static final int ACTIVATION_MAX_LINES = 2;
    public static final int SLOT_SIZE = 18;
    public static final int COLUMNS = 8;
    private final ItemStack cradle;

    public CradleRecipeCategory(IGuiHelper guiHelper, ItemStack cradle) {
        super(RECIPE_KEY, Component.translatable("jei.biomancy_jei.cradle"), guiHelper.createDrawableItemStack(cradle));
        this.cradle = cradle;
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return TRIBUTE_Y + getTributeHeight(JeiLayout.maxRecipeHeight());
    }

    public static int getTributeHeight(int availableHeight) {
        return JeiLayout.fitViewport(availableHeight, TRIBUTE_Y, MIN_TRIBUTE_HEIGHT, TRIBUTE_HEIGHT);
    }

    @Override
    protected @Nullable Identifier getRecipeId(CradleRecipe recipe) {
        return recipe.id();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, CradleRecipe recipe, IFocusGroup focuses) {
        // 固定展示原初摇篮，并为生物和投喂物品创建由滚动控件定位的槽位。
        LOGGER.debug("Registering cradle slot tooltips: mobs={}, tributes={}", recipe.mobs().size(), recipe.tributes().size());
        JeiSlotCompat.addItem(builder.addInputSlot(74, 2).setStandardSlotBackground(), cradle);
        for (CradleRecipe.CradleMob mob : recipe.mobs()) {
            JeiSlotCompat.addItem(builder.addSlot(RecipeIngredientRole.OUTPUT, 0, 0).setStandardSlotBackground(), mob.egg())
                    .addRichTooltipCallback((slot, tooltip) -> addMobTooltip(tooltip, mob));
        }
        for (CradleRecipe.CradleTribute tribute : recipe.tributes()) {
            JeiSlotCompat.addItem(builder.addSlot(RecipeIngredientRole.INPUT, 0, 0).setStandardSlotBackground(), tribute.item())
                    .addRichTooltipCallback((slot, tooltip) -> addTributeTooltip(tooltip, tribute));
        }

        // 将所有可查询的生物刷怪蛋和投喂物品加入 JEI 搜索入口。
        JeiSlotCompat.addInvisibleItem(builder, RecipeIngredientRole.INPUT, recipe.cradle());
        JeiSlotCompat.addInvisibleItems(builder, RecipeIngredientRole.OUTPUT, recipe.mobs().stream().map(CradleRecipe.CradleMob::egg).toList());
        JeiSlotCompat.addInvisibleItems(builder, RecipeIngredientRole.INPUT, recipe.tributes().stream().map(CradleRecipe.CradleTribute::item).toList());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, CradleRecipe recipe, IFocusGroup focuses) {
        // 按固定槽位顺序拆分摇篮、生物刷怪蛋和投喂物品，交给共享滚动控件统一绘制和交互。
        List<IRecipeSlotDrawable> slots = builder.getRecipeSlots().getSlots();
        int mobStart = 1;
        int mobEnd = Math.min(mobStart + recipe.mobs().size(), slots.size());
        int tributeEnd = Math.min(mobEnd + recipe.tributes().size(), slots.size());
        List<IRecipeSlotDrawable> mobSlots = new ArrayList<>(slots.subList(mobStart, mobEnd));
        List<IRecipeSlotDrawable> tributeSlots = new ArrayList<>(slots.subList(mobEnd, tributeEnd));
        int height = getHeight();

        List<SlotPlacement> mobPlacements = getMobPlacements(mobSlots.size()).stream()
                .map(placement -> new SlotPlacement(MOB_X + placement.x(), MOB_Y + placement.y()))
                .toList();
        List<SlotPlacement> tributePlacements = getTributePlacements(tributeSlots.size());

        List<IRecipeSlotDrawable> managedSlots = new ArrayList<>(mobSlots.size() + tributeSlots.size());
        managedSlots.addAll(mobSlots);
        managedSlots.addAll(tributeSlots);

        ScrollableSlotPanelWidget.builder(0, 0, WIDTH, height)
                .viewportBounds(TRIBUTE_X, TRIBUTE_Y, TRIBUTE_WIDTH, height - TRIBUTE_Y)
                .contentHeight(getTributeContentHeight(recipe.tributes().size()))
                .fixedSlots(mobSlots, mobPlacements)
                .slots(tributeSlots, tributePlacements)
                .build()
                .register(builder, managedSlots);
    }

    @Override
    public void draw(CradleRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphicsExtractor guiGraphics, double mouseX, double mouseY) {
        // 绘制两段说明文字，投喂物品底板由滚动控件按实际高度绘制。
        Minecraft minecraft = Minecraft.getInstance();
        Component activation = Component.translatable("jei.biomancy_jei.cradle.activation");
        Component output = Component.translatable("jei.biomancy_jei.cradle.output");
        Component tributes = Component.translatable("jei.biomancy_jei.cradle.tributes");
        drawCenteredWrappedText(guiGraphics, minecraft.font, activation, ACTIVATION_Y, 0xFF404040);
        guiGraphics.text(minecraft.font, output, WIDTH / 2 - minecraft.font.width(output) / 2, OUTPUT_Y, 0xFF404040, false);
        guiGraphics.text(minecraft.font, tributes, WIDTH / 2 - minecraft.font.width(tributes) / 2, TRIBUTES_Y, 0xFF404040, false);
    }

    // 追加生物召唤条件提示到 JEI 槽位 tooltip。
    static void addMobTooltip(ITooltipBuilder tooltip, CradleRecipe.CradleMob mob) {
        tooltip.add(Component.translatable("jei.biomancy_jei.cradle.condition.title").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("jei.biomancy_jei.cradle.condition.header").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(mob.condition().translationKey()).withStyle(ChatFormatting.GRAY));
    }

    // 追加投喂物品的六项属性修正到 JEI 槽位 tooltip。
    static void addTributeTooltip(ITooltipBuilder tooltip, CradleRecipe.CradleTribute tribute) {
        tooltip.add(Component.translatable("jei.biomancy_jei.cradle.tribute.modifiers").withStyle(ChatFormatting.GRAY));
        if (tribute.biomass() != 0) tooltip.add(Component.translatable("jei.biomancy_jei.cradle.tribute.biomass", signed(tribute.biomass())).withStyle(ChatFormatting.GRAY));
        if (tribute.lifeEnergy() != 0) tooltip.add(Component.translatable("jei.biomancy_jei.cradle.tribute.life_energy", signed(tribute.lifeEnergy())).withStyle(ChatFormatting.GRAY));
        if (tribute.success() != 0) tooltip.add(Component.translatable("jei.biomancy_jei.cradle.tribute.success", signed(tribute.success())).withStyle(ChatFormatting.GRAY));
        if (tribute.hostile() != 0) tooltip.add(Component.translatable("jei.biomancy_jei.cradle.tribute.hostile", signed(tribute.hostile())).withStyle(ChatFormatting.GRAY));
        if (tribute.anomaly() != 0) tooltip.add(Component.translatable("jei.biomancy_jei.cradle.tribute.anomaly", signed(tribute.anomaly())).withStyle(ChatFormatting.GRAY));
        if (tribute.disease() != 0) tooltip.add(Component.translatable("jei.biomancy_jei.cradle.tribute.disease", signed(tribute.disease())).withStyle(ChatFormatting.GRAY));
    }

    private static String signed(int value) {
        return value > 0 ? "+" + value : Integer.toString(value);
    }

    // 计算生物刷怪蛋居中的一行槽位坐标。
    public static List<SlotPlacement> getMobPlacements(int count) {
        List<SlotPlacement> placements = new ArrayList<>();
        int startX = Math.max(0, (MOB_WIDTH - count * SLOT_SIZE) / 2);
        for (int index = 0; index < count; index++) {
            placements.add(new SlotPlacement(startX + index * SLOT_SIZE, 0));
        }
        return placements;
    }

    // 计算投喂物品网格坐标，滚动控件会将这些坐标映射到视口。
    public static List<SlotPlacement> getTributePlacements(int count) {
        List<SlotPlacement> placements = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            placements.add(new SlotPlacement(index % COLUMNS * SLOT_SIZE, index / COLUMNS * SLOT_SIZE));
        }
        return placements;
    }

    // 根据投喂物品数量计算未裁剪内容高度。
    public static int getTributeContentHeight(int count) {
        int rows = Math.max(1, (count + COLUMNS - 1) / COLUMNS);
        return rows * SLOT_SIZE;
    }

    // 在 JEI 与 EMI 页面宽度内自动换行并居中绘制说明文字。
    public static void drawCenteredWrappedText(GuiGraphicsExtractor guiGraphics, Font font, Component text, int y, int color) {
        List<FormattedCharSequence> lines = font.split(text, WIDTH - 4);
        for (int index = 0; index < Math.min(lines.size(), ACTIVATION_MAX_LINES); index++) {
            FormattedCharSequence line = lines.get(index);
            guiGraphics.text(font, line, WIDTH / 2 - font.width(line) / 2, y + index * 10, color, false);
        }
    }
}
