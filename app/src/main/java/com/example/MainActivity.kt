package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.room.Room
import com.example.ui.theme.MyApplicationTheme
import com.aistudio.kurdiptv.kpqmz.data.AppDatabase
import com.aistudio.kurdiptv.kpqmz.data.IptvRepository
import com.aistudio.kurdiptv.kpqmz.ui.*
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = Room.databaseBuilder(applicationContext, AppDatabase::class.java, "iptv_db")
            .fallbackToDestructiveMigration()
            .build()
        val repository = IptvRepository(db.iptvDao())
        val prefs = getSharedPreferences("iptv_prefs", android.content.Context.MODE_PRIVATE)
        val factory = MainViewModelFactory(repository, prefs)
        val viewModel = ViewModelProvider(this, factory)[MainViewModel::class.java]

        com.aistudio.kurdiptv.kpqmz.worker.SyncWorker.schedule(applicationContext)

        setContent {
            val themeType by viewModel.currentTheme.collectAsState()
            MyApplicationTheme(themeType = themeType) {
                MainScreen(viewModel)
            }
        }
    }
}

@Composable
fun MainScreen(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    Scaffold(
        bottomBar = {
            if (currentRoute?.startsWith("player") == false) {
                NavigationBar {
                    NavigationBarItem(
                        icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Playlists") },
                        label = { Text("Playlists") },
                        selected = currentRoute == "playlists",
                        onClick = { navController.navigate("playlists") { launchSingleTop = true; restoreState = true } }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Favorite, contentDescription = "Favorites") },
                        label = { Text("Favorites") },
                        selected = currentRoute == "favorites",
                        onClick = { navController.navigate("favorites") { launchSingleTop = true; restoreState = true } }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                        label = { Text("Settings") },
                        selected = currentRoute == "settings",
                        onClick = { navController.navigate("settings") { launchSingleTop = true; restoreState = true } }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "playlists",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("playlists") {
                PlaylistsScreen(
                    viewModel = viewModel,
                    onNavigateToChannels = { playlistId ->
                        navController.navigate("channels/$playlistId")
                    }
                )
            }
            composable("favorites") {
                FavoritesScreen(
                    viewModel = viewModel,
                    onNavigateToPlayer = { url ->
                        val encodedUrl = URLEncoder.encode(url, StandardCharsets.UTF_8.toString())
                        navController.navigate("player/$encodedUrl")
                    }
                )
            }
            composable("settings") {
                SettingsScreen(viewModel = viewModel)
            }
            composable("channels/{playlistId}") { backStackEntry ->
                val playlistId = backStackEntry.arguments?.getString("playlistId")?.toIntOrNull()
                if (playlistId != null) {
                    ChannelsScreen(
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToPlayer = { channelId ->
                            navController.navigate("player/$channelId")
                        }
                    )
                }
            }
            composable("player/{channelId}") { backStackEntry ->
                val channelId = backStackEntry.arguments?.getString("channelId")?.toIntOrNull()
                val bufferSize by viewModel.bufferSize.collectAsState()
                if (channelId != null) {
                    VideoPlayerScreen(
                        channelId = channelId,
                        viewModel = viewModel,
                        bufferSizeMb = bufferSize,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}

