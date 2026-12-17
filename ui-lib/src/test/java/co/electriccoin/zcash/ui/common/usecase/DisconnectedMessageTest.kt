package co.electriccoin.zcash.ui.common.usecase

import co.electriccoin.zcash.ui.common.repository.ConnectionProblem
import co.electriccoin.zcash.ui.common.repository.HomeMessageData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * [disconnectedMessageFor] (MOB-3042): the SDK's DISCONNECTED covers an offline phone and a server that doesn't answer,
 * so the phone's own connection decides which one the banner names.
 */
class DisconnectedMessageTest {
    @Test
    fun noBannerBeforeEitherGraceRunsOut() {
        listOf(true, false).forEach { isOnline ->
            assertNull(disconnectedMessageFor(isDisconnectedSustained = false, isOfflineSustained = false, isOnline))
        }
    }

    @Test
    fun anOnlinePhoneThatCanNotReachTheServerGetsCanNotReachTheServer() {
        assertEquals(
            HomeMessageData.Disconnected(ConnectionProblem.SERVER_UNREACHABLE),
            disconnectedMessageFor(isDisconnectedSustained = true, isOfflineSustained = false, isOnline = true)
        )
    }

    @Test
    fun anOfflinePhoneGetsOfflineEvenBeforeTheSdkReportsDisconnected() {
        assertEquals(
            HomeMessageData.Disconnected(ConnectionProblem.OFFLINE),
            disconnectedMessageFor(isDisconnectedSustained = false, isOfflineSustained = true, isOnline = false)
        )
    }

    @Test
    fun offlineWinsWhileBothHold() {
        assertEquals(
            HomeMessageData.Disconnected(ConnectionProblem.OFFLINE),
            disconnectedMessageFor(isDisconnectedSustained = true, isOfflineSustained = true, isOnline = false)
        )
    }

    @Test
    fun aPhoneThatJustWentOfflineDuringAnOutageReadsOffline() {
        assertEquals(
            HomeMessageData.Disconnected(ConnectionProblem.OFFLINE),
            disconnectedMessageFor(isDisconnectedSustained = true, isOfflineSustained = false, isOnline = false)
        )
    }
}
