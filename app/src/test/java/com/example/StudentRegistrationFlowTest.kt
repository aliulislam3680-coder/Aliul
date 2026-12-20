package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.ProfileCipher
import com.example.data.ProfileValidationResult
import com.example.data.StudentClass
import com.example.data.StudentCurriculumCatalog
import com.example.data.StudentProfile
import com.example.data.StudentProfileStore
import com.example.data.StudentStream
import com.example.data.validateStudentProfile
import com.example.ui.theme.MedxAliulTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Deterministic JVM-only XOR cipher used strictly inside Robolectric unit tests
 * because AndroidKeyStore is not provided by the local JVM test runtime.
 */
private class TestProfileCipher : ProfileCipher {
    override fun encrypt(plaintext: ByteArray): ByteArray =
        ByteArray(plaintext.size) { i -> (plaintext[i].toInt() xor 0x5A).toByte() }

    override fun decrypt(ciphertext: ByteArray): ByteArray =
        ByteArray(ciphertext.size) { i -> (ciphertext[i].toInt() xor 0x5A).toByte() }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StudentRegistrationFlowTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var profileStore: StudentProfileStore

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        profileStore = StudentProfileStore(context, TestProfileCipher())
        profileStore.clear()
    }

    @Test
    fun `curriculum catalog returns valid subjects for every class and stream`() {
        StudentClass.entries.forEach { cls ->
            StudentStream.entries.forEach { stream ->
                val subjects = StudentCurriculumCatalog.subjectsFor(cls, stream)
                val defaults = StudentCurriculumCatalog.defaultSubjectsFor(cls, stream)
                assertTrue("Subjects should not be empty for $cls / $stream", subjects.isNotEmpty())
                assertTrue("Defaults should be subset of subjects for $cls / $stream", subjects.containsAll(defaults))
            }
        }
        assertTrue(StudentCurriculumCatalog.subjectsFor(StudentClass.CLASS_12, StudentStream.COMMERCE).contains("Accountancy"))
        assertTrue(StudentCurriculumCatalog.subjectsFor(StudentClass.CLASS_11, StudentStream.ARTS).contains("Political Science"))
        assertTrue(StudentCurriculumCatalog.subjectsFor(StudentClass.CLASS_12, StudentStream.PCMB).containsAll(listOf("Physics", "Chemistry", "Mathematics", "Biology")))
    }

    @Test
    fun `validation enforces name, mobile digits, and at least one subject`() {
        val bad = validateStudentProfile(
            fullName = "A",
            mobileInput = "12345",
            classLevel = StudentClass.CLASS_11,
            stream = StudentStream.PCB,
            selectedSubjects = emptySet()
        )
        assertTrue(bad is ProfileValidationResult.Invalid)
        bad as ProfileValidationResult.Invalid
        assertNotNull(bad.nameError)
        assertNotNull(bad.mobileError)
        assertNotNull(bad.subjectsError)

        val good = validateStudentProfile(
            fullName = "  Aarav   Sharma ",
            mobileInput = "+91 98765-43210",
            classLevel = StudentClass.CLASS_12,
            stream = StudentStream.PCM,
            selectedSubjects = setOf("Physics", "Chemistry", "Mathematics")
        )
        assertTrue(good is ProfileValidationResult.Valid)
        val profile = (good as ProfileValidationResult.Valid).profile
        assertEquals("Aarav Sharma", profile.fullName)
        assertEquals("919876543210", profile.mobileNumber)
        assertEquals(StudentClass.CLASS_12, profile.classLevel)
        assertEquals(StudentStream.PCM, profile.stream)
    }

    @Test
    fun `profile store persists encrypted profile across instances`() {
        assertFalse(profileStore.hasProfile())

        val rawPrefs = context.getSharedPreferences(StudentProfileStore.PREFS_NAME, Context.MODE_PRIVATE)
        val saved = StudentProfile(
            fullName = "Diya Verma",
            mobileNumber = "9876543210",
            classLevel = StudentClass.CLASS_12,
            stream = StudentStream.PCB,
            subjects = listOf("Physics", "Chemistry", "Biology", "English")
        )
        assertTrue(profileStore.save(saved).isSuccess)

        // Ensure stored preference value is NOT plaintext JSON containing the student's name or mobile number.
        val storedBlob = rawPrefs.all.values.joinToString()
        assertFalse("Name must not be stored in plaintext", storedBlob.contains("Diya Verma"))
        assertFalse("Mobile must not be stored in plaintext", storedBlob.contains("9876543210"))

        val reloadedStore = StudentProfileStore(context, TestProfileCipher())
        val loaded = reloadedStore.load()
        assertNotNull(loaded)
        assertEquals("Diya Verma", loaded?.fullName)
        assertEquals("9876543210", loaded?.mobileNumber)
        assertEquals(StudentClass.CLASS_12, loaded?.classLevel)
        assertEquals(StudentStream.PCB, loaded?.stream)
        assertEquals(listOf("Physics", "Chemistry", "Biology", "English"), loaded?.subjects)
    }

    @Test
    fun `complete registration flow opens home screen and supports editing profile`() {
        composeRule.setContent {
            MedxAliulTheme {
                MedxRootApp(profileStore = profileStore)
            }
        }
        composeRule.waitForIdle()

        // First launch shows Registration screen with NO Google Sign-In or OTP UI.
        composeRule.onNodeWithTag("profile_name_input").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_mobile_input").assertIsDisplayed()
        composeRule.onNodeWithText("Sign in with Google").assertDoesNotExist()
        composeRule.onNodeWithText("Verify OTP").assertDoesNotExist()

        // Fill student details.
        composeRule.onNodeWithTag("profile_name_input").performScrollTo().performTextInput("Riya Patel")
        composeRule.onNodeWithTag("profile_mobile_input").performScrollTo().performTextInput("9876543210")
        composeRule.onNodeWithTag("class_chip_12").performScrollTo().performClick()
        composeRule.onNodeWithTag("stream_chip_PCM").performScrollTo().performClick()
        composeRule.onNodeWithTag("profile_submit_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Profile is persisted and Home Screen opens immediately.
        assertTrue(profileStore.hasProfile())
        val stored = profileStore.load()
        assertEquals("Riya Patel", stored?.fullName)
        assertEquals(StudentClass.CLASS_12, stored?.classLevel)
        assertEquals(StudentStream.PCM, stored?.stream)
        composeRule.onNodeWithText("Welcome back, Riya").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_profile_button").assertIsDisplayed()

        // Edit profile flow.
        composeRule.onNodeWithTag("edit_profile_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Edit Student Profile").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_name_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("profile_name_input").performTextInput("Riya K. Patel")
        composeRule.onNodeWithTag("stream_chip_PCMB").performScrollTo().performClick()
        composeRule.onNodeWithTag("profile_submit_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        val updated = profileStore.load()
        assertEquals("Riya K. Patel", updated?.fullName)
        assertEquals(StudentStream.PCMB, updated?.stream)
        composeRule.onNodeWithText("Welcome back, Riya").assertIsDisplayed()
    }

    @Test
    fun `returning student skips registration and lands directly on home screen`() {
        profileStore.save(
            StudentProfile(
                fullName = "Kabir Khan",
                mobileNumber = "9123456789",
                classLevel = StudentClass.CLASS_10,
                stream = StudentStream.COMMERCE,
                subjects = listOf("Economics", "Mathematics", "English", "Social Science")
            )
        )

        composeRule.setContent {
            MedxAliulTheme {
                MedxRootApp(profileStore = profileStore)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("profile_name_input").assertDoesNotExist()
        composeRule.onNodeWithText("Welcome back, Kabir").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_profile_button").assertIsDisplayed()
    }
}
