package com.beckarby.daio.feature.planning

import com.beckarby.daio.core.platform.InMemoryNotifier
import com.beckarby.daio.core.platform.LocalReminderNotification
import com.beckarby.daio.feature.planning.domain.model.SearchHitKind
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

class IntegrationsReminderTest {
    @Test
    fun schedulesLocalReminderWithoutDuplicatingSameIdAndMapsSearchKinds() {
        runBlocking {
            val notifier = InMemoryNotifier()
            notifier.scheduleReminder(
                LocalReminderNotification(
                    id = "rem-1",
                    title = "Parcial Cálculo II",
                    body = "En 24 horas",
                    triggerAtMillis = 1_700_000_000_000L,
                ),
            )
            // Scheduling again with same id deduplicates
            notifier.scheduleReminder(
                LocalReminderNotification(
                    id = "rem-1",
                    title = "Parcial Cálculo II (Actualizado)",
                    body = "En 12 horas",
                    triggerAtMillis = 1_700_000_500_000L,
                ),
            )
            assertEquals(setOf("rem-1"), notifier.scheduledReminderIds())
            assertEquals(SearchHitKind.Document, SearchHitKind.fromStorage("document"))
            assertEquals(SearchHitKind.Subject, SearchHitKind.fromStorage("subject"))
        }
    }
}
