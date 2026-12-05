package co.electriccoin.zcash.ui.common.provider

import co.electriccoin.zcash.ui.common.provider.OhttpBuildConfiguration.PostQuantumValues

/**
 * Where the post-quantum OHTTP values of this build come from ([OhttpBuildConfiguration.PostQuantumValues]).
 *
 * The `app-config` dependency does not carry them yet, so both networks have none today. After the `app-config`
 * release that adds them, each network reads its constants of `AppConfig.Ohttp` here, `<NET>` being `MAINNET` or
 * `TESTNET`:
 *
 * - `signingPublicKeyV2Ed25519` = `SIGNING_PUBKEY_V2_ED25519_<NET>`
 * - `signingPublicKeyPq` = `SIGNING_PUBKEY_PQ_<NET>`
 * - `signingPublicKeyV2Ed25519Next` = `SIGNING_PUBKEY_V2_ED25519_NEXT_<NET>`
 * - `signingPublicKeyPqNext` = `SIGNING_PUBKEY_PQ_NEXT_<NET>`
 * - `minSigningGeneration` = `MIN_SIGNING_GENERATION_<NET>`
 * - `pqFloor` = `PQ_FLOOR_<NET>`
 * - `relayWeightsPublicKeyPq` = `RELAY_WEIGHTS_PUBKEY_PQ_<NET>`
 *
 * The values reach the SDK only with [OhttpBuildConfiguration.POST_QUANTUM_ENABLED] on.
 */
object OhttpPostQuantumAppConfig {
    val mainnet: PostQuantumValues = PostQuantumValues()

    val testnet: PostQuantumValues = PostQuantumValues()
}
