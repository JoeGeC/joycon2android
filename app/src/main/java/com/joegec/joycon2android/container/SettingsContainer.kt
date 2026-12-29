package com.joegec.joycon2android.container

import android.content.Context
import com.joegec.joycon2android.connection.ObserveViewModeUseCase
import com.joegec.joycon2android.connection.SetViewModeUseCase
import com.joegec.joycon2android.connection.ViewModePreferences
import com.joegec.joycon2android.connection.ViewModePreferencesDataStore
import com.joegec.joycon2android.settings.ConnectionLossAlertDataStore
import com.joegec.joycon2android.settings.ConnectionLossAlertRepository
import com.joegec.joycon2android.settings.LowBatteryAlertDataStore
import com.joegec.joycon2android.settings.LowBatteryAlertRepository
import com.joegec.joycon2android.settings.MainScreenLaunchDataStore
import com.joegec.joycon2android.settings.MainScreenLaunchRepository
import com.joegec.joycon2android.settings.MarkNotificationOnboardingSeenUseCase
import com.joegec.joycon2android.settings.NotificationOnboardingDataStore
import com.joegec.joycon2android.settings.NotificationOnboardingRepository
import com.joegec.joycon2android.settings.ObserveConnectionLossNotificationUseCase
import com.joegec.joycon2android.settings.ObserveLaunchOnMainScreenUseCase
import com.joegec.joycon2android.settings.ObserveLowBatteryAlertUseCase
import com.joegec.joycon2android.settings.ObserveNotificationOnboardingSeenUseCase
import com.joegec.joycon2android.settings.ObserveOutputSettingsUseCase
import com.joegec.joycon2android.settings.ObserveShowTipsUseCase
import com.joegec.joycon2android.settings.ObserveWarnUnsavedMappingUseCase
import com.joegec.joycon2android.settings.OutputSettingsDataStore
import com.joegec.joycon2android.settings.OutputSettingsRepository
import com.joegec.joycon2android.settings.SetBlockDeviceMotionUseCase
import com.joegec.joycon2android.settings.SetConnectionLossNotificationUseCase
import com.joegec.joycon2android.settings.SetFasterUpdatesUseCase
import com.joegec.joycon2android.settings.SetLaunchOnMainScreenUseCase
import com.joegec.joycon2android.settings.SetLowBatteryNotificationUseCase
import com.joegec.joycon2android.settings.SetLowBatteryVibrationUseCase
import com.joegec.joycon2android.settings.SetLowBatteryWarningsUseCase
import com.joegec.joycon2android.settings.SetPointerOnTvUseCase
import com.joegec.joycon2android.settings.SetShowTipsUseCase
import com.joegec.joycon2android.settings.SetWarnUnsavedMappingUseCase
import com.joegec.joycon2android.settings.TipsDataStore
import com.joegec.joycon2android.settings.TipsRepository
import com.joegec.joycon2android.settings.UnsavedMappingWarningDataStore
import com.joegec.joycon2android.settings.UnsavedMappingWarningRepository

class SettingsContainer(appContext: Context) {

    private val viewModePreferences: ViewModePreferences = ViewModePreferencesDataStore(appContext)
    val observeViewMode = ObserveViewModeUseCase(viewModePreferences)
    val setViewMode = SetViewModeUseCase(viewModePreferences)

    private val tipsRepository: TipsRepository = TipsDataStore(appContext)
    val observeShowTips = ObserveShowTipsUseCase(tipsRepository)
    val setShowTips = SetShowTipsUseCase(tipsRepository)

    private val unsavedMappingWarning: UnsavedMappingWarningRepository = UnsavedMappingWarningDataStore(appContext)
    val observeWarnUnsavedMapping = ObserveWarnUnsavedMappingUseCase(unsavedMappingWarning)
    val setWarnUnsavedMapping = SetWarnUnsavedMappingUseCase(unsavedMappingWarning)

    private val mainScreenLaunchRepository: MainScreenLaunchRepository = MainScreenLaunchDataStore(appContext)
    val observeLaunchOnMainScreen = ObserveLaunchOnMainScreenUseCase(mainScreenLaunchRepository)
    val setLaunchOnMainScreen = SetLaunchOnMainScreenUseCase(mainScreenLaunchRepository)

    private val lowBatteryAlertRepository: LowBatteryAlertRepository = LowBatteryAlertDataStore(appContext)
    val observeLowBatteryAlert = ObserveLowBatteryAlertUseCase(lowBatteryAlertRepository)
    val setLowBatteryNotification = SetLowBatteryNotificationUseCase(lowBatteryAlertRepository)
    val setLowBatteryVibration = SetLowBatteryVibrationUseCase(lowBatteryAlertRepository)
    val setLowBatteryWarnings = SetLowBatteryWarningsUseCase(lowBatteryAlertRepository)

    private val connectionLossAlertRepository: ConnectionLossAlertRepository = ConnectionLossAlertDataStore(appContext)
    val observeConnectionLossNotification = ObserveConnectionLossNotificationUseCase(connectionLossAlertRepository)
    val setConnectionLossNotification = SetConnectionLossNotificationUseCase(connectionLossAlertRepository)

    private val notificationOnboardingRepository: NotificationOnboardingRepository = NotificationOnboardingDataStore(appContext)
    val observeNotificationOnboardingSeen = ObserveNotificationOnboardingSeenUseCase(notificationOnboardingRepository)
    val markNotificationOnboardingSeen = MarkNotificationOnboardingSeenUseCase(notificationOnboardingRepository)

    // Apply to whichever output runs.
    private val outputSettings: OutputSettingsRepository = OutputSettingsDataStore(appContext)
    val observeOutputSettings = ObserveOutputSettingsUseCase(outputSettings)
    val setFasterUpdates = SetFasterUpdatesUseCase(outputSettings)
    val setBlockDeviceMotion = SetBlockDeviceMotionUseCase(outputSettings)
    val setPointerOnTv = SetPointerOnTvUseCase(outputSettings)
}
