package com.casediary.app.ui.cases

import com.casediary.app.R
import com.casediary.app.data.repository.FakeCaseDao
import com.casediary.app.data.repository.OfflineCaseRepository
import com.casediary.app.domain.model.LegalCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class CaseDetailViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val fixedClock = Clock.fixed(Instant.parse("2026-12-30T10:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun closeAndReopenCaseUpdateStateEmitOneShotFeedbackAndPreserveHistory() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), fixedClock)
        val caseId = repository.saveCase(
            LegalCase(
                title = "Sharma vs. Verma",
                caseNumber = "CS/218/2026",
                court = "Saket",
                clientName = "Rajesh Sharma",
                nextDate = LocalDate.of(2026, 12, 30),
            ),
        )
        repository.recordHearingUpdate(
            caseId = caseId,
            summary = "Plaintiff evidence closed",
            nextDate = LocalDate.of(2027, 1, 10),
        )

        val viewModel = CaseDetailViewModel(caseId, repository, fixedClock)
        val receivedFeedback = mutableListOf<Int>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.feedbackEvents.collect { receivedFeedback.add(it) }
        }
        viewModel.uiState.first { it.caseItem != null && it.hearings.isNotEmpty() }

        viewModel.closeCase("Compromise decree")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.caseItem!!.isClosed)
        assertEquals(2, viewModel.uiState.value.hearings.size)
        assertEquals(listOf(R.string.feedback_case_closed), receivedFeedback)

        // Closing again when already closed surfaces error
        viewModel.closeCase("Duplicate")
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.errorMessageRes)
        viewModel.clearError()

        viewModel.reopenCase()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.caseItem!!.isClosed)
        assertEquals(LocalDate.of(2026, 12, 31), viewModel.uiState.value.caseItem!!.nextDate)
        assertEquals(
            listOf(R.string.feedback_case_closed, R.string.feedback_case_reopened),
            receivedFeedback,
        )

        // Reopening when already open surfaces error
        viewModel.reopenCase()
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.errorMessageRes)
    }

    @Test
    fun closeAndReopenHandleRepositoryExceptionsSafely() = runTest {
        val dao = FakeCaseDao()
        val repository = OfflineCaseRepository(dao, fixedClock)
        val caseId = repository.saveCase(
            LegalCase(
                title = "Mehta vs. State",
                caseNumber = "WP/1/2026",
                court = "High Court",
                clientName = "Anita Mehta",
                nextDate = LocalDate.of(2026, 12, 30),
            ),
        )

        val viewModel = CaseDetailViewModel(caseId, repository, fixedClock)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        viewModel.uiState.first { it.caseItem != null }

        dao.failOnSave = true
        viewModel.closeCase("Order passed")
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.errorMessageRes)
        assertFalse(viewModel.uiState.value.isBusy)

        dao.failOnSave = false
        viewModel.closeCase("Order passed")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.caseItem!!.isClosed)

        dao.failOnSave = true
        viewModel.reopenCase()
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.errorMessageRes)
        assertFalse(viewModel.uiState.value.isBusy)
    }

    @Test
    fun deleteExistingCaseSetsIsDeletedAndIgnoresSecondCall() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), fixedClock)
        val caseId = repository.saveCase(
            LegalCase(
                title = "State vs. Kumar",
                caseNumber = "CR/44/2026",
                court = "Rohini Courts",
                clientName = "Ramesh Kumar",
                nextDate = LocalDate.of(2027, 1, 10),
            ),
        )

        val viewModel = CaseDetailViewModel(caseId, repository, fixedClock)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        val loaded = viewModel.uiState.first { it.caseItem != null }
        assertEquals("State vs. Kumar", loaded.caseItem?.title)

        viewModel.deleteCase()
        advanceUntilIdle()
        viewModel.deleteCase()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isDeleted)
        assertNull(viewModel.uiState.value.errorMessageRes)
    }

    @Test
    fun deleteMissingCaseSurfacesErrorAndClearErrorResetsIt() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), fixedClock)
        val viewModel = CaseDetailViewModel(999L, repository, fixedClock)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        viewModel.uiState.first { !it.isLoading }

        viewModel.deleteCase()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isDeleted)
        assertNotNull(viewModel.uiState.value.errorMessageRes)

        viewModel.clearError()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.errorMessageRes)
    }

    @Test
    fun deleteFailureAndReadFlowFailureSurfaceErrorsWithoutCrashing() = runTest {
        val dao = FakeCaseDao()
        val repository = OfflineCaseRepository(dao, fixedClock)
        val caseId = repository.saveCase(
            LegalCase(
                title = "Verma vs. State",
                caseNumber = "CR/50/2026",
                court = "Saket",
                clientName = "Sunil Verma",
                nextDate = LocalDate.of(2027, 1, 15),
            ),
        )

        val viewModel = CaseDetailViewModel(caseId, repository, fixedClock)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        viewModel.uiState.first { it.caseItem != null }

        dao.failOnDelete = true
        viewModel.deleteCase()
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.errorMessageRes)

        dao.failOnRead = true
        val failingVm = CaseDetailViewModel(caseId, repository, fixedClock)
        val errorState = failingVm.uiState.first { !it.isLoading }
        assertNotNull(errorState.errorMessageRes)
    }

    @Test
    fun tasksAndUrgentToggleWorkPersistentlyAndRetainDraftOnSaveError() = runTest {
        val dao = FakeCaseDao()
        val repository = OfflineCaseRepository(dao, fixedClock)
        val caseId = repository.saveCase(
            LegalCase(
                title = "Kapoor vs. State",
                caseNumber = "CR/10/2027",
                court = "Saket",
                clientName = "Vikram Kapoor",
                nextDate = LocalDate.of(2027, 1, 20),
            ),
        )

        val viewModel = CaseDetailViewModel(caseId, repository, fixedClock)
        val receivedFeedback = mutableListOf<Int>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.feedbackEvents.collect { receivedFeedback.add(it) }
        }
        viewModel.uiState.first { it.caseItem != null }

        viewModel.toggleUrgent()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.caseItem!!.isUrgent)
        assertEquals(listOf(R.string.feedback_marked_urgent), receivedFeedback)

        viewModel.onTaskDraftChange("Carry vakalatnama")
        advanceUntilIdle()
        assertEquals("Carry vakalatnama", viewModel.uiState.value.newTaskDraft)
        viewModel.addTask()
        advanceUntilIdle()
        assertEquals("", viewModel.uiState.value.newTaskDraft)
        assertEquals(1, viewModel.uiState.value.tasks.size)

        val task = viewModel.uiState.value.tasks.single()
        viewModel.toggleTaskCompleted(task)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.tasks.single().isCompleted)

        // Failed addTask must keep typed draft and surface snackbar error
        dao.failOnSave = true
        viewModel.onTaskDraftChange("Keep this draft")
        advanceUntilIdle()
        viewModel.addTask()
        advanceUntilIdle()
        assertEquals("Keep this draft", viewModel.uiState.value.newTaskDraft)
        assertEquals(R.string.error_task_action, receivedFeedback.last())
        dao.failOnSave = false

        viewModel.deleteTask(task.id)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.tasks.isEmpty())

        viewModel.applyChecklistTemplate(listOf("Task A", "Task B", "Task A"))
        advanceUntilIdle()
        assertEquals(listOf("Task A", "Task B"), viewModel.uiState.value.tasks.map { it.title })
        assertEquals(R.string.feedback_checklist_template_applied, receivedFeedback.last())

        viewModel.applyChecklistTemplate(listOf("task a", "TASK B"))
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.tasks.size)
        assertEquals(R.string.feedback_checklist_already_added, receivedFeedback.last())
    }
}
