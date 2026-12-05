package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute {
    @Serializable
    data object Beranda : AppRoute

    @Serializable
    data object Pengumuman : AppRoute

    @Serializable
    data object Surat : AppRoute

    @Serializable
    data object Kas : AppRoute

    @Serializable
    data object LayananLainnya : AppRoute

    @Serializable
    data object DataWarga : AppRoute

    @Serializable
    data object Pengaduan : AppRoute

    @Serializable
    data object Kepengurusan : AppRoute

    @Serializable
    data object Pengaturan : AppRoute

    @Serializable
    data object GoogleSync : AppRoute
}
