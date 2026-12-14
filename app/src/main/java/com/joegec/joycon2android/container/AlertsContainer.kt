package com.joegec.joycon2android.container

import android.content.Context
import com.joegec.joycon2android.battery.LowBatteryAlertPolicy
import com.joegec.joycon2android.battery.LowBatteryNotification
import com.joegec.joycon2android.battery.LowBatteryWarning
import com.joegec.joycon2android.connection.ControllerRepository
import com.joegec.joycon2android.connectionloss.ConnectionLossAlertPolicy
import com.joegec.joycon2android.connectionloss.ConnectionLossNotification
import com.joegec.joycon2android.model.AppUiState
import com.joegec.joycon2android.notification.AlertPoster
import com.joegec.joycon2android.notification.ControllerNames
import com.joegec.joycon2android.settings.ObserveConnectionLossNotificationUseCase
import com.joegec.joycon2android.settings.ObserveLowBatteryAlertUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/** Low battery and lost connection notifications. */
class AlertsContainer(
    appContext: Context,
    scope: CoroutineScope,
    session: StateFlow<AppUiState>,
    observeLowBatteryAlert: ObserveLowBatteryAlertUseCase,
    observeConnectionLossNotification: ObserveConnectionLossNotificationUseCase,
    controllerRepository: ControllerRepository,
) {
    private val alertPoster = AlertPoster(appContext)
    private val controllerNames = ControllerNames(appContext)

    private val lowBatteryAlertPolicy = LowBatteryAlertPolicy(
        scope = scope,
        session = session,
        alert = observeLowBatteryAlert(),
        warn = LowBatteryWarning(
            LowBatteryNotification(appContext, alertPoster, controllerNames).apply { createChannel() },
            controllerRepository,
        )::warn,
    ).also { it.start() }

    private val connectionLossNotification =
        ConnectionLossNotification(appContext, alertPoster, controllerNames).apply { createChannel() }

    private val connectionLossAlertPolicy = ConnectionLossAlertPolicy(
        scope = scope,
        session = session,
        notify = observeConnectionLossNotification(),
        show = connectionLossNotification::show,
        clear = connectionLossNotification::clear,
    ).also { it.start() }
}
