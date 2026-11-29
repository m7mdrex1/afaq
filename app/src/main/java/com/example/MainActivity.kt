@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.example

import androidx.compose.ui.res.stringResource

import androidx.annotation.StringRes

import android.Manifest
import android.os.Bundle
import androidx.activity.viewModels
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.DuasScreen
import com.example.ui.screens.PrayerScreen
import com.example.ui.screens.QiblaScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SunnahScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.SakeenBlue
import com.example.ui.theme.SakeenCardBorder
import com.example.ui.theme.SakeenNavyDark
import com.example.ui.theme.SakeenNavyDeep
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.viewmodel.NavTab
import com.example.ui.viewmodel.PrayerViewModel

/** Public privacy policy (GitHub Pages of the update repo: /docs/privacy.html). */
const val PRIVACY_URL = "https://m7mdrex1.github.io/afaq/privacy.html"

class MainActivity : ComponentActivity() {
  private val prayerModel by viewModels<PrayerViewModel>()

  private fun openWidgetDestination(intent: android.content.Intent?) {
    com.example.widget.widgetDestination(intent?.action)?.let(prayerModel::setTab)
  }

  override fun onNewIntent(intent: android.content.Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    openWidgetDestination(intent)
  }

  // App language for the whole activity (dialogs and bottom sheets create their own window/context,
  // so wrapping LocalContext alone left them in the phone language).
  override fun attachBaseContext(newBase: android.content.Context) {
    super.attachBaseContext(com.example.ramadan.Ramadan.localized(newBase))
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    if (savedInstanceState == null) openWidgetDestination(intent)
    enableEdgeToEdge()
    com.example.ui.theme.AfaqPalette.light = com.example.data.SettingsStore.lightTheme(this)
    setContent {
      // status/navigation bar icons dark on the light theme, light on the dark theme
      val light = com.example.ui.theme.AfaqPalette.light
      androidx.compose.runtime.SideEffect {
        androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
          isAppearanceLightStatusBars = light
          isAppearanceLightNavigationBars = light
        }
      }
      MyApplicationTheme {
        // Phones ship very different "font size" / "display size" defaults (HyperOS, One UI,
        // OxygenOS, Nothing OS). Respect the user's setting but cap it so layouts never break.
        val base = androidx.compose.ui.platform.LocalDensity.current
        androidx.compose.runtime.CompositionLocalProvider(
          androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(
            density = base.density, fontScale = base.fontScale.coerceIn(0.85f, 1.3f)
          )
        ) {
          MainAppScreen(prayerModel)
        }
      }
    }
  }

}

