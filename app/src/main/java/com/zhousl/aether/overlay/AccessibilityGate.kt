package com.zhousl.aether.overlay

import android.content.Context
import android.content.Intent
import com.zhousl.aether.phoneuse.PhoneUseAccessibilityService

/**
 * AccessibilityGate
 *
 * Controla o servico de acessibilidade do Aether (PhoneUseAccessibilityService, ja
 * definido no codigo-fonte oficial), que permite ao agente ler a tela e interagir
 * com outros apps. Referencia: agente do Mika que ativa seu proprio AccessibilityService
 * apos o pareamento sem fio.
 *
 * Usado pela aba experimental para checar se a acessibilidade esta ativa e, se nao,
 * abrir a tela de configuracao do sistema.
 */
object AccessibilityGate {

    /** Retorna true se o servico de acessibilidade do Aether esta habilitado. */
    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        return PhoneUseAccessibilityService.isEnabled(context)
    }

    /** Abre a tela de configuracao de servicos de acessibilidade do Android. */
    fun openAccessibilitySettings(context: Context) {
        PhoneUseAccessibilityService.openSettings(context)
    }

    /** Nome do servico de acessibilidade do Aether (declarado no AndroidManifest.xml). */
    fun serviceName(context: Context): String {
        return "${context.packageName}.phoneuse.PhoneUseAccessibilityService"
    }
}
