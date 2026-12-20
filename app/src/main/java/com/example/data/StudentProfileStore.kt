package com.example.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface ProfileCipher {
    fun encrypt(plaintext: ByteArray): ByteArray
    fun decrypt(ciphertext: ByteArray): ByteArray
}

/**
 * Hardware-backed Android Keystore AES-256-GCM cipher for protecting the local student profile
 * at rest with zero third-party crypto dependencies.
 */
class AndroidKeystoreProfileCipher(
    private val keyAlias: String = DEFAULT_KEY_ALIAS
) : ProfileCipher {

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(keyAlias, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    override fun encrypt(plaintext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plaintext)
        return ByteBuffer.allocate(4 + iv.size + encrypted.size)
            .putInt(iv.size)
            .put(iv)
            .put(encrypted)
            .array()
    }

    override fun decrypt(ciphertext: ByteArray): ByteArray {
        val buffer = ByteBuffer.wrap(ciphertext)
        val ivLen = buffer.int
        require(ivLen in 12..16) { "Invalid IV length in stored profile." }
        val iv = ByteArray(ivLen)
        buffer.get(iv)
        val encrypted = ByteArray(buffer.remaining())
        buffer.get(encrypted)

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(encrypted)
    }

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val DEFAULT_KEY_ALIAS = "medx_student_profile_aes256"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
    }
}

/**
 * Encrypted private local store for the Student Profile.
 * Exposes a reactive [StateFlow] so the app switches immediately from Registration to Home Screen
 * and updates immediately when the student edits their profile.
 */
class StudentProfileStore(
    context: Context,
    private val cipher: ProfileCipher = AndroidKeystoreProfileCipher()
) {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val _profileFlow = MutableStateFlow(loadInternal())
    val profileFlow: StateFlow<StudentProfile?> = _profileFlow.asStateFlow()

    fun load(): StudentProfile? = loadInternal().also { _profileFlow.value = it }

    fun hasProfile(): Boolean = load() != null

    fun save(profile: StudentProfile): Result<StudentProfile> = runCatching {
        val plainBytes = profile.toJson().toByteArray(Charsets.UTF_8)
        val encryptedBytes = cipher.encrypt(plainBytes)
        val encoded = Base64.encodeToString(encryptedBytes, Base64.NO_WRAP)
        val ok = prefs.edit().putString(KEY_PROFILE_ENC, encoded).commit()
        check(ok) { "Could not save student profile securely." }
        _profileFlow.value = profile
        profile
    }

    /**
     * Checks for duplicate mobile numbers in the local Room registry, writes the student record,
     * and persists the active encrypted profile. Safe to call off the main thread.
     */
    suspend fun registerOrUpdate(
        profile: StudentProfile,
        previousMobile: String?,
        registrationDao: StudentRegistrationDao
    ): Result<StudentProfile> = runCatching {
        val existingByMobile = registrationDao.findByMobile(profile.mobileNumber)
        val isNewRegistration = previousMobile == null
        val isChangingToExistingNumber = previousMobile != null && previousMobile != profile.mobileNumber
        if (existingByMobile != null && (isNewRegistration || isChangingToExistingNumber)) {
            throw IllegalStateException("This mobile number is already registered.")
        }

        val entity = RegisteredStudentEntity(
            mobileNumber = profile.mobileNumber,
            fullName = profile.fullName,
            classCode = profile.classLevel.code,
            streamCode = profile.stream.code,
            subjectsJson = LocalJsonCodec.encodeStringList(profile.subjects),
            createdAtMs = profile.createdAtMs,
            updatedAtMs = profile.updatedAtMs
        )
        if (isChangingToExistingNumber && previousMobile != null) {
            registrationDao.deleteByMobile(previousMobile)
        }
        registrationDao.upsertStudent(entity)
        save(profile).getOrThrow()
    }

    fun clear() {
        prefs.edit().remove(KEY_PROFILE_ENC).commit()
        _profileFlow.value = null
    }

    private fun loadInternal(): StudentProfile? {
        val encoded = prefs.getString(KEY_PROFILE_ENC, null) ?: return null
        return runCatching {
            val encryptedBytes = Base64.decode(encoded, Base64.NO_WRAP)
            val plainBytes = cipher.decrypt(encryptedBytes)
            StudentProfile.fromJson(String(plainBytes, Charsets.UTF_8))
        }.getOrNull()
    }

    companion object {
        const val PREFS_NAME = "medx_student_profile_secure"
        private const val KEY_PROFILE_ENC = "student_profile_gcm_v1"
    }
}
