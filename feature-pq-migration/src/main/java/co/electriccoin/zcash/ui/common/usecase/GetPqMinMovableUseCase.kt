package co.electriccoin.zcash.ui.common.usecase

import cash.z.ecc.android.sdk.exception.TransactionEncoderException
import cash.z.ecc.android.sdk.model.BlockHeight
import cash.z.ecc.android.sdk.model.PqDraw
import cash.z.ecc.android.sdk.model.TransactionPool
import cash.z.ecc.android.sdk.model.Zatoshi
import cash.z.ecc.android.sdk.model.ZcashNetwork
import cash.z.ecc.android.sdk.model.Zip317
import co.electriccoin.zcash.spackle.Twig
import co.electriccoin.zcash.ui.common.datasource.AccountDataSource
import co.electriccoin.zcash.ui.common.model.isProposalTooLarge
import co.electriccoin.zcash.ui.common.provider.SynchronizerProvider
import co.electriccoin.zcash.ui.common.repository.pqMinMovable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.transformWhile

/**
 * Before the network is known: the fees from before ZIP 2009, a PQ coin spend of 265,000 zatoshi (53 logical actions
 * at 5,000) and a move of 10,000. Their [pqMinMovable] equals what the SDK fees give at the first block of Sapling.
 */
private const val UNKNOWN_NETWORK_PQ_COIN_SPEND_FEE_ZATOSHI = 265_000L
private const val UNKNOWN_NETWORK_MOVE_FEE_ZATOSHI = 10_000L

/** The ZIP 317 fees at one height: spending one PQ coin later, and the smallest move. */
data class PqFees(
    val coinSpendFee: Zatoshi,
    val moveFee: Zatoshi
) {
    val minMovable get() = pqMinMovable(coinSpendFee, moveFee)
}

/**
 * One answer for the minimum of exact sources. [isSettled] when the SDK priced the move while the chain tip was known;
 * an answer that is null, the fallback, or priced without a tip is asked again on the next tip.
 */
private data class PricedMove(
    val price: PqMovePrice,
    val isSettled: Boolean
)

/** What the SDK answered when asked to price the move of exact sources. */
sealed interface PqMovePrice {
    /** The least the sources must move: the PQ coin spend fee plus the SDK's move fee. */
    data class Minimum(
        val amount: Zatoshi
    ) : PqMovePrice

    /** The SDK cannot price the move (or there is nothing to move): the move stays disabled without a message. */
    data object Unpriced : PqMovePrice

    /** The sources would spend too many notes for one transaction, so the user must move a smaller amount. */
    data object TooLarge : PqMovePrice
}

/** The fees last computed from a known chain tip, and the network they belong to. */
private data class KnownFees(
    val network: ZcashNetwork,
    val fees: PqFees
)

/**
 * The smallest balance worth moving to PQ transparent, from the SDK's height-based ZIP 317 fees at the block after the
 * chain tip (see [pqMinMovable]). While no height is known (a cold start, or a synchronizer rebuild such as a server
 * switch) it keeps the fees last computed from a tip of the same network, so rows and minimums do not jump to the
 * fallback and back. Only when no tip was ever seen it uses the first block of Sapling, which gives the higher fee from
 * before ZIP 2009, so Review is held disabled rather than enabled and then taken away.
 *
 * [observe] with sources is the minimum of one exact move: the PQ coin spend fee plus the SDK's
 * [getPqMoveFee][cash.z.ecc.android.sdk.Synchronizer.getPqMoveFee] for those sources.
 */
