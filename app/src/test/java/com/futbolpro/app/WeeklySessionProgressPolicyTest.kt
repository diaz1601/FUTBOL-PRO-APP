package com.futbolpro.app

import org.junit.Assert.assertEquals
import org.junit.Test

class WeeklySessionProgressPolicyTest {
    @Test
    fun recordsCompletedTrainingOncePerDay() {
        assertEquals(
            WeeklySessionProgress(3, "20260623"),
            WeeklySessionProgressPolicy.recordSession(2, 4, "20260622", "20260623")
        )
    }

    @Test
    fun doesNotCountSecondActivityOnSameDay() {
        assertEquals(
            WeeklySessionProgress(2, "20260623"),
            WeeklySessionProgressPolicy.recordSession(2, 4, "20260623", "20260623")
        )
    }

    @Test
    fun capsProgressAtWeeklyGoal() {
        assertEquals(
            WeeklySessionProgress(4, "20260623"),
            WeeklySessionProgressPolicy.recordSession(4, 4, "20260622", "20260623")
        )
    }
}
