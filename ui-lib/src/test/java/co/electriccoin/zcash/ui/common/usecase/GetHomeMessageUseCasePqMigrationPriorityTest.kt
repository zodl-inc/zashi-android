package co.electriccoin.zcash.ui.common.usecase

import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.common.repository.HomeMessageData
import co.electriccoin.zcash.ui.common.repository.MigrationHomeMessage
import co.electriccoin.zcash.ui.common.repository.RuntimeMessage
import kotlin.test.Test
import kotlin.test.assertEquals

class GetHomeMessageUseCasePqMigrationPriorityTest {
    private fun message(
        runtime: RuntimeMessage? = null,
        pq: Boolean = true,
        coinholder: Boolean = false,
        tor: Boolean = false,
        backup: WalletBackupData = WalletBackupData.Unavailable,
    ) = createHomeMessage(
        runtimeMessage = runtime,
        backup = backup,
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
    fun itOutranksTheShieldFundsNudge() {
        val shield = HomeMessageData.ShieldFunds(Zatoshi(1_000L))

        assertEquals(HomeMessageData.PqMigration, message(runtime = shield))
    }

    @Test
    fun theShieldFundsNudgeStillShowsWithoutThePrompt() {
        val shield = HomeMessageData.ShieldFunds(Zatoshi(1_000L))

        assertEquals(shield, message(runtime = shield, pq = false))
    }

    @Test
    fun itOutranksTheOrchardMigrationBanner() {
        val migration = object : MigrationHomeMessage() {}

        assertEquals(HomeMessageData.PqMigration, message(runtime = migration))
        assertEquals(migration, message(runtime = migration, pq = false))
    }

    @Test
    fun itOutranksTheBackupMessage() {
        val backup = WalletBackupData.Available(WalletBackupLockoutDuration.TWO_DAYS)

        assertEquals(HomeMessageData.PqMigration, message(backup = backup))
    }

    @Test
    fun everyStatusMessageStillWins() {
        listOf(
            HomeMessageData.Syncing(0.4f),
            HomeMessageData.Resyncing(0.4f),
            HomeMessageData.Restoring(isSpendable = true, progress = 0.4f),
            HomeMessageData.Disconnected,
            HomeMessageData.Updating,
        ).forEach { status -> assertEquals(status, message(runtime = status)) }
    }

    @Test
    fun theHysteresisNeverHidesItAfterASyncMessage() {
        val pq = HomeMessageData.PqMigration
        val syncing = HomeMessageData.Syncing(1f)

        assertEquals(pq, prioritizeHomeMessage(message = pq, lastMessage = syncing, lastShownMessage = syncing))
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
