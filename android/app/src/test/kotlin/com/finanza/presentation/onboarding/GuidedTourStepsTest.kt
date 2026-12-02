package com.finanza.presentation.onboarding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GuidedTourStepsTest {

    @Test
    fun `dashboard guided tour starts with account creation and covers all 5 targets`() {
        assertEquals(5, finanzaDashboardTourSteps.size)
        assertEquals(GuidedTourTarget.BALANCE_CARD, finanzaDashboardTourSteps.first().target)
        assertNotNull(finanzaDashboardTourSteps.first().primaryActionLabel)
        assertTrue(finanzaDashboardTourSteps.first().title.contains("cuenta", ignoreCase = true))

        val targets = finanzaDashboardTourSteps.map { it.target }.toSet()
        assertEquals(GuidedTourTarget.entries.toSet(), targets)
    }
}
