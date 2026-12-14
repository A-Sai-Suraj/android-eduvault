package com.eduvault

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eduvault.data.local.UserPreferencesDataStore
import com.eduvault.domain.model.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EduVaultPreferencesTest {

    @Test
    fun themeModePersistsAcrossPreferencesInstances() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = UserPreferencesDataStore(context)
        val originalMode = preferences.preferencesFlow.first().themeMode

        try {
            preferences.setThemeMode(ThemeMode.DARK)
            val reloadedMode = UserPreferencesDataStore(context).preferencesFlow.first().themeMode
            assertEquals(ThemeMode.DARK, reloadedMode)
        } finally {
            preferences.setThemeMode(originalMode)
        }
    }
}
