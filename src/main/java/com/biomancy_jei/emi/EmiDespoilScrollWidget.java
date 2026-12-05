package com.biomancy_jei.emi;

import com.biomancy_jei.jei.DespoilRecipe;
import com.biomancy_jei.jei.DespoilRecipeCategory;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.stack.EmiStack;
import org.hp.hpslib.emi.EmiScrollEntry;
import org.hp.hpslib.emi.EmiScrollPanelWidget;
import org.hp.hpslib.jei.widget.SlotPlacement;

import java.util.ArrayList;
import java.util.List;

// 在 EMI 信息页中基于 HPSlib 共享滚动面板展示生物刷怪蛋。
public final class EmiDespoilScrollWidget extends EmiScrollPanelWidget {
    public EmiDespoilScrollWidget(EmiRecipe recipe, DespoilRecipe despoilRecipe, int x, int y, int width, int height) {
        super(
                recipe,
                buildEntries(despoilRecipe),
                x,
                y,
                width,
                height,
                DespoilRecipeCategory.getTargetContentHeight(despoilRecipe),
                DespoilRecipeCategory.SLOT_SIZE,
                true
        );
    }

    // 按与 JEI 一致的网格布局构造 EMI 滚动槽位条目。
    private static List<EmiScrollEntry> buildEntries(DespoilRecipe despoilRecipe) {
        List<SlotPlacement> placements = DespoilRecipeCategory.getTargetPlacements(despoilRecipe);
        List<EmiScrollEntry> entries = new ArrayList<>(placements.size());
        for (int index = 0; index < despoilRecipe.targets().size() && index < placements.size(); index++) {
            SlotPlacement placement = placements.get(index);
            entries.add(EmiScrollEntry.slot(placement.x(), placement.y(), EmiStack.of(despoilRecipe.targets().get(index)), List.of()));
        }
        return entries;
    }
}
