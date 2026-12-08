package mk.display.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navDeepLink
import androidx.navigation.compose.rememberNavController
import java.net.URLDecoder
import java.net.URLEncoder
import mk.display.app.DisplayMkApplication
import mk.display.app.ui.theme.BulbYellow
import mk.display.app.ui.theme.AmberGlow
import mk.display.app.ui.theme.Indigo
import mk.display.app.ui.theme.IndigoGlow
import mk.display.app.ui.theme.IndigoSurface
import mk.display.app.ui.theme.InkMuted
import mk.display.app.R
import mk.display.app.data.remote.ArticleSection
import mk.display.app.ui.articles.ArticleScreen
import mk.display.app.ui.articles.ArticlesScreen
import mk.display.app.ui.browse.BrowseScreen
import mk.display.app.ui.compare.CompareScreen
import mk.display.app.ui.detail.DetailScreen
import mk.display.app.ui.quiz.QuizScreen
import mk.display.app.ui.saved.SavedScreen

object Routes {
    const val BROWSE = "browse"
    const val QUIZ = "quiz"
    const val COMPARE = "compare"
    const val SAVED = "saved"
    const val ARTICLES = "articles"
    const val DETAIL = "tv/{brand}/{model}"
    const val ARTICLE = "article/{section}/{slug}"

    /*
     * Philips writes models like "43PFS6808/12". A raw slash would be read as
     * another path segment, so both parts are encoded going in and decoded
     * coming out.
     */
    fun detail(brand: String, model: String): String =
        "tv/${encode(brand)}/${encode(model)}"

    fun article(section: ArticleSection, slug: String): String =
        "article/${section.apiValue}/${encode(slug)}"

