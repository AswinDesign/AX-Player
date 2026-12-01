package app.axplayer.di

import app.axplayer.database.AxPlayerDatabase
import app.axplayer.preferences.AdvancedPreferences
import app.axplayer.preferences.AppearancePreferences
import app.axplayer.preferences.AudioPreferences
import app.axplayer.preferences.BrowserPreferences
import app.axplayer.preferences.DecoderPreferences
import app.axplayer.preferences.FoldersPreferences
import app.axplayer.preferences.GesturePreferences
import app.axplayer.preferences.PlayerPreferences
import app.axplayer.preferences.FolderPlaybackPreferences
import app.axplayer.preferences.SettingsManager
import app.axplayer.preferences.SkipSegmentsPreferences
import app.axplayer.preferences.SubtitlesPreferences
import app.axplayer.preferences.preference.AndroidPreferenceStore
import app.axplayer.preferences.preference.PreferenceStore
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val PreferencesModule =
  module {
    single { AndroidPreferenceStore(androidContext()) }.bind(PreferenceStore::class)

    single { AppearancePreferences(get()) }
    singleOf(::PlayerPreferences)
    singleOf(::GesturePreferences)
    singleOf(::DecoderPreferences)
    singleOf(::SubtitlesPreferences)
    singleOf(::AudioPreferences)
    singleOf(::AdvancedPreferences)
    single { BrowserPreferences(get(), androidContext()) }
    singleOf(::FoldersPreferences)
    singleOf(::SkipSegmentsPreferences)
    singleOf(::FolderPlaybackPreferences)
    singleOf(::SettingsManager)
  }
