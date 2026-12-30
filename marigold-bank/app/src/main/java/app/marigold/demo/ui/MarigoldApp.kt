package app.marigold.demo.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import app.marigold.demo.data.BankRepository
import app.marigold.demo.data.Session
import app.marigold.demo.data.TransferResult
import app.marigold.demo.ui.components.DemoStrip
import app.marigold.demo.ui.screens.AccountScreen
import app.marigold.demo.ui.screens.AccountsScreen
import app.marigold.demo.ui.screens.AddPayeeScreen
import app.marigold.demo.ui.screens.HomeScreen
import app.marigold.demo.ui.screens.LoginScreen
import app.marigold.demo.ui.screens.MoreScreen
import app.marigold.demo.ui.screens.PreviewScreen
import app.marigold.demo.ui.screens.ReceiptScreen
import app.marigold.demo.ui.screens.SplashScreen
import app.marigold.demo.ui.screens.StatementScreen
import app.marigold.demo.ui.screens.TabBar
import app.marigold.demo.ui.screens.TransferFormScreen
import app.marigold.demo.ui.screens.TransferHubScreen
import app.marigold.demo.ui.theme.MarigoldTheme
import app.marigold.demo.ui.theme.Palette
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute
@Serializable data object AccountsRoute
@Serializable data object MoreRoute
@Serializable data object AddPayeeRoute
@Serializable data class AccountRoute(val id: String)
@Serializable data class StatementRoute(val id: String)
@Serializable data class TransferHubRoute(val showScheduled: Boolean = false)
@Serializable data class TransferFormRoute(val mode: String, val payeeId: String? = null)
@Serializable data class ReceiptRoute(val id: String, val fresh: Boolean = false)
@Serializable data class PreviewRoute(val feature: String)

@Composable
fun MarigoldApp(repo: BankRepository, session: Session, onBiometric: (() -> Unit)?) {
    val loggedIn by session.loggedIn.collectAsStateWithLifecycle()
    var splashDone by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            repo.runDueTransfers()
            delay(5_000)
        }
    }
    MarigoldTheme {
        Column(Modifier.fillMaxSize().background(Palette.Page)) {
            DemoStrip()
            AnimatedContent(
                splashDone,
                Modifier.weight(1f),
                transitionSpec = {
                    slideInHorizontally(tween(400)) { it } togetherWith slideOutHorizontally(tween(400)) { -it }
                },
                label = "splash",
            ) { ready ->
                when {
                    !ready -> SplashScreen { splashDone = true }
                    !loggedIn -> LoginScreen(repo, session, onBiometric)
                    else -> LoggedIn(repo, session)
                }
            }
        }
    }
}

@Composable
private fun LoggedIn(repo: BankRepository, session: Session) {
    val state by repo.state.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val back: () -> Unit = { nav.popBackStack() }
    val openReceipt: (String) -> Unit = { nav.navigate(ReceiptRoute(it)) }
    val preview: (String) -> Unit = { nav.navigate(PreviewRoute(it)) }
    val transfer: (String, String?) -> Unit = { mode, payee -> nav.navigate(TransferFormRoute(mode, payee)) }

    NavHost(nav, HomeRoute) {
        composable<HomeRoute> {
            WithTabs(nav, 0) {
                HomeScreen(
                    state, repo,
                    onAccounts = { nav.openTab(AccountsRoute) },
                    onAccount = { nav.navigate(AccountRoute(it)) },
                    onHub = { nav.openTab(TransferHubRoute()) },
                    onAddPayee = { nav.navigate(AddPayeeRoute) },
                    onProfile = { nav.openTab(MoreRoute) },
                    onTransfer = { transfer(it, null) },
                    onPreview = preview,
                )
            }
        }
        composable<AccountsRoute> {
            WithTabs(nav, 1) { AccountsScreen(state, repo, { nav.navigate(AccountRoute(it)) }, preview) }
        }
        composable<TransferHubRoute> { entry ->
            WithTabs(nav, 2) {
                TransferHubScreen(
                    state, repo, entry.toRoute<TransferHubRoute>().showScheduled,
                    onTransfer = transfer,
                    onAddPayee = { nav.navigate(AddPayeeRoute) },
                    onReceipt = openReceipt,
                )
            }
        }
        composable<MoreRoute> {
            WithTabs(nav, 4) { MoreScreen(state, repo::reset, session::logout, preview) }
        }
        composable<AccountRoute> { entry ->
            val id = entry.toRoute<AccountRoute>().id
            AccountScreen(state, id, repo, back, { nav.navigate(StatementRoute(id)) }, { nav.navigate(TransferHubRoute()) }, openReceipt)
        }
        composable<StatementRoute> { entry ->
            StatementScreen(state, entry.toRoute<StatementRoute>().id, repo, back, openReceipt)
        }
        composable<AddPayeeRoute> {
            AddPayeeScreen(back) { name, number, ifsc ->
                repo.addBeneficiary(name, number, ifsc)
                back()
            }
        }
        composable<TransferFormRoute> { entry ->
            val route = entry.toRoute<TransferFormRoute>()
            TransferFormScreen(state, repo, session, route.mode, route.payeeId, back) { result ->
                when (result) {
                    is TransferResult.Sent -> nav.navigate(ReceiptRoute(result.transactionId, fresh = true)) { popUpTo(HomeRoute) }
                    is TransferResult.Scheduled -> nav.navigate(TransferHubRoute(showScheduled = true)) { popUpTo(HomeRoute) }
                    is TransferResult.Rejected -> Unit // The form shows the reason.
                }
            }
        }
        composable<ReceiptRoute> { entry ->
            val route = entry.toRoute<ReceiptRoute>()
            ReceiptScreen(state, route.id, route.fresh, repo.zone, back)
        }
        composable<PreviewRoute> { entry -> PreviewScreen(entry.toRoute<PreviewRoute>().feature, back) }
    }
}

@Composable
private fun WithTabs(nav: NavHostController, selected: Int, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) { content() }
        TabBar(selected) {
            when (it) {
                0 -> nav.openTab(HomeRoute)
                1 -> nav.openTab(AccountsRoute)
                2 -> nav.openTab(TransferHubRoute())
                3 -> nav.navigate(PreviewRoute("Cards"))
                else -> nav.openTab(MoreRoute)
            }
        }
    }
}

/** Tabs sit directly above Home, so Back always returns there. */
private fun NavHostController.openTab(route: Any) = navigate(route) {
    popUpTo(HomeRoute) { inclusive = route == HomeRoute }
    launchSingleTop = true
}
