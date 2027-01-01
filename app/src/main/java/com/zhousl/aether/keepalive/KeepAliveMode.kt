package com.zhousl.aether.keepalive

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.core.app.ServiceCompat

/**
 * KeepAliveMode
 *
 * Impede que o Aether seja morto pelo sistema em background:
 *   1. Solicita isencao de otimizacao de bateria (REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
 *   2. Inicia um foreground service de tipo especial para manter o processo vivo
 *
 * Referencia: comportamento "nao deixar morrer" do agent vScreen / Mika via Shizuku.
 */
object KeepAliveMode {

    private const val CHANNEL_ID = "com.zhousl.aether.keepalive"
    private const val CHANNEL_NAME = "Aether Keep-Alive"

    /** Verifica se a isencao de otimizacao de bateria ja foi concedida. */
    fun isBatteryOptimizationDisabled(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val pm = context.packageManager
            if (!pm.packageHasRequestedPermission(context.packageName,
                android.Manifest.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)) {
                false
            } else {
                val powerManager = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
                powerManager.isIgnoringBatteryOptimizations(context.packageName)
            }
        } else {
            true
        }
    }

    /** Abre a tela do sistema para o usuario conceder a isencao de bateria. */
    fun openBatteryOptimizationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
            .setData(android.net.Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    /** Abre as configuracoes de apps em segundo plano (auto-start) do SO, quando disponivel. */
    fun openBackgroundSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(android.net.Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    /**
     * Inicia um foreground service de tipo especial (dataSync) vinculado ao KeepAliveMode,
     * elevando a prioridade do processo para reduzir a chance de ser morto pelo sistema.
     * Deve ser chamado a partir de um Service (ex.: KeepAliveForegroundService).
     */
    fun startForegroundSpecial(service: Service) {
        val nm = service.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_LOW)
            )
        }

        val notification = androidx.core.app.NotificationCompat.Builder(service, CHANNEL_ID)
            .setContentTitle("Aether - Modo experimental")
            .setContentText("Tela virtual e keep-alive ativos em background")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .build()

        ServiceCompat.startForeground(
            service,
            FOREGROUND_SERVICE_SPECIAL_TYPE,
            notification,
            ServiceCompat.FOREGROUND_SERVICE_SPECIAL_TYPE
        )
    }

    /** Tipo especial de foreground service (sem camera/mic/localizacao - apenas manter vivo). */
    private const val FOREGROUND_SERVICE_SPECIAL_TYPE = ServiceCompat.FOREGROUND_SERVICE_TYPE_DATA_SYNC

    /** Inicializa o keep-alive no nivel da Application (chamado em AetherApplication.onCreate). */
    fun init(app: Application) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_LOW)
                )
            }
        }
    }
}
