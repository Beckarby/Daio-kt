package com.beckarby.daio.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@LargeTest
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() {
        val targetAppId = InstrumentationRegistry.getArguments().getString("targetAppId")
            ?: throw Exception("targetAppId not passed as instrumentation runner arg")

        rule.collect(
            packageName = targetAppId,
            maxIterations = 8,
            stableIterations = 3,
            includeInStartupProfile = true,
        ) {
            pressHome()
            startActivityAndWait()

            // Exercise the initial WelcomeScreen -> offline flow if not already signed in.
            val offlineButton = device.wait(Until.findObject(By.text("Continuar offline")), 5_000)
            if (offlineButton != null) {
                offlineButton.click()
                device.waitForIdle()
            }

            // Navigate across main bottom-bar tabs when the main shell is visible.
            val tabLabels = listOf("Materias", "Tareas", "Calendario", "Ajustes", "Resumen")
            for (label in tabLabels) {
                val tab = device.wait(Until.findObject(By.text(label)), 3_000)
                if (tab != null) {
                    tab.click()
                    device.waitForIdle()
                }
            }
        }
    }
}
