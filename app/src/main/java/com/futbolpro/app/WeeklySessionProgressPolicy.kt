package com.futbolpro.app

data class WeeklySessionProgress(
    val count: Int,
    val recordedDay: String
)

object WeeklySessionProgressPolicy {
    fun recordSession(
        currentCount: Int,
        weeklyGoal: Int,
        previousRecordedDay: String,
        currentDay: String
    ): WeeklySessionProgress {
        val goal = weeklyGoal.coerceAtLeast(1)
        val count = currentCount.coerceIn(0, goal)
        if (previousRecordedDay == currentDay) {
            return WeeklySessionProgress(count, previousRecordedDay)
        }
        return WeeklySessionProgress((count + 1).coerceAtMost(goal), currentDay)
    }
}
