package com.karta.budget.data.notification

/**
 * On-device allowlist of supported Philippine bank and e-wallet package names.
 * Keep entries easy to edit if an app updates its Play Store package ID.
 */
object WalletProviderRegistry {

    private val PACKAGE_TO_PROVIDER: Map<String, String> = mapOf(
        // E-Wallets
        "com.globe.gcash.android" to "GCash",
        "com.paymaya" to "Maya",
        "com.gotyme.app" to "GoTyme",
        "ph.com.gotyme" to "GoTyme",
        "com.gotyme.bank.ph" to "GoTyme",
        "ph.com.gotyme.app" to "GoTyme",
        "com.gotyme" to "GoTyme",
        // Major Philippine Banks
        "ph.com.bdo.retail" to "BDO",
        "com.bpi.ng.app" to "BPI",
        "com.unionbankph.online" to "UnionBank",
        "ph.com.metrobank.mcc.mbonline" to "Metrobank",
        "com.securitybank.mobile" to "Security Bank",
        "com.rcbc.pulz" to "RCBC",
        "ph.seabank.seabank" to "SeaBank",
        "ph.com.seabank.app" to "SeaBank",
        "com.cimb.octo.ph" to "CIMB",
        "com.landbank.mobile" to "LANDBANK"
    )

    fun isSupportedPackage(packageName: String): Boolean =
        PACKAGE_TO_PROVIDER.containsKey(packageName)

    fun resolveProvider(packageName: String): String? =
        PACKAGE_TO_PROVIDER[packageName]
}
