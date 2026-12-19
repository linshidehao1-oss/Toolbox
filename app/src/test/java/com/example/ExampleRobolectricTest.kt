package com.example

import com.linshidehao.toolbox.R
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LocalToolboxRepository
import com.example.data.local.ToolboxDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var db: ToolboxDatabase
    private lateinit var repo: LocalToolboxRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, ToolboxDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = LocalToolboxRepository(db)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("轻巧工具箱", appName)
    }

    @Test
    fun `local repository seeds and persists tool records`() = runTest {
        repo.ensureSeeded()
        assertTrue(repo.decisionPresets.first().isNotEmpty())
        assertTrue(repo.teleprompterScripts.first().isNotEmpty())
        assertTrue(repo.counters.first().isNotEmpty())
        assertTrue(repo.dayEvents.first().isNotEmpty())

        repo.addCalcStep("12×12", "144")
        val calcList = repo.calcHistory.first()
        assertEquals(1, calcList.size)
        assertEquals("144", calcList.first().result)

        repo.saveDayEvent("项目发布日", 1893456000000L, "工作", true)
        assertTrue(repo.dayEvents.first().any { it.title == "项目发布日" })
    }
}
