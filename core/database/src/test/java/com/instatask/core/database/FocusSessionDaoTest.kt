package com.instatask.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.instatask.core.model.TaskStatus
import com.instatask.core.model.TimeBucket
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FocusSessionDaoTest {

    private lateinit var database: InstaTaskDatabase
    private lateinit var dao: InstaTaskDao

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, InstaTaskDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.dao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun recordCompletedFocusSession_insertsOnceAndIncrementsTotalFocusedMs() = runTest {
        val taskId = "task-1"
        dao.upsertTask(
            TaskEntity(
                taskId = taskId,
                parentPlanId = null,
                stepIndex = null,
                title = "Deep work block",
                preferredTimeOfDay = TimeBucket.ANY,
                isUrgentTimeCrunch = false,
                isRecurringDaily = false,
                status = TaskStatus.ACTIVE,
                totalFocusedMs = 0L,
                createdAtEpochMs = 1_000L,
            ),
        )

        val session = FocusSessionEntity(
            sessionId = "session-1",
            taskId = taskId,
            durationMs = 25 * 60 * 1_000L,
            completedAtEpochMs = 2_000L,
        )

        val firstResult = dao.recordCompletedFocusSession(session)
        assertTrue(firstResult)

        val taskAfterFirst = dao.getActiveTasks().first { it.taskId == taskId }
        assertEquals(25 * 60 * 1_000L, taskAfterFirst.totalFocusedMs)
    }

    @Test
    fun recordCompletedFocusSession_duplicateSessionIdReturnsFalseAndDoesNotDoubleCount() = runTest {
        val taskId = "task-1"
        dao.upsertTask(
            TaskEntity(
                taskId = taskId,
                parentPlanId = null,
                stepIndex = null,
                title = "Deep work block",
                preferredTimeOfDay = TimeBucket.ANY,
                isUrgentTimeCrunch = false,
                isRecurringDaily = false,
                status = TaskStatus.ACTIVE,
                totalFocusedMs = 0L,
                createdAtEpochMs = 1_000L,
            ),
        )

        val session = FocusSessionEntity(
            sessionId = "session-dup",
            taskId = taskId,
            durationMs = 10 * 60 * 1_000L,
            completedAtEpochMs = 2_000L,
        )

        val firstResult = dao.recordCompletedFocusSession(session)
        val duplicateResult = dao.recordCompletedFocusSession(session)

        assertTrue(firstResult)
        assertFalse(duplicateResult)

        val task = dao.getActiveTasks().first { it.taskId == taskId }
        assertEquals(10 * 60 * 1_000L, task.totalFocusedMs)
    }
}