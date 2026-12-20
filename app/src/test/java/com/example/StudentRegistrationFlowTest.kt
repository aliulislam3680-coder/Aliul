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
import com.example.data.RegisteredStudentEntity
import com.example.data.StudentClass
import com.example.data.StudentCurriculumCatalog
import com.example.data.StudentProfile
import com.example.data.StudentProfileStore
import com.example.data.StudentRegistrationDao
import com.example.data.StudentStream
import com.example.data.normalizeIndianMobile
import com.example.data.validateStudentProfile
import com.example.ui.theme.MedxAliulTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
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

private class FakeStudentRegistrationDao : StudentRegistrationDao {
    private val map = linkedMapOf<String, RegisteredStudentEntity>()
    private val flow = MutableStateFlow<List<RegisteredStudentEntity>>(emptyList())

    override suspend fun findByMobile(mobile: String): RegisteredStudentEntity? = map[mobile]

    override suspend fun insertStudent(entity: RegisteredStudentEntity) {
        if (map.containsKey(entity.mobileNumber)) {
            throw IllegalStateException("Duplicate mobile")
        }
        map[entity.mobileNumber] = entity
        flow.value = map.values.toList()
    }

    override suspend fun upsertStudent(entity: RegisteredStudentEntity) {
        map[entity.mobileNumber] = entity
        flow.value = map.values.toList()
    }

    override suspend fun deleteByMobile(mobile: String) {
        map.remove(mobile)
        flow.value = map.values.toList()
    }

    override fun observeAll(): Flow<List<RegisteredStudentEntity>> = flow
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StudentRegistrationFlowTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var profileStore: StudentProfileStore
    private lateinit var fakeDao: FakeStudentRegistrationDao

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        profileStore = StudentProfileStore(context, TestProfileCipher())
        profileStore.clear()
        fakeDao = FakeStudentRegistrationDao()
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
    fun `validation enforces 10-digit Indian mobile number, name, and subjects`() {
        // Invalid short mobile, invalid starting digit (<6), short name, empty subjects
        val badShort = validateStudentProfile("A", "12345", StudentClass.CLASS_11, StudentStream.PCB, emptySet())
        assertTrue(badShort is ProfileValidationResult.Invalid)
        badShort as ProfileValidationResult.Invalid
        assertNotNull(badShort.nameError)
        assertNotNull(badShort.mobileError)
        assertNotNull(badShort.subjectsError)

        val badPrefix = validateStudentProfile("Aarav Sharma", "5123456789", StudentClass.CLASS_11, StudentStream.PCB, setOf("Physics"))
        assertTrue(badPrefix is ProfileValidationResult.Invalid)
        assertNotNull((badPrefix as ProfileValidationResult.Invalid).mobileError)

        // Valid Indian number with +91 country code normalization
        assertEquals("9876543210", normalizeIndianMobile("+91 98765-43210"))
        assertEquals("9876543210", normalizeIndianMobile("09876543210"))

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
        assertEquals("9876543210", profile.mobileNumber)
        assertEquals(StudentClass.CLASS_12, profile.classLevel)
        assertEquals(StudentStream.PCM, profile.stream)
    }

    @Test
    fun `duplicate mobile number registration is blocked`() = runBlocking {
        val first = StudentProfile(
            fullName = "Diya Verma",
            mobileNumber = "9876543210",
            classLevel = StudentClass.CLASS_12,
            stream = StudentStream.PCB,
            subjects = listOf("Physics", "Chemistry", "Biology", "English")
        )
        assertTrue(profileStore.registerOrUpdate(first, previousMobile = null, registrationDao = fakeDao).isSuccess)

        val duplicate = first.copy(fullName = "Another Student")
        val dupResult = profileStore.registerOrUpdate(duplicate, previousMobile = null, registrationDao = fakeDao)
        assertTrue("Duplicate registration should fail", dupResult.isFailure)
        assertTrue(dupResult.exceptionOrNull()?.message?.contains("already registered", ignoreCase = true) == true)

        // Updating existing student with their own mobile number succeeds
        val selfUpdate = first.copy(fullName = "Diya K. Verma")
        assertTrue(profileStore.registerOrUpdate(selfUpdate, previousMobile = first.mobileNumber, registrationDao = fakeDao).isSuccess)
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
    }

    @Test
    fun `complete registration flow with class dropdown, combinations, and multi-select subjects dropdown`() {
        composeRule.setContent {
            MedxAliulTheme {
                MedxRootApp(profileStore = profileStore, registrationDao = fakeDao)
            }
        }
        composeRule.waitForIdle()

        // First launch shows preserved MedXAliul AI welcome branding + Registration form with NO Google Sign-In/email/password/OTP.
        composeRule.onNodeWithText("MEDXALIUL AI").assertIsDisplayed()
        composeRule.onNodeWithTag("welcome_feature_card_1").assertIsDisplayed()
        composeRule.onNodeWithTag("welcome_feature_card_2").assertIsDisplayed()
        composeRule.onNodeWithTag("welcome_feature_card_3").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_name_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("profile_mobile_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Sign in with Google").assertDoesNotExist()
        composeRule.onNodeWithText("Continue with Google").assertDoesNotExist()
        composeRule.onNodeWithText("Password").assertDoesNotExist()
        composeRule.onNodeWithText("Verify OTP").assertDoesNotExist()

        // Fill Full Name and 10-digit Indian mobile number.
        composeRule.onNodeWithTag("profile_name_input").performScrollTo().performTextInput("Riya Patel")
        composeRule.onNodeWithTag("profile_mobile_input").performScrollTo().performTextInput("9876543210")

        // Select Class 12 from dropdown.
        composeRule.onNodeWithTag("class_dropdown").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("class_option_12").performClick()
        composeRule.waitForIdle()

        // Select PCM combination.
        composeRule.onNodeWithTag("stream_chip_PCM").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Toggle an extra subject inside the multi-select Subjects dropdown.
        composeRule.onNodeWithTag("subjects_dropdown").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("subject_option_computer_science").performClick()
        composeRule.onNodeWithTag("subjects_dropdown").performClick()
        composeRule.waitForIdle()

        // Submit registration.
        composeRule.onNodeWithTag("profile_submit_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) { profileStore.hasProfile() }
        composeRule.waitForIdle()

        val stored = profileStore.load()
        assertEquals("Riya Patel", stored?.fullName)
        assertEquals("9876543210", stored?.mobileNumber)
        assertEquals(StudentClass.CLASS_12, stored?.classLevel)
        assertEquals(StudentStream.PCM, stored?.stream)
        assertTrue(stored?.subjects?.contains("Computer Science") == true)
        composeRule.onNodeWithText("Welcome back, Riya").assertIsDisplayed()

        // Edit profile flow.
        composeRule.onNodeWithTag("edit_profile_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Edit Student Profile").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_name_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("profile_name_input").performTextInput("Riya K. Patel")
        composeRule.onNodeWithTag("stream_chip_PCMB").performScrollTo().performClick()
        composeRule.onNodeWithTag("profile_submit_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) { profileStore.load()?.stream == StudentStream.PCMB }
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
                MedxRootApp(profileStore = profileStore, registrationDao = fakeDao)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("profile_name_input").assertDoesNotExist()
        composeRule.onNodeWithText("Welcome back, Kabir").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_profile_button").assertIsDisplayed()
    }
}
