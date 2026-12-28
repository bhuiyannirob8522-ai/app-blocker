package com.example.blocking

import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.FocusLockApplication
import com.example.R
import com.example.ui.components.AppIconImage
import com.example.ui.theme.AmberTertiaryDark
import com.example.ui.theme.FocusLockTheme
import com.example.ui.theme.FocusOverlayBottom
import com.example.ui.theme.FocusOverlayTop
import com.example.ui.theme.MintPrimaryDark
import com.example.util.BengaliFormat
import kotlinx.coroutines.delay

class BlockOverlayActivity : ComponentActivity() {
    private var blockedPackageState = mutableStateOf("")
    private var isSettingsBlockState = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        readExtras(intent)

        // Pressing Back returns user to the Home launcher, never back into the blocked app
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    goHome()
                }
            },
        )

        val container = (application as FocusLockApplication).container
        val prefs = container.preferences
        val appsRepo = container.installedAppsRepository

        setContent {
            FocusLockTheme(darkTheme = true) {
                val blockedPkg by blockedPackageState
                val isSettingsBlock by isSettingsBlockState
                var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

                LaunchedEffect(Unit) {
                    while (true) {
                        nowMs = System.currentTimeMillis()
                        val snap = prefs.readSnapshot()
                        if (!snap.isActive || nowMs >= snap.endEpochMs) {
                            finish()
                            break
                        }
                        delay(500L)
                    }
                }

                val snap = prefs.readSnapshot()
                val remainingMs = snap.remainingMillis(nowMs)
                val progress = snap.progress(nowMs)
                val appLabel = remember(blockedPkg, isSettingsBlock) {
                    if (isSettingsBlock || blockedPkg.isBlank()) {
                        ""
                    } else {
                        appsRepo.getAppLabel(blockedPkg)
                    }
                }
                val appIcon = remember(blockedPkg, isSettingsBlock) {
                    if (isSettingsBlock || blockedPkg.isBlank()) {
                        null
                    } else {
                        appsRepo.getAppIcon(blockedPkg)
                    }
                }

                BlockOverlayScreen(
                    appLabel = appLabel,
                    appIcon = appIcon,
                    isSettingsBlock = isSettingsBlock,
                    remainingMillis = remainingMs,
                    progress = progress,
                    endEpochMs = snap.endEpochMs,
                    onGoHome = ::goHome,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readExtras(intent)
    }

    private fun readExtras(intent: Intent?) {
        blockedPackageState.value = intent?.getStringExtra(EXTRA_BLOCKED_PACKAGE).orEmpty()
        isSettingsBlockState.value = intent?.getBooleanExtra(EXTRA_IS_SETTINGS_BLOCK, false) ?: false
    }

    private fun goHome() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        try {
            startActivity(homeIntent)
        } catch (_: Exception) {
        }
        finish()
    }

    companion object {
        const val EXTRA_BLOCKED_PACKAGE = "extra_blocked_package"
        const val EXTRA_IS_SETTINGS_BLOCK = "extra_is_settings_block"
    }
}

@Composable
private fun BlockOverlayScreen(
    appLabel: String,
    appIcon: Drawable?,
    isSettingsBlock: Boolean,
    remainingMillis: Long,
    progress: Float,
    endEpochMs: Long,
    onGoHome: () -> Unit,
) {
    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(FocusOverlayTop, FocusOverlayBottom),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Top Brand Badge
            Surface(
                shape = RoundedCornerShape(50.dp),
                color = Color.White.copy(alpha = 0.08f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = stringResource(R.string.cd_focus_shield),
                        tint = MintPrimaryDark,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Blocked App Icon or Shield Lock
            Box(contentAlignment = Alignment.BottomEnd) {
                if (appIcon != null && !isSettingsBlock) {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier.size(92.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(14.dp)) {
                            AppIconImage(
                                drawable = appIcon,
                                fallbackLabel = appLabel,
                                modifier = Modifier.size(64.dp),
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = CircleShape,
                        color = AmberTertiaryDark.copy(alpha = 0.18f),
                        modifier = Modifier.size(96.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = stringResource(R.string.cd_locked),
                                tint = AmberTertiaryDark,
                                modifier = Modifier.size(44.dp),
                            )
                        }
                    }
                }
                if (appIcon != null && !isSettingsBlock) {
                    Surface(
                        shape = CircleShape,
                        color = AmberTertiaryDark,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = stringResource(R.string.cd_locked),
                                tint = Color(0xFF2D1600),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = if (isSettingsBlock) {
                    stringResource(R.string.block_title_settings)
                } else {
                    stringResource(R.string.block_title_app, appLabel.ifBlank { "অ্যাপ" })
                },
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = if (isSettingsBlock) {
                    stringResource(R.string.block_subtitle_settings)
                } else {
                    stringResource(R.string.block_subtitle_app)
                },
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.78f),
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Countdown Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.block_remaining_hint),
                        style = MaterialTheme.typography.labelLarge,
                        color = MintPrimaryDark,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = BengaliFormat.formatRemainingTime(remainingMillis),
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = MintPrimaryDark,
                        trackColor = Color.White.copy(alpha = 0.16f),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(
                            R.string.home_ends_at,
                            BengaliFormat.formatClockTime(endEpochMs),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.7f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.block_cannot_open_early),
                style = MaterialTheme.typography.labelMedium,
                color = AmberTertiaryDark,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = onGoHome,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("block_overlay_home_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MintPrimaryDark,
                    contentColor = Color(0xFF00372D),
                ),
            ) {
                Icon(
                    imageVector = Icons.Filled.Home,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.block_return_home),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}
