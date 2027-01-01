package com.zhousl.aether.experimental

import android.app.Service
import android.content.Intent
import android.os.IBinder
import com.zhousl.aether.keepalive.KeepAliveMode

/**
 * KeepAliveForegroundService
 *
 * Servico foreground leve que mantem o processo do Aether vivo em background,
 * acionado pela aba experimental quando o usuario ativa o modo "nao deixar morrer".
 * Delegado ao [KeepAliveMode] para iniciar o foreground com tipo especial.
 */
class KeepAliveForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        KeepAliveMode.startForegroundSpecial(this)
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        stopSelf()
    }
}