@Composable
fun MainAppScreen(viewModel: PrayerViewModel = viewModel()) {
  val uiState by viewModel.uiState.collectAsState()

  // Location Permission Launcher
  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions()
  ) { permissions ->
    val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
    val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    if (fineGranted || coarseGranted) {
      viewModel.requestGpsLocation()
    }
  }

  // Notification Permission Launcher (Android 13+)
  val notificationLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { _ -> viewModel.refreshNotificationStatus() }

  // First launch → onboarding explains each permission; existing users (city already saved) skip it.
  val ctx0 = androidx.compose.ui.platform.LocalContext.current
  var onboarded by androidx.compose.runtime.remember {
    androidx.compose.runtime.mutableStateOf(
      !com.example.data.SettingsStore.needsOnboarding(ctx0)
    )
  }

  val layoutDirection = if (uiState.isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

  // In-app language: resources (stringResource) follow the app's Arabic/English choice.
  val baseCtx = androidx.compose.ui.platform.LocalContext.current
  val configuration = androidx.compose.ui.platform.LocalConfiguration.current
  val localeCtx = remember(baseCtx, configuration, uiState.isArabic) {
    val conf = android.content.res.Configuration(configuration)
    conf.setLocale(java.util.Locale.forLanguageTag(if (uiState.isArabic) "ar" else "en"))
    val localized = baseCtx.createConfigurationContext(conf)
    object : android.content.ContextWrapper(baseCtx) {
      override fun getResources(): android.content.res.Resources = localized.resources
      override fun getAssets(): android.content.res.AssetManager = localized.assets
    }
  }
  var activityLanguage by remember { androidx.compose.runtime.mutableStateOf(uiState.isArabic) }
  LaunchedEffect(uiState.isArabic) {
    // The localized composition handles startup even if the host still reports the phone locale.
    // Recreate dialogs/windows once after an actual language change, without a startup loop.
    if (activityLanguage != uiState.isArabic) {
      activityLanguage = uiState.isArabic
      (baseCtx as? android.app.Activity)?.recreate()
    }
  }
  CompositionLocalProvider(
    LocalLayoutDirection provides layoutDirection,
    androidx.compose.ui.platform.LocalContext provides localeCtx,
    // Keep resource lookups and Compose's configuration in the same app language.
    androidx.compose.ui.platform.LocalConfiguration provides localeCtx.resources.configuration
  ) {
    if (!onboarded) {
      com.example.ui.screens.OnboardingScreen(
        viewModel = viewModel,
        onRequestLocation = {
          permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        },
        onRequestNotifications = {
          if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
          else viewModel.openNotificationSettings()
        },
        onFinish = { com.example.data.SettingsStore.setOnboarded(ctx0); onboarded = true }
      )
      return@CompositionLocalProvider
    }
    Scaffold(
      modifier = Modifier.fillMaxSize().semantics { testTagsAsResourceId = true },
      bottomBar = {
        SakeenNavigationBar(
          currentTab = uiState.currentTab,
          isArabic = uiState.isArabic,
          onSelectTab = { viewModel.setTab(it) }
        )
      }
    ) { innerPadding ->
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
          // Scaffold already reserves the system bars. Let child screens consume that space
          // instead of adding the status-bar inset again above every page.
          .consumeWindowInsets(innerPadding)
          .background(SakeenNavyDark)
      ) {
        // Swipe left/right between the main tabs (mirrored automatically in RTL).
        val tabOrder = listOf(NavTab.PRAYER, NavTab.QIBLA, NavTab.DUAS, NavTab.SUNNAH, NavTab.SETTINGS)
        fun pageOf(t: NavTab) = when (t) {
          NavTab.TASBIH -> 2
          else -> tabOrder.indexOf(t).coerceAtLeast(0)
        }
        val pagerState = androidx.compose.foundation.pager.rememberPagerState(
          initialPage = pageOf(uiState.currentTab), pageCount = { tabOrder.size }
        )
        // Single source of truth = uiState.currentTab.
        //  • nav bar / buttons change the tab → the pager follows (programmatic, flagged);
        //  • a finger swipe that settles on a page → the tab follows.
        // While a programmatic move runs, intermediate settled pages are ignored — otherwise
        // the "jump next to the target" step was reported back as a tab change and the app
        // landed on the wrong page.
        val programmatic = remember { java.util.concurrent.atomic.AtomicBoolean(false) }
        // Tab changes from the nav bar:
        //  • neighbour tab → the pager slides (only one extra page is composed);
        //  • far tab (e.g. Prayer → Settings) → Material "fade-through": fade out, jump straight to
        //    the target with scrollToPage while invisible, then fade/scale in. The old code
        //    snapped to the page next to the target and then slid, so a far jump composed TWO
        //    heavy screens (and started their entry animations) inside the visible animation and
        //    flashed an unrelated page → the jank seen on Prayer → Settings.
        val animate = com.example.ui.components.rememberAnimationsEnabled()
        val fade = remember { androidx.compose.animation.core.Animatable(1f) }
        LaunchedEffect(uiState.currentTab) {
          val target = pageOf(uiState.currentTab)
          val from = pagerState.currentPage
          if (from == target) {
            if (fade.value < 1f) fade.animateTo(1f, tween(150))
            return@LaunchedEffect
          }
          programmatic.set(true)
          try {
            when {
              !animate -> pagerState.scrollToPage(target)
              kotlin.math.abs(target - from) > 1 -> {
                fade.animateTo(0f, tween(90, easing = com.example.ui.components.EmphasizedAccelerate))
                pagerState.scrollToPage(target)
                // give the new page its first (heavy) frame while still invisible
                androidx.compose.runtime.withFrameNanos { }
                fade.animateTo(1f, tween(260, easing = com.example.ui.components.EmphasizedDecelerate))
              }
              else -> {
                if (fade.value < 1f) fade.snapTo(1f)
                pagerState.animateScrollToPage(
                  target,
                  animationSpec = tween(320, easing = com.example.ui.components.Emphasized)
                )
              }
            }
          } finally {
            programmatic.set(false)
          }
        }
        LaunchedEffect(pagerState) {
          androidx.compose.runtime.snapshotFlow { pagerState.isScrollInProgress to pagerState.settledPage }
            .collect { (scrolling, page) ->
              if (scrolling || programmatic.get()) return@collect
              if (pageOf(viewModel.uiState.value.currentTab) != page) viewModel.setTab(tabOrder[page])
            }
        }
        Column(Modifier.fillMaxSize()) {
          com.example.ui.components.PermissionGate(
            viewModel = viewModel,
            isArabic = uiState.isArabic,
            onRequestLocation = {
              permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
            },
            onRequestNotifications = {
              if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU)
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
          )
        androidx.compose.foundation.pager.HorizontalPager(
          state = pagerState,
          beyondViewportPageCount = 0,
          key = { tabOrder[it].name },
          modifier = Modifier.weight(1f).fillMaxWidth().testTag("main_pager")
            .graphicsLayer {
              val f = fade.value
              alpha = f
              val sc = 0.94f + 0.06f * f
              scaleX = sc; scaleY = sc
            }
        ) { page ->
          when (tabOrder[page]) {
            NavTab.PRAYER -> PrayerScreen(uiState = uiState, viewModel = viewModel)
            NavTab.QIBLA -> QiblaScreen(uiState = uiState, viewModel = viewModel)
            NavTab.DUAS -> DuasScreen(viewModel = viewModel)
            NavTab.SUNNAH -> SunnahScreen(viewModel = viewModel, isArabic = uiState.isArabic)
            else -> SettingsScreen(viewModel = viewModel)
          }
        }
        }
      }
    }
  }
}