class GetPqMinMovableUseCase(
    private val synchronizerProvider: SynchronizerProvider,
    private val accountDataSource: AccountDataSource,
    private val pqCoinSpendFee: suspend (ZcashNetwork, BlockHeight) -> Zatoshi = Zip317::pqCoinSpendFee,
    private val minimumFee: suspend (ZcashNetwork, BlockHeight) -> Zatoshi = Zip317::minimumFee,
) {
    @Volatile
    private var lastKnown: KnownFees? = null

    fun observe(): Flow<Zatoshi> = observeFees().map { it.minMovable }.distinctUntilChanged()

    /**
     * The ZIP 317 fees at the chain tip, one networkHeight collection per collector. A screen that needs both the
     * threshold and the minimum of exact sources shares one collection and passes it to [observe] with fees.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeFees(): Flow<PqFees> =
        synchronizerProvider.synchronizer
            .flatMapLatest { synchronizer ->
                if (synchronizer == null) {
                    flowOf(lastKnown?.fees ?: unknownNetworkFees())
                } else {
                    synchronizer.networkHeight.map { tip -> feesAtTip(synchronizer.network, tip) }
                }
            }.distinctUntilChanged()

    /**
     * The least [sources] must move: the PQ coin spend fee plus the SDK's move fee of exactly these sources. While
     * the move is not active or the wallet must sync first, the move fee is the ZIP 317 minimum fee, as for [observe].
     * Null when there is nothing to move or the SDK cannot price the move, which keeps the move disabled.
     */
    fun observe(sources: Map<TransactionPool, PqDraw>): Flow<Zatoshi?> = observe(sources, observeFees())

    /** [observe] of [sources], with the reason when the move cannot be priced: [PqMovePrice.TooLarge] or not. */
    fun observePrice(sources: Map<TransactionPool, PqDraw>): Flow<PqMovePrice> = observePrice(sources, observeFees())

    /**
     * [observe] of [sources] that follows [fees], a collection of [observeFees] the caller shares. An unsettled answer
     * (null, the fallback, or priced while the chain tip was unknown) is asked again on each new chain tip until the
     * SDK answers at a known tip; a settled one is not asked again per tip. So the SDK is called once per fees change,
     * plus once per new tip while the answer is unsettled.
     */
    fun observe(
        sources: Map<TransactionPool, PqDraw>,
        fees: Flow<PqFees>
    ): Flow<Zatoshi?> = observePrice(sources, fees).map { (it as? PqMovePrice.Minimum)?.amount }.distinctUntilChanged()

    /**
     * [observe] with the reason of an unanswered price: [PqMovePrice.TooLarge] when the SDK refuses the sources as too
     * large for one transaction (a settled answer, asked again only when the fees or the balances change),
     * [PqMovePrice.Unpriced] for any other failure or when there is nothing to move.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observePrice(
        sources: Map<TransactionPool, PqDraw>,
        fees: Flow<PqFees>
    ): Flow<PqMovePrice> =
        if (sources.isEmpty()) {
            flowOf(PqMovePrice.Unpriced)
        } else {
            fees
                .flatMapLatest { fee ->
                    retryTokens()
                        .mapLatest { priced(sources, fee) }
                        .transformWhile { priced ->
                            emit(priced.price)
                            !priced.isSettled
                        }
                }.distinctUntilChanged()
        }

    /** Once at the start, then on every new known chain tip, including the same height after a synchronizer rebuild. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun retryTokens(): Flow<Unit> =
        synchronizerProvider.synchronizer
            .flatMapLatest { synchronizer -> synchronizer?.networkHeight ?: flowOf(null) }
            .distinctUntilChanged()
            .drop(1)
            .filterNotNull()
            .map { }
            .onStart { emit(Unit) }

    /**
     * The minimum of [sources] at [fees]. While the move is not active or the wallet must sync first, the move fee is
     * the ZIP 317 minimum fee, as for [observe]. Any other failure leaves the move unpriced, so it stays disabled
     * instead of crashing.
     */
    @Suppress("TooGenericExceptionCaught")
    /**
     * Prices [sources] with the SDK. A too-large answer is final for these sources: the note count does not change with
     * the chain tip, so it is asked again only when the fees or the balances change.
     */
    private suspend fun priced(
        sources: Map<TransactionPool, PqDraw>,
        fees: PqFees
    ): PricedMove =
        try {
            val synchronizer = synchronizerProvider.getSynchronizer()
            val isTipKnown = synchronizer.networkHeight.value != null
            val moveFee = synchronizer.getPqMoveFee(accountDataSource.getSelectedAccount().sdkAccount, sources)
            PricedMove(PqMovePrice.Minimum(pqMinMovable(fees.coinSpendFee, moveFee)), isSettled = isTipKnown)
        } catch (e: CancellationException) {
            throw e
        } catch (_: TransactionEncoderException.PqMigrationNotActiveException) {
            PricedMove(PqMovePrice.Minimum(fees.minMovable), isSettled = false)
        } catch (_: TransactionEncoderException.ProposalSyncRequiredException) {
            PricedMove(PqMovePrice.Minimum(fees.minMovable), isSettled = false)
        } catch (e: Exception) {
            if (e.isProposalTooLarge()) {
                Twig.warn { "getPqMoveFee refused the sources as too large for one transaction" }
                PricedMove(PqMovePrice.TooLarge, isSettled = true)
            } else {
                Twig.warn { "getPqMoveFee failed, the move stays unpriced: ${e::class.simpleName}: ${e.message}" }
                PricedMove(PqMovePrice.Unpriced, isSettled = false)
            }
        }

    private suspend fun feesAtTip(
        network: ZcashNetwork,
        tip: BlockHeight?
    ): PqFees =
        if (tip == null) {
            lastKnown?.takeIf { it.network == network }?.fees
                ?: feesAt(network, network.saplingActivationHeight)
        } else {
            feesAt(network, BlockHeight.new(tip.value + 1)).also { lastKnown = KnownFees(network, it) }
        }

    private suspend fun feesAt(
        network: ZcashNetwork,
        target: BlockHeight
    ) = PqFees(pqCoinSpendFee(network, target), minimumFee(network, target))
}

private fun unknownNetworkFees() =
    PqFees(Zatoshi(UNKNOWN_NETWORK_PQ_COIN_SPEND_FEE_ZATOSHI), Zatoshi(UNKNOWN_NETWORK_MOVE_FEE_ZATOSHI))
