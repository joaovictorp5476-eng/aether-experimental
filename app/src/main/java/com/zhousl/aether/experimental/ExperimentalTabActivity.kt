package com.zhousl.aether.experimental

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.layout.Alignment
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment as ComposeAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.zhousl.aether.keepalive.KeepAliveMode
import com.zhousl.aether.overlay.AccessibilityGate
import com.zhousl.aether.overlay.FloatingBubbleService
import com.zhousl.aether.phoneuse.PhoneUseAccessibilityService
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * ExperimentalTabActivity
 *
 * Tela da aba experimental do Aether. Concentra os switches para as funcionalidades
 * adicionais (baseadas no agent vScreen / Mika).
 */
class ExperimentalTabActivity : ComponentActivity() {

    private val keepAliveActive = MutableStateFlow(false)
    private val bubbleActive = MutableStateFlow(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        keepAliveActive.value = KeepAliveMode.isBatteryOptimizationDisabled(this)
        bubbleActive.value = FloatingBubbleService.canDrawOverlays(this)

        setContent {
            val context = LocalContext.current
            ScaffoldExperimental(
                context = context,
                onKeepAliveChanged = { enabled -> toggleKeepAlive(enabled) },
                onBubbleChanged = { enabled -> toggleBubble(enabled) },
                keepAliveActive = keepAliveActive,
                bubbleActive = bubbleActive,
                accessibilityEnabled = PhoneUseAccessibilityService.isEnabled(context),
                onOpenAccessibilitySettings = {
                    PhoneUseAccessibilityService.openSettings(context)
                },
            )
        }
    }

    private fun toggleKeepAlive(enabled: Boolean) {
        val intent = Intent(this, KeepAliveForegroundService::class.java)
        if (enabled) {
            startService(intent)
            keepAliveActive.value = true
        } else {
            stopService(intent)
            keepAliveActive.value = false
        }
    }

    private fun toggleBubble(enabled: Boolean) {
        val intent = Intent(this, FloatingBubbleService::class.java)
        if (enabled) {
            if (!FloatingBubbleService.canDrawOverlays(this)) {
                FloatingBubbleService.openOverlaySettings(this)
                bubbleActive.value = false
                return
            }
            startService(intent)
            bubbleActive.value = true
        } else {
            stopService(intent)
            bubbleActive.value = false
        }
    }

    companion object {
        fun start(context: Context) {
            context.startActivity(Intent(context, ExperimentalTabActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

@Composable
private fun ScaffoldExperimental(
    context: android.content.Context,
    onKeepAliveChanged: (Boolean) -> Unit,
    onBubbleChanged: (Boolean) -> Unit,
    keepAliveActive: StateFlow<Boolean>,
    bubbleActive: StateFlow<Boolean>,
    accessibilityEnabled: Boolean,
    onOpenAccessibilitySettings: () -> Unit,
) {
    val keepAlive by keepAliveActive.collectAsStateWithLifecycle(false)
    val bubble by bubbleActive.collectAsStateWithLifecycle(false)

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TopAppBar(
            title = { Text("Experimental") },
            colors = MaterialTheme.colorScheme.topAppBarColors
        )

        ExperimentalRow(
            title = "Nao deixar o Aether morrer (keep-alive)",
            subtitle = "Solicita isencao de otimizacao de bateria e mantem um servico em primeiro plano ativo",
            checked = keepAlive,
            onCheckedChange = onKeepAliveChanged,
            permissionGranted = KeepAliveMode.isBatteryOptimizationDisabled(context),
            onOpenSettings = {
                context.startActivity(
                    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                        .setData(android.net.Uri.parse("package:${context.packageName}"))
                )
            }
        )

        Divider()

        ExperimentalRow(
            title = "Bolinha flutuante + Acessibilidade",
            subtitle = "Sobrepoe uma bolinha sobre outras apps para assumir/parar o agente; requer servico de acessibilidade",
            checked = bubble && accessibilityEnabled,
            onCheckedChange = onBubbleChanged,
            permissionGranted = Settings.canDrawOverlays(context) && accessibilityEnabled,
            onOpenSettings = {
                if (!Settings.canDrawOverlays(context)) {
                    FloatingBubbleService.openOverlaySettings(context)
                } else {
                    onOpenAccessibilitySettings()
                }
            }
        )

        Divider()

        ExperimentalRow(
            title = "Tela virtual por Shizuku (background)",
            subtitle = "Ja integrada: PhoneUseAccessibilityService + AetherAgentModeShizukuService (VirtualDisplay)",
            checked = true,
            onCheckedChange = {},
            permissionGranted = true,
            onOpenSettings = {},
        )
    }
}

@Composable
private fun ExperimentalRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    permissionGranted: Boolean,
    onOpenSettings: () -> Unit,
) {
    val canToggle = remember { permissionGranted }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = ComposeAlignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(text = title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Switch(
            checked = checked && canToggle,
            onCheckedChange = { if (canToggle) onCheckedChange(it) },
            enabled = canToggle
        )
    }
    Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    if (!permissionGranted) {
        androidx.compose.material3.TextButton(
            onClick = onOpenSettings,
            modifier = Modifier.align(ComposeAlignment.Start)
        ) {
            Text("Conceder permissao")
        }
    }
}

@Composable
private fun Divider() = androidx.compose.foundation.layout.Box(
    modifier = Modifier
        .fillMaxWidth()
        .height(1.dp)
        .background(MaterialTheme.colorScheme.outlineVariant)
)
