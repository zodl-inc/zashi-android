package co.electriccoin.zcash.ui.screen.qrcode

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cash.z.ecc.android.sdk.model.WalletAddress
import cash.z.ecc.sdk.ANDROID_STATE_FLOW_TIMEOUT
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.R
import co.electriccoin.zcash.ui.common.model.KeystoneAccount
import co.electriccoin.zcash.ui.common.model.LedgerAccount
import co.electriccoin.zcash.ui.common.model.ViewOnlyAccount
import co.electriccoin.zcash.ui.common.model.WalletAccount
import co.electriccoin.zcash.ui.common.model.ZodlAccount
import co.electriccoin.zcash.ui.common.usecase.CopyToClipboardUseCase
import co.electriccoin.zcash.ui.common.usecase.ObservePqAddressUseCase
import co.electriccoin.zcash.ui.common.usecase.ObserveSelectedWalletAccountUseCase
import co.electriccoin.zcash.ui.common.usecase.ShareQRUseCase
import co.electriccoin.zcash.ui.common.viewonly.ViewOnlyContent
import co.electriccoin.zcash.ui.design.component.ButtonState
import co.electriccoin.zcash.ui.design.component.ButtonStyle
import co.electriccoin.zcash.ui.design.util.Ellipsize
import co.electriccoin.zcash.ui.design.util.ImageResource
import co.electriccoin.zcash.ui.design.util.StringResource
import co.electriccoin.zcash.ui.design.util.stringRes
import co.electriccoin.zcash.ui.design.util.stringResByAddress
import co.electriccoin.zcash.ui.screen.qrcode.ext.fromReceiveAddressType
import co.electriccoin.zcash.ui.screen.receive.ReceiveAddressType
import co.electriccoin.zcash.ui.util.CURRENCY_TICKER
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import co.electriccoin.zcash.ui.design.R as DesignR

class QrCodeVM(
    observeSelectedWalletAccount: ObserveSelectedWalletAccountUseCase,
    addressTypeOrdinal: Int,
    private val copyToClipboard: CopyToClipboardUseCase,
    private val navigationRouter: NavigationRouter,
    private val shareQR: ShareQRUseCase,
    private val viewOnlyContent: ViewOnlyContent,
    observePqAddress: ObservePqAddressUseCase,
) : ViewModel() {
    private val addressType = ReceiveAddressType.fromOrdinal(addressTypeOrdinal)

    internal val state =
        combine(
            observeSelectedWalletAccount.require(),
            if (addressType == ReceiveAddressType.PqTransparent) observePqAddress.observe() else flowOf(null),
        ) { account, pqAddress ->
            val walletAddress = account.fromReceiveAddressType(addressType, pqAddress)

            if (walletAddress == null) {
                QrCodeState.Loading
            } else {
                val isPq = walletAddress is WalletAddress.PqTransparent
                QrCodeState.Prepared(
                    walletAddress = walletAddress,
                    formatterAddress =
                        stringResByAddress(
                            walletAddress.address,
                            if (walletAddress is WalletAddress.Transparent) Ellipsize.NONE else Ellipsize.MIDDLE
                        ),
                    onAddressCopy = { address -> onAddressCopyClick(address) },
                    onQrCodeShare = { onShareClick(it, walletAddress) },
                    onBack = ::onBack,
                    title = addressTitle(account, walletAddress),
                    warning = stringRes(R.string.pqMigration_qr_limitedSupport).takeIf { isPq },
                    badgeText = badgeTextOf(walletAddress),
                    badgeIcon = ImageResource.ByDrawable(DesignR.drawable.ic_alert_circle_outline).takeIf { isPq },
                    shareButton =
                        ButtonState(
                            text = stringRes(R.string.addressDetails_shareQR),
                            style = if (isPq) ButtonStyle.TERTIARY else ButtonStyle.PRIMARY,
                            icon = R.drawable.ic_share,
                            onClick = { onShareClick(walletAddress.address, walletAddress) }
                        ),
                    copyButton =
                        ButtonState(
                            text = stringRes(R.string.addressDetails_copyAddress),
                            style = if (isPq) ButtonStyle.PRIMARY else ButtonStyle.SECONDARY,
                            icon = R.drawable.ic_qr_copy,
                            onClick = { onAddressCopyClick(walletAddress.address) }
                        ),
                )
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(ANDROID_STATE_FLOW_TIMEOUT),
            initialValue = QrCodeState.Loading
        )

    private fun onBack() = navigationRouter.back()

    private fun badgeTextOf(walletAddress: WalletAddress) =
        stringRes(
            if (walletAddress is WalletAddress.Unified || walletAddress is WalletAddress.Sapling) {
                R.string.component_maxPrivacy
            } else {
                R.string.component_lowPrivacy
            }
        )

    private fun onShareClick(qrData: String, walletAddress: WalletAddress) {
        viewModelScope.launch {
            shareQR(
                qrData = qrData,
                shareText = stringRes(R.string.qr_code_share_chooser_text, CURRENCY_TICKER),
                sharePickerText = stringRes(R.string.qr_code_share_chooser_title, CURRENCY_TICKER),
                filenamePrefix = "zcash_address_qr_",
                centerIcon =
                    if (walletAddress is WalletAddress.Transparent || walletAddress is WalletAddress.PqTransparent) {
                        R.drawable.ic_zec_qr_transparent
                    } else {
                        R.drawable.ic_zec_qr_shielded
                    },
            )
        }
    }

    private fun addressTitle(account: WalletAccount, walletAddress: WalletAddress): StringResource =
        when (walletAddress) {
            is WalletAddress.Unified -> {
                when (account) {
                    is KeystoneAccount -> stringRes(R.string.qr_code_wallet_address_shielded_keystone)
                    is LedgerAccount -> stringRes(R.string.accounts_ledger_shieldedAddress)
                    is ViewOnlyAccount -> viewOnlyContent.receiveShieldedTitle
                    is ZodlAccount -> stringRes(R.string.accounts_zashi_shieldedAddress)
                }
            }

            is WalletAddress.Sapling -> {
                when (account) {
                    is KeystoneAccount -> stringRes(R.string.qr_code_wallet_address_sapling_keystone)

                    is LedgerAccount,
                    is ViewOnlyAccount,
                    is ZodlAccount -> stringRes(R.string.receive_saplingAddress)
                }
            }

            is WalletAddress.Transparent -> {
                when (account) {
                    is ViewOnlyAccount -> viewOnlyContent.receiveTransparentTitle

                    is KeystoneAccount,
                    is LedgerAccount,
                    is ZodlAccount -> stringRes(R.string.accounts_zashi_transparentAddress)
                }
            }

            is WalletAddress.PqTransparent -> {
                stringRes(R.string.pqMigration_receive_title)
            }

            else -> {
                error("Unsupported address type: $walletAddress")
            }
        }

    private fun onAddressCopyClick(address: String) = copyToClipboard(address)
}
