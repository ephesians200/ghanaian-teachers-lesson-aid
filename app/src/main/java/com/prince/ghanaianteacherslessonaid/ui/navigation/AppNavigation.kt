package com.prince.ghanaianteacherslessonaid.ui.navigation

import android.net.Uri
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.prince.ghanaianteacherslessonaid.ui.browse.BrowseScreen
import com.prince.ghanaianteacherslessonaid.ui.home.HomeScreen
import com.prince.ghanaianteacherslessonaid.ui.library.LibraryScreen
import com.prince.ghanaianteacherslessonaid.ui.reader.PdfReaderScreen

sealed class Screen(val route: String) {
    object Home : Screen("home")

    /** Search everything (collection = null), or "favorites" / "recent". */
    object Library : Screen("library?collection={collection}") {
        fun createRoute(collection: String? = null): String =
            if (collection != null) "library?collection=${Uri.encode(collection)}" else "library"
    }

    /** One folder of the PDF tree, e.g. "Lesson Plan/Primary/Basic One". */
    object Browse : Screen("browse/{encodedPath}") {
        fun createRoute(path: String): String = "browse/${Uri.encode(path)}"
    }

    object PdfReader : Screen("pdf_reader/{encodedPath}") {
        fun createRoute(path: String): String = "pdf_reader/${Uri.encode(path)}"
    }
}

private const val ANIM_MS = 380

@Composable
fun AppNavigation(navController: NavHostController = rememberNavController()) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        // New screens slide in from the right while fading; going back reverses it.
        enterTransition = {
            slideInHorizontally(animationSpec = tween(ANIM_MS), initialOffsetX = { it / 3 }) +
                fadeIn(tween(ANIM_MS))
        },
        exitTransition = {
            slideOutHorizontally(animationSpec = tween(ANIM_MS), targetOffsetX = { -it / 6 }) +
                fadeOut(tween(ANIM_MS / 2))
        },
        popEnterTransition = {
            slideInHorizontally(animationSpec = tween(ANIM_MS), initialOffsetX = { -it / 6 }) +
                fadeIn(tween(ANIM_MS))
        },
        popExitTransition = {
            slideOutHorizontally(animationSpec = tween(ANIM_MS), targetOffsetX = { it / 3 }) +
                fadeOut(tween(ANIM_MS / 2))
        }
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                onOpenFolder = { path -> navController.navigate(Screen.Browse.createRoute(path)) },
                onOpenLibrary = { collection -> navController.navigate(Screen.Library.createRoute(collection)) },
                onOpenPdf = { path -> navController.navigate(Screen.PdfReader.createRoute(path)) },
                onOpenTools = { navController.navigate(ToolRoutes.TOOLS) },
                onOpenTool = { route -> navController.navigate(route) }
            )
        }

        toolGraph(navController)

        composable(
            route = Screen.Browse.route,
            arguments = listOf(navArgument("encodedPath") { type = NavType.StringType })
        ) { backStackEntry ->
            // Navigation already URL-decodes route arguments; decoding again would corrupt
            // names containing '+' or '%'.
            val path = backStackEntry.arguments?.getString("encodedPath").orEmpty()
            BrowseScreen(
                path = path,
                onBack = { navController.popBackStack() },
                onGoHome = { navController.popBackStack(Screen.Home.route, inclusive = false) },
                onOpenFolder = { child -> navController.navigate(Screen.Browse.createRoute(child)) },
                onOpenPdf = { pdf -> navController.navigate(Screen.PdfReader.createRoute(pdf)) }
            )
        }

        composable(
            route = Screen.Library.route,
            arguments = listOf(
                navArgument("collection") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            LibraryScreen(
                collection = backStackEntry.arguments?.getString("collection"),
                onNavigateBack = { navController.popBackStack() },
                onNavigateToPdf = { path -> navController.navigate(Screen.PdfReader.createRoute(path)) }
            )
        }

        composable(
            route = Screen.PdfReader.route,
            arguments = listOf(navArgument("encodedPath") { type = NavType.StringType })
        ) { backStackEntry ->
            val pdfPath = backStackEntry.arguments?.getString("encodedPath").orEmpty()
            PdfReaderScreen(
                pdfPath = pdfPath,
                onNavigateBack = { navController.popBackStack() },
                onMakeLessonNote = { navController.navigate(ToolRoutes.lessonNote(0L, pdfPath)) }
            )
        }
    }
}
