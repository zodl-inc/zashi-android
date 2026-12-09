package co.electriccoin.zcash.ui.common.pqmigration

import androidx.navigation.NavGraphBuilder

/*
 * ui-lib side of the seam to the feature-pq-migration module (feature modules depend on ui-lib, never the other
 * way around). ui-lib code talks to these interfaces; the module provides the implementations through Koin.
 */

/** Installs the PQ migration destinations into the wallet nav graph. */
interface PqMigrationNavContributor {
    fun contribute(navGraphBuilder: NavGraphBuilder)
}

/** Entry points into the PQ migration flow (More sheet, Pool Balances sheet, Home prompt). */
interface PqMigrationEntry {
    /** Opens the first screen of the flow, depending on whether the intro was already seen. */
    fun navigateToPqMigration()
}
