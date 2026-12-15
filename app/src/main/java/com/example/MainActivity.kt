package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.signOutFromGoogle
import com.example.data.CloudBusinessRepository
import com.example.data.DemoBusinessRepository
import com.example.ui.screens.ShopLoginScreen
import com.example.ui.screens.ShopMainScaffold
import com.example.ui.screens.SuperAdminScreen
import com.example.ui.screens.UnauthenticatedLandingScreen
import com.example.ui.theme.ByabsharKhataTheme
import com.example.viewmodel.AppWorkspaceMode
import com.example.viewmodel.BusinessViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    private var inviteShopCodeState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        inviteShopCodeState.value = extractShopCodeFromIntent(intent)
        setContent {
            ByabsharKhataTheme {
                AppRoot(inviteShopCode = inviteShopCodeState.value)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        extractShopCodeFromIntent(intent)?.let { code ->
            inviteShopCodeState.value = code
        }
    }

    private fun extractShopCodeFromIntent(intent: Intent?): String? {
        val data = intent?.data ?: return null
        return data.getQueryParameter("shop")?.takeIf { it.isNotBlank() }
    }
}

@Composable
fun AppRoot(inviteShopCode: String?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isDemoSession by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null && !isDemoSession) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val sessionKey = when {
        currentUser != null -> "cloud_${currentUser!!.uid}"
        isDemoSession -> "demo_session"
        else -> null
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { rootPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(rootPadding)
        ) {
            if (sessionKey == null) {
                var authErrorMsg by remember { mutableStateOf<String?>(null) }
                LaunchedEffect(authErrorMsg) {
                    authErrorMsg?.let { msg ->
                        snackbarHostState.showSnackbar(msg)
                        authErrorMsg = null
                    }
                }
                UnauthenticatedLandingScreen(
                    onGoogleAuthSuccess = {
                        currentUser = Firebase.auth.currentUser
                    },
                    onGoogleAuthError = { msg ->
                        authErrorMsg = msg
                    },
                    onStartDemoMode = {
                        isDemoSession = true
                    }
                )
            } else {
                key(sessionKey) {
                    val viewModel: BusinessViewModel = viewModel(
                        key = sessionKey,
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY]) {
                                    "APPLICATION_KEY missing from CreationExtras"
                                }
                                val repo = if (sessionKey.startsWith("cloud_")) {
                                    CloudBusinessRepository(app)
                                } else {
                                    DemoBusinessRepository()
                                }
                                BusinessViewModel(
                                    repository = repo,
                                    sessionKey = sessionKey,
                                    initialInviteShopCode = inviteShopCode
                                )
                            }
                        }
                    )

                    LaunchedEffect(inviteShopCode) {
                        if (!inviteShopCode.isNullOrBlank()) {
                            viewModel.applyInviteShopCode(inviteShopCode)
                        }
                    }

                    val uiMessage by viewModel.uiMessage.collectAsStateWithLifecycle()
                    LaunchedEffect(uiMessage) {
                        uiMessage?.let { msg ->
                            snackbarHostState.showSnackbar(msg)
                            viewModel.clearMessage()
                        }
                    }

                    AuthenticatedWorkspace(
                        viewModel = viewModel,
                        userDisplayLabel = currentUser?.email ?: "ক্লাউড অ্যাকাউন্ট",
                        onSignOutOrExitDemo = {
                            if (viewModel.isDemoMode) {
                                isDemoSession = false
                            } else {
                                signOutFromGoogle(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onSignOutComplete = { currentUser = null }
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedWorkspace(
    viewModel: BusinessViewModel,
    userDisplayLabel: String,
    onSignOutOrExitDemo: () -> Unit
) {
    val workspaceMode by viewModel.workspaceMode.collectAsStateWithLifecycle()
    val shopsState by viewModel.shopsState.collectAsStateWithLifecycle()
    val developerConfig by viewModel.developerConfig.collectAsStateWithLifecycle()
    val activeShop by viewModel.activeShop.collectAsStateWithLifecycle()
    val activeRole by viewModel.activeRole.collectAsStateWithLifecycle()
    val staffDeviceName by viewModel.staffDeviceName.collectAsStateWithLifecycle()
    val prefilledShopCode by viewModel.prefilledShopCode.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val customersState by viewModel.customersState.collectAsStateWithLifecycle()
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val vouchersState by viewModel.vouchersState.collectAsStateWithLifecycle()
    val expensesState by viewModel.expensesState.collectAsStateWithLifecycle()
    val dashboardSummary by viewModel.dashboardSummary.collectAsStateWithLifecycle()
    val monthlyReportSummary by viewModel.monthlyReportSummary.collectAsStateWithLifecycle()
    val dueTodayCustomers by viewModel.dueTodayCustomers.collectAsStateWithLifecycle()
    val lastSavedVoucher by viewModel.lastSavedVoucher.collectAsStateWithLifecycle()

    val shops = (shopsState as? com.example.data.UiState.Success)?.data.orEmpty()

    when (workspaceMode) {
        AppWorkspaceMode.SHOP_LOGIN -> {
            ShopLoginScreen(
                isDemoMode = viewModel.isDemoMode,
                userDisplayLabel = userDisplayLabel,
                prefilledShopCode = prefilledShopCode,
                availableShops = shops,
                isBusy = isBusy,
                onLoginToShop = viewModel::loginToShop,
                onVerifySuperAdminPin = viewModel::openSuperAdminWithPin,
                onSignOutOrExitDemo = onSignOutOrExitDemo
            )
        }

        AppWorkspaceMode.SUPER_ADMIN -> {
            SuperAdminScreen(
                shopsState = shopsState,
                developerConfig = developerConfig,
                onCreateShop = viewModel::createClientShop,
                onExtend30Days = viewModel::extendShop30Days,
                onToggleSuspended = viewModel::toggleShopSuspended,
                onUpdateDeveloperConfig = viewModel::updateDeveloperConfig,
                onOpenShopPreview = viewModel::openShopFromSuperAdmin,
                onBackToLogin = viewModel::exitSuperAdminToLogin
            )
        }

        AppWorkspaceMode.SHOP_ACTIVE -> {
            val shop = activeShop
            if (shop == null) {
                ShopLoginScreen(
                    isDemoMode = viewModel.isDemoMode,
                    userDisplayLabel = userDisplayLabel,
                    prefilledShopCode = prefilledShopCode,
                    availableShops = shops,
                    isBusy = isBusy,
                    onLoginToShop = viewModel::loginToShop,
                    onVerifySuperAdminPin = viewModel::openSuperAdminWithPin,
                    onSignOutOrExitDemo = onSignOutOrExitDemo
                )
            } else {
                ShopMainScaffold(
                    shop = shop,
                    role = activeRole,
                    staffDeviceName = staffDeviceName,
                    isDemoMode = viewModel.isDemoMode,
                    dashboardSummary = dashboardSummary,
                    monthlyReportSummary = monthlyReportSummary,
                    dueTodayCustomers = dueTodayCustomers,
                    customersState = customersState,
                    productsState = productsState,
                    vouchersState = vouchersState,
                    expensesState = expensesState,
                    isBusy = isBusy,
                    lastSavedVoucher = lastSavedVoucher,
                    onClearSavedVoucher = viewModel::clearLastSavedVoucher,
                    onSaveVoucher = viewModel::submitVoucher,
                    onCollectPayment = { cust, amt, note ->
                        viewModel.collectPayment(cust, amt, note, null)
                    },
                    onDeleteCustomer = viewModel::deleteCustomer,
                    onDeleteVoucher = viewModel::deleteVoucher,
                    onSaveProduct = viewModel::saveProduct,
                    onDeleteProduct = viewModel::deleteProduct,
                    onAddExpense = viewModel::addExpense,
                    onDeleteExpense = viewModel::deleteExpense,
                    onUpdateShopProfile = viewModel::updateShopProfile,
                    onUpdatePins = viewModel::updateShopPins,
                    onLogoutFromShop = viewModel::logoutFromShop
                )
            }
        }
    }
}
