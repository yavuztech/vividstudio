package com.yavuztech.vividstudio.ui

import android.net.Uri
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.yavuztech.vividstudio.ui.editor.EditorRoute
import com.yavuztech.vividstudio.ui.collage.CollageRoute
import com.yavuztech.vividstudio.ui.home.HomeRoute
import com.yavuztech.vividstudio.ui.privacy.PrivacyRoute
import com.yavuztech.vividstudio.ui.settings.SettingsRoute

object Routes {
    const val Home = "home"
    const val Editor = "editor"
    const val Collage = "collage"
    const val Settings = "settings"
    const val Privacy = "privacy"
}

fun editorRoute(imageUri: String) = "${Routes.Editor}?imageUri=$imageUri"
fun collageRoute(imageUris: String) = "${Routes.Collage}?imageUris=$imageUris"

@androidx.compose.runtime.Composable
fun AppNavHost(navController: NavHostController) {
    NavHost(navController = navController, startDestination = Routes.Home) {
        composable(Routes.Home) {
            HomeRoute(
                onImageSelected = { uri ->
                    val encoded = Uri.encode(uri.toString())
                    navController.navigate(editorRoute(encoded))
                },
                onImagesSelectedForCollage = { uris ->
                    val encoded = uris
                        .take(5)
                        .joinToString(separator = "|") { Uri.encode(it.toString()) }
                    navController.navigate(collageRoute(encoded))
                },
                onOpenSettings = { navController.navigate(Routes.Settings) },
            )
        }

        composable(
            route = "${Routes.Editor}?imageUri={imageUri}",
            arguments = listOf(navArgument("imageUri") { type = NavType.StringType })
        ) { entry ->
            val encoded = entry.arguments?.getString("imageUri").orEmpty()
            val uri = Uri.parse(Uri.decode(encoded))
            EditorRoute(
                imageUri = uri,
                onNavigateBack = {
                    val popped = navController.popBackStack()
                    if (!popped) {
                        navController.navigate(Routes.Home) {
                            popUpTo(Routes.Home) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            )
        }

        composable(
            route = "${Routes.Collage}?imageUris={imageUris}",
            arguments = listOf(navArgument("imageUris") { type = NavType.StringType })
        ) { entry ->
            val encodedList = entry.arguments?.getString("imageUris").orEmpty()
            val uris = encodedList
                .split("|")
                .filter { it.isNotBlank() }
                .map { Uri.parse(Uri.decode(it)) }

            CollageRoute(
                imageUris = uris,
                onNavigateBack = {
                    val popped = navController.popBackStack()
                    if (!popped) {
                        navController.navigate(Routes.Home) {
                            popUpTo(Routes.Home) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            )
        }

        composable(Routes.Settings) {
            SettingsRoute(
                onNavigateBack = { navController.popBackStack() },
                onOpenPrivacy = { navController.navigate(Routes.Privacy) },
            )
        }

        composable(Routes.Privacy) {
            PrivacyRoute(onNavigateBack = { navController.popBackStack() })
        }
    }
}
