package com.kve.client.gui.studio;

import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Screen that hosts editors as tabs (the Studio, editing several recipes at once). Hosted editors
 * return to their container when a picker closes via {@link KveStudioShell#reclaimIfHosted} and leave
 * with {@link KveStudioShell#exitIfHosted}.
 */
@OnlyIn(Dist.CLIENT)
public interface KveTabHost {

    /** True if {@code tab} is an editor this screen is showing right now. */
    boolean hostsActive(Screen tab);

    /** Closes the container (what "Back" does from a hosted editor). */
    void exitHost();
}
