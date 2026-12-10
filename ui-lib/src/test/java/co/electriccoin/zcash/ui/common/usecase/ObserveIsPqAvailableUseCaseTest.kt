package co.electriccoin.zcash.ui.common.usecase

import cash.z.ecc.android.sdk.model.BlockHeight
import kotlin.test.Test
import kotlin.test.assertEquals

class ObserveIsPqAvailableUseCaseTest {
    private val activation = BlockHeight.new(3_600_000L)

    @Test
    fun nu8IsNotReachedWhileTheActivationHeightIsNotScheduled() {
        assertEquals(false, isNu8Reached(activationHeight = null, tip = BlockHeight.new(9_999_999L)))
    }

    @Test
    fun nu8IsNotReachedWhileTheChainTipIsUnknown() {
        assertEquals(false, isNu8Reached(activationHeight = activation, tip = null))
    }

    @Test
    fun nu8IsReachedFromTheActivationHeightOn() {
        assertEquals(false, isNu8Reached(activation, BlockHeight.new(3_599_999L)))
        assertEquals(true, isNu8Reached(activation, activation))
        assertEquals(true, isNu8Reached(activation, BlockHeight.new(3_600_001L)))
    }
}
