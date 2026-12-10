package co.electriccoin.zcash.ui.common.pqmigration

import androidx.navigation.NavGraphBuilder
import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.BuildConfig
import kotlinx.coroutines.flow.Flow

/*
 * ui-lib side of the seam to the feature-pq-migration module (feature modules depend on ui-lib, never the other
 * way around). ui-lib code talks to these interfaces; the module provides the implementations through Koin.
 */

/**
 * Whether the PQ migration is reachable and the synchronizer is wrapped in the PQ mock. Debug builds only: until core
 * supports PQ transparent funds the flow runs on a mock, so users must not reach it.
 *
 * RUST-PQ(mock): replace with a real flag (the NU8 height, a remote switch) once the Rust-backed implementation lands.
 */
val PQ_MIGRATION_ENABLED: Boolean = BuildConfig.DEBUG

/** Installs the PQ migration destinations into the wallet nav graph. */
interface PqMigrationNavContributor {
    fun contribute(navGraphBuilder: NavGraphBuilder)
}

/** Entry points into the PQ migration flow (More sheet, Pool Balances sheet, Home prompt). */
interface PqMigrationEntry {
    /** Kill switch: while false no entry point (More sheet, Pool Balances sheet) is shown. */
    val isEnabled: Boolean

    /** The wallet's PQ transparent address, or null while there is none (feature disabled or not derivable yet). */
    suspend fun getPqAddress(): String?

    /** Live balance already held at the PQ transparent address. */
    fun observePqBalance(): Flow<Zatoshi?>

    /** Whether the Home "New: Post Quantum Address" prompt is shown: enabled, a spendable wallet with funds to move. */
    fun observeIsHomePromptVisible(): Flow<Boolean>

    /** Opens the "Moving Funds to a Post Quantum Transparent Address" help sheet (the "?" of Select Funds, Review). */
    fun navigateToHelp()

    /** Opens the Quantum Safe address explainer (the info button of the Receive card). */
    fun navigateToAddressInfo()

    /** Opens the "Say Hello to Post Quantum" announcement sheet (the Home prompt's View button). */
    fun navigateToAnnouncement()

    /** Opens the first screen of the flow, depending on whether the intro was already seen. */
    fun navigateToPqMigration()
}
