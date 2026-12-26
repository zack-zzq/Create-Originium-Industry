package com.mealuet.create_originium_industry.client;

import com.simibubi.create.foundation.item.ItemDescription;
import net.createmod.catnip.lang.FontHelper;
import net.minecraft.locale.Language;
import net.minecraft.world.item.Item;

import java.lang.ref.WeakReference;

/** Rewrap Create's cached hints when resource packs replace translations or fonts in the same locale. */
public final class WorkshopItemDescription extends ItemDescription.Modifier {
    private WeakReference<Language> lastLanguage = new WeakReference<>(null);

    public WorkshopItemDescription(Item item) {
        super(item, FontHelper.Palette.STANDARD_CREATE);
    }

    @Override
    protected boolean checkLocale() {
        Language language = Language.getInstance();
        if (lastLanguage.refersTo(language)) return false;
        // An item that is never hovered again must not keep an old translation table alive.
        lastLanguage = new WeakReference<>(language);
        return true;
    }
}
