package com.mealuet.create_originium_industry.compat.recipeviewer;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;

/** One snapshot per connection. Viewers may build their indexes on a worker thread. */
public final class ClientViewerData {
    private static volatile ViewerData current;

    private ClientViewerData() {}

    public static ViewerData get() {
        ViewerData snapshot = current;
        return snapshot != null ? snapshot : ViewerData.empty();
    }

    public static void replace(ViewerData snapshot) {
        current = snapshot;
        CreateOriginiumIndustry.LOGGER.debug("Received viewer data: {} basin gates, {} emissions, {} fuel ticks, {} mB",
                snapshot.processes().size(), snapshot.recipes().size() + snapshot.items().size() + snapshot.tags().size(),
                snapshot.fuelTicks(), snapshot.tankCapacity());
    }

    public static void clear() {
        current = null;
    }
}
