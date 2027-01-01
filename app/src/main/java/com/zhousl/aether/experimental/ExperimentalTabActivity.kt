package com.zhousl.aether.experimental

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zhousl.aether.keepalive.KeepAliveMode
import com.zhousl.aether.overlay.AccessibilityGate
import com.zhousl.aether.overlay.FloatingBubbleService
import com.zhousl.aether.phoneuse.PhoneUseAccessibilityService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectAsStateWithLifecycle

/**
 * ExperimentalTabActivity
 *
 * Tela da aba experimental do Aether. Concentra os switches para as funcionalidades
 * adicionais (baseadas no agent vScreen / Mika):
 *   1. Tela virtual por Shizuku (ja implementada em AetherAgentModeShizukuService + PhoneUseAccessibilityService)
 *   2. Keep-alive / nao deixar o Aether morrer (KeepAliveMode)
 *   3. Bolinha flutuante + Acessibilidade (FloatingBubbleService + PhoneUseAccessibilityService)
 *
 * Cada funcionalidade inicia/para seu servico e solicita a permissao do sistema quando necessario.
 */
class ExperimentalTabActivity : ComponentActivity() {

    private val keepAliveActive = MutableStateFlow(false)
    private val bubbleActive = MutableStateFlow(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        keepAliveActive.value = KeepAliveMode.isBatteryOptimizationDisabled(this)
        bubbleActive.value = FloatingBubbleService.canDrawOverlays(this)

        setContent {
            ScaffoldExperimental(
                context = this@ExperimentalTabActivity,
                onKeepAliveChanged = { enabled -> toggleKeepAlive(enabled) },
                onBubbleChanged = { enabled -> toggleBubble(enabled) },
                keepAliveActive = keepAliveActive,
                bubbleActive = bubbleActive,
                accessibilityEnabled = PhoneUseAccessibilityService.isEnabled(this),
                onOpenAccessibilitySettings = {
                    PhoneUseAccessibilityService.openSettings(this)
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
    context: Context,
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
            requiresPermission = android.Manifest.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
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
            requiresPermission = android.permission.SYSTEM_ALERT_WINDOW,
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
            requiresPermission = "moe.shizuku.manager.permission.API_V23",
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
    requiresPermission: String,
    permissionGranted: Boolean,
    onOpenSettings: () -> Unit,
) {
    val canToggle = rememberUpdatedState(permissionGranted)
    androidx.compose.material3.Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = androidx.compose.foundation.layout.Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(text = title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Switch(
            checked = checked && canToggle.currentValue,
            onCheckedChange = { if (canToggle.currentValue) onCheckedChange(it) },
            enabled = canToggle.currentValue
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
            modifier = Modifier.align(androidx.compose.ui.Alignment.Start)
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
