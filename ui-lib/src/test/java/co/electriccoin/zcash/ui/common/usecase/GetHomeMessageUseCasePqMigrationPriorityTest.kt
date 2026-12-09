package co.electriccoin.zcash.ui.common.usecase

import co.electriccoin.zcash.ui.common.repository.HomeMessageData
import co.electriccoin.zcash.ui.common.repository.RuntimeMessage
import kotlin.test.Test
import kotlin.test.assertEquals

class GetHomeMessageUseCasePqMigrationPriorityTest {
    private fun message(
        runtime: RuntimeMessage? = null,
        pq: Boolean = true,
        coinholder: Boolean = false,
        tor: Boolean = false,
    ) = createHomeMessage(
        runtimeMessage = runtime,
        backup = WalletBackupData.Unavailable,
        isTorVisible = tor,
        isCurrencyConversionEnabled = false,
        isCoinholderPollingVisible = coinholder,
        isCrashReportingVisible = false,
        isPqMigrationVisible = pq,
    )

    @Test
    fun theQuantumSafePromptShowsWhenNothingMoreUrgentIs() {
        assertEquals(HomeMessageData.PqMigration, message())
    }

    @Test
    fun itOutranksTheOtherOptionalMessages() {
        assertEquals(HomeMessageData.PqMigration, message(coinholder = true, tor = true))
    }

    @Test
    fun aRuntimeMessageSuchAsSyncingStillWins() {
        val syncing = HomeMessageData.Syncing(progress = 0.4f)

        assertEquals(syncing, message(runtime = syncing, coinholder = true))
    }

    @Test
    fun itIsAnOptionalMessageWithTheHighestOptionalPriority() {
        val optional =
            listOf(
                HomeMessageData.CrashReport,
                HomeMessageData.EnableCurrencyConversion,
                HomeMessageData.EnableTor,
                HomeMessageData.CoinholderPolling,
            )

        assert(optional.all { it.priority < HomeMessageData.PqMigration.priority })
    }
}
