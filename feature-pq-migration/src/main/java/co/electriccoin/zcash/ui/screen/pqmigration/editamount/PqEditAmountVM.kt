package co.electriccoin.zcash.ui.screen.pqmigration.editamount

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cash.z.ecc.android.sdk.PqMigrationBalances
import cash.z.ecc.android.sdk.PqMigrationSdk
import cash.z.ecc.android.sdk.PqSourcePool
import cash.z.ecc.android.sdk.ext.convertZatoshiToZec
import cash.z.ecc.android.sdk.ext.convertZecToZatoshi
import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.model.stateIn
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepository
import co.electriccoin.zcash.ui.common.repository.PqSelection
import co.electriccoin.zcash.ui.design.R
import co.electriccoin.zcash.ui.design.component.ChipButtonState
import co.electriccoin.zcash.ui.design.component.NumberTextFieldInnerState
import co.electriccoin.zcash.ui.design.component.NumberTextFieldState
import co.electriccoin.zcash.ui.design.component.SendMaxChipState
import co.electriccoin.zcash.ui.design.util.StringResource
import co.electriccoin.zcash.ui.design.util.stringRes
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal

/**
 * Edits the amount per shielded pool as a draft; the selection repository is only written by Done, so back (or
 * dismissing the drawer) discards the changes.
 */
class PqEditAmountVM(
    private val navigationRouter: NavigationRouter,
    private val selectionRepository: PqMigrationSelectionRepository,
    private val pqMigrationSdk: PqMigrationSdk,
) : ViewModel() {
    private data class Draft(
        val editedPool: PqSourcePool? = null,
        val texts: Map<PqSourcePool, NumberTextFieldInnerState> = emptyMap(),
        val isEmptySectionExpanded: Boolean = false,
    )

    private val draft = MutableStateFlow(Draft())

    val state: StateFlow<PqEditAmountState?> =
        combine(draft, selectionRepository.selection, pqMigrationSdk.observeBalances(), ::createState).stateIn(this)

    private fun createState(
        draft: Draft,
        selection: PqSelection,
        balances: PqMigrationBalances
    ): PqEditAmountState {
        val (withFunds, withoutFunds) = PqSelection.shieldedPools.partition { balances[it].value > 0 }
        val edited = draft.editedPool?.takeIf { it in withFunds } ?: withFunds.firstOrNull()
        val amounts = withFunds.associateWith { amountOf(it, draft, selection, balances) }
        val isValid = withFunds.all { amounts.getValue(it) != null }
        val moving = Zatoshi(amounts.values.sumOf { it?.value ?: 0L })
        return PqEditAmountState.create(
            pools =
                withFunds.map { pool ->
                    PqEditAmountState.ChipPoolState(
                        chip = ChipButtonState(text = pool.label(), onClick = { onPoolClick(pool) }),
                        isSelected = pool == edited
                    )
                },
            emptyPools =
                withoutFunds.takeIf { it.isNotEmpty() }?.let { pools ->
                    PqEditAmountState.EmptyPoolsState(
                        title = stringRes(R.string.pqMigration_editAmount_emptyPools),
                        isExpanded = draft.isEmptySectionExpanded,
                        pools = pools.map { stringRes(R.string.pqMigration_editAmount_emptyPool, it.label()) },
                        onToggle = ::onEmptyPoolsToggle
                    )
                },
            editedPool = edited?.let { createEditedPool(it, draft, selection, balances, amounts[it]) },
            moving =
                stringRes(
                    R.string.pqMigration_editAmount_moving,
                    stringRes(moving),
                    stringRes(balances.shielded)
                ),
            isDoneEnabled = isValid,
            onDoneClick = ::onDoneClick,
            onBack = ::onBack
        )
    }

    private fun createEditedPool(
        pool: PqSourcePool,
        draft: Draft,
        selection: PqSelection,
        balances: PqMigrationBalances,
        amount: Zatoshi?,
    ): PqEditAmountState.EditedPoolState {
        val balance = balances[pool]
        val exceeds = amount == null && textOf(pool, draft, selection, balances).amount != null
        return PqEditAmountState.EditedPoolState(
            name = pool.label(),
            spendable = stringRes(R.string.pqMigration_editAmount_spendable, stringRes(balance)),
            amountLabel = stringRes(R.string.pqMigration_editAmount_amount),
            amount =
                NumberTextFieldState(
                    innerState = textOf(pool, draft, selection, balances),
                    explicitError = stringRes(R.string.pqMigration_editAmount_exceeds).takeIf { exceeds },
                    onValueChange = { text -> onAmountChange(pool, text) }
                ),
            maxChip =
                SendMaxChipState(
                    isEnabled = amount != balance,
                    onClick = { onAmountChange(pool, NumberTextFieldInnerState.fromAmount(balance.toZec())) }
                )
        )
    }

    private fun textOf(
        pool: PqSourcePool,
        draft: Draft,
        selection: PqSelection,
        balances: PqMigrationBalances
    ) = draft.texts[pool]
        ?: NumberTextFieldInnerState.fromAmount(selection.shieldedAmount(pool, balances).toZec())

    /** The amount typed for [pool] in zatoshi, or null when it is not a valid amount within the balance. */
    private fun amountOf(
        pool: PqSourcePool,
        draft: Draft,
        selection: PqSelection,
        balances: PqMigrationBalances
    ): Zatoshi? {
        val text = textOf(pool, draft, selection, balances)
        return when {
            text.innerTextFieldState.value.isEmpty() -> Zatoshi(0L)
            else -> text.amount?.convertZecToZatoshi()?.takeIf { it.value <= balances[pool].value }
        }
    }

    private fun onPoolClick(pool: PqSourcePool) = draft.update { it.copy(editedPool = pool) }

    private fun onEmptyPoolsToggle() = draft.update { it.copy(isEmptySectionExpanded = !it.isEmptySectionExpanded) }

    private fun onAmountChange(
        pool: PqSourcePool,
        text: NumberTextFieldInnerState
    ) = draft.update { it.copy(texts = it.texts + (pool to text)) }

    private suspend fun commit() {
        val balances = pqMigrationSdk.observeBalances().first()
        val current = draft.value
        val selection = selectionRepository.selection.value
        current.texts.keys.forEach { pool ->
            val amount = amountOf(pool, current, selection, balances) ?: return@forEach
            // A pool moving its whole balance goes back to following "max".
            selectionRepository.setShieldedAmount(pool, amount.takeIf { it != balances[pool] })
        }
    }

    private var doneJob: Job? = null

    private fun onDoneClick() {
        if (doneJob?.isActive == true) return
        doneJob =
            viewModelScope.launch {
                commit()
                navigationRouter.back()
            }
    }

    private fun onBack() {
        doneJob?.cancel()
        navigationRouter.back()
    }
}

private fun PqSourcePool.label(): StringResource =
    when (this) {
        PqSourcePool.ORCHARD -> stringRes(R.string.balance_breakdown_pool_orchard)
        PqSourcePool.SAPLING -> stringRes(R.string.balance_breakdown_pool_sapling)
        PqSourcePool.IRONWOOD -> stringRes(R.string.balance_breakdown_pool_ironwood)
        PqSourcePool.TRANSPARENT -> stringRes(R.string.pqMigration_selectFunds_transparent)
    }

private fun Zatoshi.toZec(): BigDecimal = convertZatoshiToZec()
