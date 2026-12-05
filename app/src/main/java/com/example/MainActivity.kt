package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.AdminBadgePill
import com.example.ui.components.AdminPinDialog
import com.example.ui.components.AppLogoImage
import com.example.ui.components.PdfPreviewDialog
import com.example.ui.navigation.AppRoute
import com.example.ui.screens.BerandaScreen
import com.example.ui.screens.GoogleSyncScreen
import com.example.ui.screens.KasScreen
import com.example.ui.screens.KepengurusanScreen
import com.example.ui.screens.LayananLainnyaScreen
import com.example.ui.screens.PengaduanScreen
import com.example.ui.screens.PengaturanScreen
import com.example.ui.screens.PengumumanScreen
import com.example.ui.screens.SuratScreen
import com.example.ui.screens.WargaScreen
import com.example.ui.theme.DigitalWargaTheme
import com.example.ui.viewmodel.MainViewModel

private data class TopNavItem(
    val label: String,
    val route: AppRoute,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TOP_NAV_ITEMS = listOf(
    TopNavItem("Beranda", AppRoute.Beranda, Icons.Filled.Home, Icons.Outlined.Home),
    TopNavItem("Info", AppRoute.Pengumuman, Icons.Filled.Campaign, Icons.Outlined.Campaign),
    TopNavItem("Surat", AppRoute.Surat, Icons.Filled.Description, Icons.Outlined.Description),
    TopNavItem("Kas", AppRoute.Kas, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    TopNavItem("Lainnya", AppRoute.LayananLainnya, Icons.Filled.Apps, Icons.Outlined.Apps)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DigitalWargaTheme {
                DigitalWargaApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DigitalWargaApp(viewModel: MainViewModel = viewModel()) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val showPinDialog by viewModel.showAdminLoginDialog.collectAsStateWithLifecycle()
    val pengumumanList by viewModel.pengumumanList.collectAsStateWithLifecycle()
    val suratList by viewModel.suratList.collectAsStateWithLifecycle()
    val kasList by viewModel.kasList.collectAsStateWithLifecycle()
    val wargaList by viewModel.wargaList.collectAsStateWithLifecycle()
    val pengaduanList by viewModel.pengaduanList.collectAsStateWithLifecycle()
    val pengurusList by viewModel.pengurusList.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val pdfPreview by viewModel.pdfPreview.collectAsStateWithLifecycle()
    val accessToken by viewModel.accessToken.collectAsStateWithLifecycle()
    val driveFiles by viewModel.driveFiles.collectAsStateWithLifecycle()
    val pendingResolution by viewModel.pendingAuthResolution.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    val authIntentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.onAuthorizationIntentCompleted(result.data)
    }

    LaunchedEffect(pendingResolution) {
        pendingResolution?.let { req ->
            authIntentLauncher.launch(req)
            viewModel.clearPendingAuthResolution()
        }
    }

    LaunchedEffect(snackbarMsg) {
        snackbarMsg?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val isTopTab = currentDest?.let { dest ->
        TOP_NAV_ITEMS.any { dest.hasRoute(it.route::class) }
    } ?: true

    val screenTitle = when {
        currentDest?.hasRoute(AppRoute.Pengumuman::class) == true -> "Pengumuman Warga"
        currentDest?.hasRoute(AppRoute.Surat::class) == true -> "Surat Pengantar & PDF"
        currentDest?.hasRoute(AppRoute.Kas::class) == true -> "Laporan Kas Warga"
        currentDest?.hasRoute(AppRoute.LayananLainnya::class) == true -> "Layanan & Pengaturan"
        currentDest?.hasRoute(AppRoute.DataWarga::class) == true -> "Database Warga"
        currentDest?.hasRoute(AppRoute.Pengaduan::class) == true -> "Pengaduan & Aspirasi"
        currentDest?.hasRoute(AppRoute.Kepengurusan::class) == true -> "Kepengurusan RT/RW"
        currentDest?.hasRoute(AppRoute.Pengaturan::class) == true -> "Pengaturan Aplikasi"
        currentDest?.hasRoute(AppRoute.GoogleSync::class) == true -> "Google Sheets & Drive"
        else -> settings.appName
    }

    fun navigateTo(route: AppRoute) {
        val isMainTab = TOP_NAV_ITEMS.any { it.route == route }
        if (isMainTab) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        } else {
            navController.navigate(route) {
                launchSingleTop = true
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail {
                    Spacer(Modifier.weight(0.1f))
                    TOP_NAV_ITEMS.forEach { item ->
                        val selected = currentDest?.hasRoute(item.route::class) == true
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTo(item.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label
                                )
                            },
                            label = { Text(item.label) }
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
            }

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        navigationIcon = {
                            if (!isTopTab) {
                                IconButton(onClick = { navController.popBackStack() }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                                }
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 12.dp)) {
                                    AppLogoImage(logoPath = settings.appLogoPath, size = 36.dp)
                                }
                            }
                        },
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (!isTopTab) {
                                    Text(
                                        screenTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    Text(
                                        text = if (currentDest?.hasRoute(AppRoute.Beranda::class) == true) settings.appName else screenTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        actions = {
                            AdminBadgePill(
                                isAdmin = isAdmin,
                                onClick = {
                                    if (isAdmin) viewModel.logoutAdmin() else viewModel.openAdminLoginDialog()
                                }
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar {
                            TOP_NAV_ITEMS.forEach { item ->
                                val selected = currentDest?.hasRoute(item.route::class) == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label) }
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = AppRoute.Beranda,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable<AppRoute.Beranda> {
                            BerandaScreen(
                                settings = settings,
                                isAdmin = isAdmin,
                                pengumumanList = pengumumanList,
                                suratList = suratList,
                                kasList = kasList,
                                wargaList = wargaList,
                                pengaduanList = pengaduanList,
                                onNavigate = ::navigateTo
                            )
                        }
                        composable<AppRoute.Pengumuman> {
                            PengumumanScreen(
                                pengumumanList = pengumumanList,
                                isAdmin = isAdmin,
                                onSave = viewModel::savePengumuman,
                                onTogglePin = viewModel::togglePinPengumuman,
                                onDelete = viewModel::deletePengumuman
                            )
                        }
                        composable<AppRoute.Surat> {
                            SuratScreen(
                                suratList = suratList,
                                wargaList = wargaList,
                                settings = settings,
                                isAdmin = isAdmin,
                                onSaveSurat = viewModel::saveSurat,
                                onApproveSurat = viewModel::approveSuratAndGeneratePdf,
                                onUpdateStatus = viewModel::updateSuratStatus,
                                onDeleteSurat = viewModel::deleteSurat,
                                onGeneratePdf = viewModel::generateAndPreviewSuratPdf
                            )
                        }
                        composable<AppRoute.Kas> {
                            KasScreen(
                                kasList = kasList,
                                isAdmin = isAdmin,
                                onSave = viewModel::saveKas,
                                onDelete = viewModel::deleteKas,
                                onPrintPdf = viewModel::generateAndPreviewKasPdf
                            )
                        }
                        composable<AppRoute.LayananLainnya> {
                            LayananLainnyaScreen(
                                settings = settings,
                                isAdmin = isAdmin,
                                onNavigate = ::navigateTo,
                                onOpenAdminLogin = viewModel::openAdminLoginDialog,
                                onLogoutAdmin = viewModel::logoutAdmin
                            )
                        }
                        composable<AppRoute.DataWarga> {
                            WargaScreen(
                                wargaList = wargaList,
                                isAdmin = isAdmin,
                                onSave = viewModel::saveWarga,
                                onDelete = viewModel::deleteWarga
                            )
                        }
                        composable<AppRoute.Pengaduan> {
                            PengaduanScreen(
                                pengaduanList = pengaduanList,
                                isAdmin = isAdmin,
                                onSave = viewModel::savePengaduan,
                                onDelete = viewModel::deletePengaduan,
                                onPickImage = viewModel::pickAndSavePengaduanImage
                            )
                        }
                        composable<AppRoute.Kepengurusan> {
                            KepengurusanScreen(
                                pengurusList = pengurusList,
                                isAdmin = isAdmin,
                                onSave = viewModel::savePengurus,
                                onDelete = viewModel::deletePengurus,
                                onPickImage = viewModel::pickAndSavePengurusImage
                            )
                        }
                        composable<AppRoute.Pengaturan> {
                            PengaturanScreen(
                                settings = settings,
                                isAdmin = isAdmin,
                                onOpenAdminLogin = viewModel::openAdminLoginDialog,
                                onLogoutAdmin = viewModel::logoutAdmin,
                                onUpdateSettings = viewModel::updateSettings,
                                onPickAppLogo = viewModel::updateAppLogo,
                                onResetAppLogo = viewModel::resetAppLogo,
                                onPickInstansiLogo = viewModel::updateInstansiLogo,
                                onResetInstansiLogo = viewModel::resetInstansiLogo,
                                onChangePin = viewModel::changeAdminPin,
                                onClearData = viewModel::clearAllData,
                                onRestoreSample = viewModel::restoreSampleData
                            )
                        }
                        composable<AppRoute.GoogleSync> {
                            GoogleSyncScreen(
                                settings = settings,
                                accessToken = accessToken,
                                driveFiles = driveFiles,
                                isBusy = isBusy,
                                onConnectGoogle = viewModel::connectGoogleAccount,
                                onDisconnectGoogle = viewModel::disconnectGoogleAccount,
                                onCreateSpreadsheet = viewModel::createNewSpreadsheet,
                                onConnectExisting = viewModel::connectExistingSpreadsheet,
                                onRefreshDriveList = viewModel::fetchDriveSpreadsheets,
                                onPushSync = viewModel::pushSyncToSheets,
                                onPullSync = viewModel::pullSyncFromSheets,
                                onExportCsv = viewModel::exportCsvAndShare
                            )
                        }
                    }

                    if (isBusy) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                        )
                    }
                }
            }
        }
    }

    if (showPinDialog) {
        AdminPinDialog(
            onDismiss = viewModel::dismissAdminLoginDialog,
            onVerifyPin = viewModel::verifyAdminPin
        )
    }

    pdfPreview?.let { preview ->
        PdfPreviewDialog(
            preview = preview,
            hasGoogleAuth = accessToken != null,
            onDismiss = viewModel::dismissPdfPreview,
            onUploadToDrive = { file ->
                viewModel.uploadPdfToDrive(file)
            }
        )
    }
}