    private fun encode(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    fun decode(value: String): String = URLDecoder.decode(value, "UTF-8")
}

private data class Tab(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
    /** Телевизорот останува шуплив намерно: сјајот свети низ екранот. */
    val selectedIcon: ImageVector = icon,
    /** Бојата на светлото кога табот е избран; null значи дека не се пали. */
    val glow: Color? = null,
)

private val tabs = listOf(
    Tab(Routes.BROWSE, R.string.nav_browse, Icons.Outlined.Tv, glow = IndigoGlow),
    Tab(
        Routes.QUIZ,
        R.string.nav_quiz,
        Icons.Outlined.Lightbulb,
        selectedIcon = Icons.Filled.Lightbulb,
        glow = AmberGlow,
    ),
    Tab(Routes.COMPARE, R.string.nav_compare, Icons.AutoMirrored.Outlined.CompareArrows),
    Tab(Routes.ARTICLES, R.string.nav_news, Icons.AutoMirrored.Outlined.Article),
    Tab(Routes.SAVED, R.string.nav_favorites, Icons.Outlined.Bookmark),
)

@Composable
fun DisplayMkApp() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val compareStore = remember {
        (context.applicationContext as? DisplayMkApplication)?.compareStore ?: CompareStore()
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    CompositionLocalProvider(LocalCompareStore provides compareStore) {
        Scaffold(
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                ) {
                    tabs.forEach { tab ->
                        val selected = currentDestination?.hierarchy
                            ?.any { it.route == tab.route } == true

                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                /*
                                 * A TV or article page sits on top of its tab,
                                 * and has to come off the stack unsaved before
                                 * anything else: popUpTo(saveState = true)
                                 * stores it and restoreState = true puts it
                                 * straight back, so the two cancelled out and
                                 * a tab tap from an open TV did nothing.
                                 */
                                val atTabRoot =
                                    tabs.any { it.route == currentDestination?.route }
                                val popped = !atTabRoot &&
                                    navController.popBackStack(Routes.BROWSE, inclusive = false)

                                if (tab.route == Routes.BROWSE && popped) {
                                    /* The pop already landed on the list. */
                                } else if (tab.route == Routes.BROWSE && selected) {
                                    /*
                                     * Повторен допир на веќе избраното
                                     * Телевизори враќа на чиста листа: записот
                                     * се вади од купот и се гради од почеток,
                                     * зашто BrowseViewModel живее со него —
                                     * инаку бараното и филтрите остануваат.
                                     * Доаѓање од друг таб ја враќа состојбата
                                     * како и кај другите табови.
                                     */
                                    navController.navigate(Routes.BROWSE) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            inclusive = true
                                            saveState = false
                                        }
                                        launchSingleTop = false
                                        restoreState = false
                                    }
                                } else {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                if (tab.route == Routes.COMPARE && compareStore.ids.isNotEmpty()) {
                                    BadgedBox(
                                        badge = { Badge { Text(compareStore.ids.size.toString()) } }
                                    ) {
                                        Icon(tab.icon, contentDescription = null)
                                    }
                                } else {
                                    TabIcon(tab = tab, selected = selected)
                                }
                            },
                            label = {
                                Text(
                                    text = stringResource(tab.labelRes),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 11.sp,
                                        letterSpacing = 0.sp,
                                    ),
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Indigo,
                                selectedTextColor = Indigo,
                                indicatorColor = IndigoSurface,
                                unselectedIconColor = InkMuted,
                                unselectedTextColor = InkMuted,
                            ),
                        )
                    }
                }
            },
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                NavHost(navController = navController, startDestination = Routes.BROWSE) {
                    composable(Routes.BROWSE) {
                        BrowseScreen(
                            onOpenTv = { brand, model ->
                                navController.navigate(Routes.detail(brand, model))
                            },
                        )
                    }
                    composable(Routes.QUIZ) {
                        QuizScreen(
                            onOpenTv = { brand, model ->
                                navController.navigate(Routes.detail(brand, model))
                            },
                        )
                    }
                    composable(Routes.COMPARE) {
                        CompareScreen(
                            onOpenTv = { brand, model ->
                                navController.navigate(Routes.detail(brand, model))
                            },
                        )
                    }
                    composable(Routes.ARTICLES) {
                        ArticlesScreen(
                            onOpenArticle = { section, slug ->
                                navController.navigate(Routes.article(section, slug))
                            },
                        )
                    }
                    composable(
                        route = Routes.ARTICLE,
                        deepLinks = listOf(
                            navDeepLink { uriPattern = "https://display.mk/{section}/{slug}" },
                            navDeepLink { uriPattern = "https://www.display.mk/{section}/{slug}" },
                        ),
                    ) { entry ->
                        val sectionArg = entry.arguments?.getString("section").orEmpty()
                        /*
                         * A link can name a section that is not an article
                         * section at all. Passing null shows "not found"
                         * rather than guessing novosti and 404ing on the slug.
                         */
                        ArticleScreen(
                            section = ArticleSection.entries
                                .firstOrNull { it.apiValue == sectionArg },
                            slug = Routes.decode(entry.arguments?.getString("slug").orEmpty()),
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable(Routes.SAVED) {
                        SavedScreen(
                            onOpenTv = { brand, model ->
                                navController.navigate(Routes.detail(brand, model))
                            },
                            onBrowse = { navController.navigate(Routes.BROWSE) },
                        )
                    }
                    composable(
                        route = Routes.DETAIL,
                        deepLinks = listOf(
                            navDeepLink { uriPattern = "https://display.mk/tv/{brand}/{model}" },
                            navDeepLink { uriPattern = "https://www.display.mk/tv/{brand}/{model}" },
                        ),
                    ) { entry ->
                        val brand = Routes.decode(entry.arguments?.getString("brand").orEmpty())
                        val model = Routes.decode(entry.arguments?.getString("model").orEmpty())
                        DetailScreen(
                            brand = brand,
                            model = model,
                            onBack = { navController.popBackStack() },
                        )
                    }
                }
            }
        }
    }
}

/*
 * Избраниот таб се пали. Сјајот е радијален градиент, не Modifier.blur:
 * blur е API 31+, а minSdk е 26, па под Android 12 немаше да се исцрта ништо.
 * Телевизорот ја задржува шупливата икона за светлото да излезе низ екранот;
 * светилката се полни, зашто празна светилка не изгледа запалено.
 */
@Composable
private fun TabIcon(tab: Tab, selected: Boolean) {
    val glow = tab.glow.takeIf { selected }

    Box(contentAlignment = Alignment.Center) {
        if (glow != null) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    glow.copy(alpha = 0.70f),
                                    glow.copy(alpha = 0.22f),
                                    Color.Transparent,
                                ),
                                center = center,
                                radius = size.minDimension / 2f,
                            )
                        )
                    }
            )
        }

        Icon(
            imageVector = if (selected) tab.selectedIcon else tab.icon,
            contentDescription = null,
            // Рамката на телевизорот останува #242582: само екранот свети.
            tint = if (glow != null && tab.route == Routes.QUIZ) BulbYellow
            else LocalContentColor.current,
        )
    }
}
