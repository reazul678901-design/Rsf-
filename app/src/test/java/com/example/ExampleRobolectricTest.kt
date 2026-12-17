package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.*
import com.example.files.DocumentManagerEngine
import com.example.voice.ArfinVoiceManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app branding matches ARFIN AI`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("ARFIN AI", context.getString(R.string.app_name))
        assertEquals("Your Personal Intelligent AI Assistant", context.getString(R.string.app_tagline))
    }

    @Test
    fun `settings auto save and anonymous profile work locally`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SettingsDataStore(context)
        store.ensureLocalAnonymousProfile()
        store.updateSettings { it.copy(personalityMode = "Technical", selectedModel = "gemini-4-hydrogen") }
        val loaded = store.settingsFlow.first()
        assertTrue(loaded.localProfileId.startsWith("arfin-local-"))
        assertEquals("Technical", loaded.personalityMode)
        assertEquals("gemini-4-hydrogen", loaded.selectedModel)
        assertEquals(AutoSaveState.SAVED, store.autoSaveState.value)
    }

    @Test
    fun `room database persists conversations memories and macros`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, ArfinDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val convId = db.conversationDao().insertConversation(
                ConversationEntity(title = "Test Chat", modelUsed = "gemini-4-hydrogen", personalityMode = "Friendly")
            )
            db.conversationDao().insertMessage(
                MessageEntity(conversationId = convId, role = "user", content = "Hello ARFIN")
            )
            val msgs = db.conversationDao().getMessagesOnce(convId)
            assertEquals(1, msgs.size)
            assertEquals("Hello ARFIN", msgs.first().content)

            db.memoryDao().insertMemory(
                MemoryFactEntity(category = "Preference", title = "Language", content = "Prefers Bengali and English")
            )
            assertEquals(1, db.memoryDao().getTopMemories().size)

            db.macroDao().insertMacro(
                MacroEntity(name = "Study Mode", voiceTrigger = "ARFIN, start my study mode", description = "Focus", stepsDelimited = "Calm mode")
            )
            assertEquals(1, db.macroDao().getAllMacrosOnce().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun `document engine generates real pdf docx xlsx pptx and zip files`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = DocumentManagerEngine(context)

        val pdf = engine.createPdf("ARFIN_Report", "Line 1\nLine 2")
        val docx = engine.createDocx("ARFIN_Notes", "Word body text")
        val xlsx = engine.createXlsx("ARFIN_Sheet", listOf(listOf("Task", "Status"), listOf("Voice", "OK")))
        val pptx = engine.createPptx("ARFIN_Deck", listOf("Slide 1" to "Overview"))
        val zip = engine.createZipBundle("ARFIN_Web", mapOf("index.html" to "<h1>ARFIN</h1>"))

        listOf(pdf, docx, xlsx, pptx, zip).forEach { doc ->
            val file = File(doc.path)
            assertTrue("Expected ${doc.name} to exist", file.exists())
            assertTrue("Expected ${doc.name} to be non-empty", file.length() > 0L)
            file.delete()
        }
    }

    @Test
    fun `wake word sleep command and voice guardian verification work`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = ArfinVoiceManager(context)
        assertTrue(vm.matchesWakeWord("Hey ARFIN what is the weather?", "Hey ARFIN"))
        assertTrue(vm.matchesSleepCommand("Goodnight ARFIN", "Goodnight ARFIN"))
        val profile = VoiceProfileEntity(name = "Owner", enrollmentPhrase = "Hey ARFIN", pitchMeanHz = 140f, energyDb = 6.0f)
        assertTrue(vm.verifyVoiceProfile(7.5f, listOf(profile)))
        assertFalse(vm.verifyVoiceProfile(25.0f, listOf(profile)))
        vm.release()
    }
}
