package com.example.combinedsimulations.ui

import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import com.google.android.material.tabs.TabLayout

/**
 * Shared wiring for the tabs at the top of every simulation screen:
 * the simulation itself, "How To" (how to use it) and "Info" (what the model is).
 *
 * Call SimTabs.setup(tabLayout, pane0, pane1, pane2) from the Activity: pane N is shown
 * when tab N is selected and the others are hidden.
 */
object SimTabs {

    fun setup(tabLayout: TabLayout, vararg panes: View) {
        fun show(position: Int) {
            for (i in panes.indices) {
                panes[i].visibility = if (i == position) View.VISIBLE else View.GONE
            }
        }

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                show(tab.position)
            }
            override fun onTabUnselected(tab: TabLayout.Tab) {}
            override fun onTabReselected(tab: TabLayout.Tab) {}
        })
        show(if (tabLayout.selectedTabPosition < 0) 0 else tabLayout.selectedTabPosition)

        widenFirstTab(tabLayout)
    }

    /**
     * The first tab carries the simulation's full name ("Artificial Physics
     * Optimization"), the others one or two short words. Sharing the width equally
     * between three tabs would cut the long name off on a phone, so the first tab gets
     * half the width and the others share the rest. TabLayout keeps its tabs in an
     * inner horizontal LinearLayout; if a future library version changes that, the
     * casts below simply do nothing and the tabs stay equal.
     */
    private fun widenFirstTab(tabLayout: TabLayout) {
        val strip = tabLayout.getChildAt(0) as? ViewGroup ?: return
        if (strip.childCount < 3) return
        for (i in 0 until strip.childCount) {
            val tabView = strip.getChildAt(i)
            val lp = tabView.layoutParams as? LinearLayout.LayoutParams ?: continue
            lp.width = 0
            lp.weight = if (i == 0) (strip.childCount - 1).toFloat() else 1f
            tabView.layoutParams = lp
        }
    }
}