/**
 * 4-Tab Bottom Navigation matching the Sakeen mockup:
 * 1. مواقيت (Prayer)
 * 2. القبلة (Qibla)
 * 3. السنة (Sunnah)
 * 4. الذكر (Athkar)
 */
@Composable
fun SakeenNavigationBar(
  currentTab: NavTab,
  isArabic: Boolean = true,
  onSelectTab: (NavTab) -> Unit,
  modifier: Modifier = Modifier
) {
  val items = listOf(
    NavItem(
      tab = NavTab.PRAYER,
      labelRes = R.string.nav_prayer,
      selectedIcon = Icons.Filled.Mosque,
      unselectedIcon = Icons.Outlined.Mosque
    ),
    NavItem(
      tab = NavTab.QIBLA,
      labelRes = R.string.nav_qibla,
      selectedIcon = Icons.Filled.Explore,
      unselectedIcon = Icons.Outlined.Explore
    ),
    NavItem(
      tab = NavTab.DUAS,
      labelRes = R.string.nav_athkar,
      selectedIcon = Icons.Filled.AutoAwesome,
      unselectedIcon = Icons.Outlined.AutoAwesome
    ),
    NavItem(
      tab = NavTab.SUNNAH,
      labelRes = R.string.nav_sunnah,
      selectedIcon = Icons.Filled.MenuBook,
      unselectedIcon = Icons.Outlined.MenuBook
    ),
    NavItem(
      tab = NavTab.SETTINGS,
      labelRes = R.string.nav_settings,
      selectedIcon = Icons.Filled.Settings,
      unselectedIcon = Icons.Outlined.Settings
    )
  )

  val compactNav = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp <= 360 &&
    androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.2f
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = if (compactNav) 4.dp else 14.dp, vertical = 6.dp)
      .navigationBarsPadding()
      .testTag("main_navigation_bar"),
    shape = RoundedCornerShape(28.dp),
    color = SakeenNavyDeep,
    border = androidx.compose.foundation.BorderStroke(1.2.dp, SakeenCardBorder),
    shadowElevation = 16.dp
  ) {
    val selectedIndex = items.indexOfFirst { currentTab == it.tab || (it.tab == NavTab.DUAS && currentTab == NavTab.TASBIH) }
    var rowWidthPx by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val animateNav = com.example.ui.components.rememberAnimationsEnabled()
    // Sliding pill: one indicator that springs between slots (draw/layout phase only).
    val pillX = remember { androidx.compose.animation.core.Animatable(-1f) }
    LaunchedEffect(selectedIndex, rowWidthPx) {
      if (rowWidthPx == 0 || selectedIndex < 0) return@LaunchedEffect
      val pad = with(density) { 4.dp.toPx() }
      val slot = (rowWidthPx - 2 * pad) / items.size
      val x = pad + selectedIndex * slot + (slot - with(density) { 50.dp.toPx() }) / 2f
      if (pillX.value < 0f || !animateNav) pillX.snapTo(x)
      else pillX.animateTo(x, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow))
    }
    Box(Modifier.fillMaxWidth()) {
    if (selectedIndex >= 0 && rowWidthPx > 0) Box(
      Modifier
        .offset { androidx.compose.ui.unit.IntOffset(pillX.value.toInt().coerceAtLeast(0), with(density) { 10.dp.roundToPx() }) }
        .size(width = 50.dp, height = 32.dp)
        .background(SakeenBlue, RoundedCornerShape(22.dp))
        .testTag("nav_indicator")
    )
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .androidxOnSize { rowWidthPx = it }
        .padding(horizontal = 4.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceEvenly,
      verticalAlignment = Alignment.Top
    ) {
      items.forEach { item ->
        val isSelected = currentTab == item.tab || (item.tab == NavTab.DUAS && currentTab == NavTab.TASBIH)
        val label = com.example.ui.components.appStringResource(item.labelRes, isArabic)
        val iconScale by animateFloatAsState(
          targetValue = if (isSelected) 1.12f else 1.0f,
          animationSpec = if (animateNav) spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium) else tween(0),
          label = "navIconScale"
        )

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier
            .weight(1f) // equal slots: never wider than the screen, whatever the phone
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null
            ) { onSelectTab(item.tab) }
            .padding(horizontal = if (compactNav) 0.dp else 2.dp, vertical = 2.dp)
            .testTag("nav_tab_${item.tab.name.lowercase()}")
        ) {
          // The pill itself is the shared sliding indicator drawn behind the row.
          val tint by animateColorAsState(if (isSelected) Color.White else TextMuted, tween(if (animateNav) 150 else 0), label = "navTint")
          Box(
            modifier = Modifier.size(width = 50.dp, height = 32.dp),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
              contentDescription = label,
              tint = tint,
              modifier = Modifier
                .size(20.dp)
                .graphicsLayer { scaleX = iconScale; scaleY = iconScale }
            )
          }

          Spacer(modifier = Modifier.height(4.dp))

          val labelColor by animateColorAsState(if (isSelected) TextWhite else TextMuted, tween(if (animateNav) 150 else 0), label = "navLabel")
          Text(
            text = label,
            fontSize = 11.sp,
            letterSpacing = 0.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = labelColor,
            maxLines = 2,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            lineHeight = 14.sp,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
          )
        }
      }
    }
    }
  }
}

private fun Modifier.androidxOnSize(onWidth: (Int) -> Unit): Modifier =
  this.then(Modifier.onSizeChanged { onWidth(it.width) })

private data class NavItem(
  val tab: NavTab,
  @StringRes val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector
)
