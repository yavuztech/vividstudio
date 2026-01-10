package com.yavuztech.vividstudio.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.navigation.compose.rememberNavController
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yavuztech.vividstudio.ui.theme.VividStudioTheme

@Composable
fun AppRoot() {
    val navController = rememberNavController()
    val viewModel: AppRootViewModel = hiltViewModel()
    val appTheme = viewModel.appTheme.collectAsStateWithLifecycle().value

    VividStudioTheme(appTheme = appTheme) {
        Surface {
            AppNavHost(navController = navController)
        }
    }
}
