package co.electriccoin.zcash.ui.common.usecase

import co.electriccoin.zcash.ui.common.datasource.AccountDataSource
import co.electriccoin.zcash.ui.common.model.WalletAccount
import co.electriccoin.zcash.ui.common.model.ZodlAccount
import co.electriccoin.zcash.ui.common.provider.IsPqBannerDismissedStorageProvider
import kotlinx.coroutines.flow.first

/**
 * Retires the Home "New: Post Quantum Address" prompt for good the first time the selected account holds spendable PQ
 * funds, even funds the prompt never announced (iOS `SmartBannerStore`). Launched once from the application class, so
 * the dismissal is written once and not from the flow that shows the prompt. Returns at once when the prompt is
 * already retired.
 */
class ObservePqHomePromptRetirementUseCase(
    private val accountDataSource: AccountDataSource,
    private val isBannerDismissed: IsPqBannerDismissedStorageProvider,
) {
    suspend operator fun invoke() {
        if (isBannerDismissed.observe().first() == true) return
        accountDataSource.selectedAccount.first { it.hasSpendablePqFunds() }
        isBannerDismissed.store(true)
    }

    /** Read from one account object, so the kind and the balance always belong to the same account. */
    private fun WalletAccount?.hasSpendablePqFunds() =
        ((this as? ZodlAccount)?.pqTransparentBalance?.spendable?.value ?: 0L) > 0L
}
