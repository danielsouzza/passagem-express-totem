package com.example.passagenexpress.feature.idle.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.passagenexpress.core.domain.model.Modalidade
import com.example.passagenexpress.feature.idle.IdleScreen

const val IDLE_ROUTE = "idle"

fun NavGraphBuilder.idleScreen(
    onStartModalidade: (Modalidade) -> Unit,
    onSecretLongPress: () -> Unit,
    onSettings: () -> Unit,
) {
    composable(IDLE_ROUTE) {
        IdleScreen(
            onStartModalidade = onStartModalidade,
            onSecretLongPress = onSecretLongPress,
            onSettings = onSettings,
        )
    }
}
