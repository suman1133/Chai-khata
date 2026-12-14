package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.data.CompanySettings
import com.example.data.CompanySettingsStore
import com.example.data.TeaLedgerRepository
import com.example.ui.TeaLedgerShell
import com.example.ui.TeaLedgerViewModel
import com.example.ui.theme.AppThemeOption
import com.example.ui.theme.ChaiKhataTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private const val PREFS_NAME = "chaikhata_prefs"
private const val KEY_THEME = "selected_theme_v2"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val initialTheme = AppThemeOption.fromName(prefs.getString(KEY_THEME, AppThemeOption.NORMAL.name))
        val initialCompanySettings = CompanySettingsStore.load(this)

        setContent {
            var themeOption by remember { mutableStateOf(initialTheme) }
            var companySettings by remember { mutableStateOf(initialCompanySettings) }

            SideEffect {
                val barStyle = if (themeOption.isDark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }

            ChaiKhataTheme(themeOption = themeOption) {
                ChaiKhataApp(
                    themeOption = themeOption,
                    onSelectTheme = { chosen ->
                        themeOption = chosen
                        prefs.edit().putString(KEY_THEME, chosen.name).apply()
                    },
                    companySettings = companySettings,
                    onUpdateCompanySettings = { updated ->
                        companySettings = updated
                        CompanySettingsStore.save(this@MainActivity, updated)
                    }
                )
            }
        }
    }
}

@Composable
fun ChaiKhataApp(
    themeOption: AppThemeOption,
    onSelectTheme: (AppThemeOption) -> Unit,
    companySettings: CompanySettings,
    onUpdateCompanySettings: (CompanySettings) -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            companySettings = companySettings,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = user.uid
        key(uid) {
            val viewModel: TeaLedgerViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        TeaLedgerViewModel(
                            repository = TeaLedgerRepository(db),
                            currentUserId = uid
                        )
                    }
                }
            )
            TeaLedgerShell(
                viewModel = viewModel,
                themeOption = themeOption,
                onSelectTheme = onSelectTheme,
                companySettings = companySettings,
                onUpdateCompanySettings = onUpdateCompanySettings,
                onSignedOut = { currentUser = Firebase.auth.currentUser }
            )
        }
    }
}
