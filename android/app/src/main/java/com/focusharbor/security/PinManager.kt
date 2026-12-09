package com.focusharbor.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.focusharbor.data.repository.AppPreferencesRepository
import java.io.IOException
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface PinHasher {
    fun hashPin(pin: String): String
    fun verifyPin(pin: String, storedHash: String): Boolean
}

interface PinHashStorage {
    suspend fun readAuthoritativeHash(): String?
    suspend fun writePendingHash(hash: String)
    suspend fun commitAuthoritativeHash(hash: String)
    suspend fun clearPendingHash()
    suspend fun clearAuthoritativeHash()
}

/**
 * Android Keystore backed PIN hashing (`04_TRD.md` rule 4, `05_Schema.md` §2.1):
 * stores `Base64(iv(12) + AES_GCM_Encrypt(salt(16) + SHA256(salt + pin)))`.
 * Plaintext PINs are never persisted or logged, and verification uses constant-time equality.
 */
class AndroidKeystorePinHasher(
    private val keyAlias: String = DEFAULT_KEY_ALIAS,
    private val secureRandom: SecureRandom = SecureRandom(),
) : PinHasher {

    override fun hashPin(pin: String): String {
        val pinBytes = pin.toByteArray(Charsets.UTF_8)
        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val digest = saltedSha256(salt, pinBytes)
        val payload = ByteArray(SALT_BYTES + DIGEST_BYTES).also {
            System.arraycopy(salt, 0, it, 0, SALT_BYTES)
            System.arraycopy(digest, 0, it, SALT_BYTES, DIGEST_BYTES)
        }
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(payload)
            val combined = ByteArray(iv.size + ciphertext.size).also {
                System.arraycopy(iv, 0, it, 0, iv.size)
                System.arraycopy(ciphertext, 0, it, iv.size, ciphertext.size)
            }
            Base64.getEncoder().encodeToString(combined)
        } finally {
            pinBytes.fill(0)
            salt.fill(0)
            digest.fill(0)
            payload.fill(0)
        }
    }

    override fun verifyPin(pin: String, storedHash: String): Boolean {
        val decoded = runCatching { Base64.getDecoder().decode(storedHash) }.getOrNull()
            ?: return false
        if (decoded.size <= GCM_IV_BYTES) return false

        val iv = decoded.copyOfRange(0, GCM_IV_BYTES)
        val ciphertext = decoded.copyOfRange(GCM_IV_BYTES, decoded.size)
        val payload = runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateSecretKey(),
                GCMParameterSpec(GCM_TAG_BITS, iv),
            )
            cipher.doFinal(ciphertext)
        }.getOrNull() ?: return false

        if (payload.size != SALT_BYTES + DIGEST_BYTES) {
            payload.fill(0)
            return false
        }

        val pinBytes = pin.toByteArray(Charsets.UTF_8)
        val salt = payload.copyOfRange(0, SALT_BYTES)
        val expectedDigest = payload.copyOfRange(SALT_BYTES, payload.size)
        val actualDigest = saltedSha256(salt, pinBytes)
        return try {
            MessageDigest.isEqual(expectedDigest, actualDigest)
        } finally {
            pinBytes.fill(0)
            salt.fill(0)
            expectedDigest.fill(0)
            actualDigest.fill(0)
            payload.fill(0)
        }
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(keyAlias, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun saltedSha256(salt: ByteArray, pinBytes: ByteArray): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        digest.update(pinBytes)
        return digest.digest()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val DEFAULT_KEY_ALIAS = "focus_harbor_self_lock_pin_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_BYTES = 12
        private const val GCM_TAG_BITS = 128
        private const val SALT_BYTES = 16
        private const val DIGEST_BYTES = 32
    }
}

class AppPreferencesPinHashStorage(
    context: Context,
    private val preferencesRepository: AppPreferencesRepository,
) : PinHashStorage {

    private val stagePrefs = context.applicationContext.getSharedPreferences(
        STAGE_PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    override suspend fun readAuthoritativeHash(): String? =
        preferencesRepository.getSnapshot().pinHash

    override suspend fun writePendingHash(hash: String) {
        val written = stagePrefs.edit().putString(KEY_PENDING_PIN_HASH, hash).commit()
        if (!written) {
            throw IOException("Failed to stage Self-Lock PIN hash")
        }
    }

    override suspend fun commitAuthoritativeHash(hash: String) {
        val current = preferencesRepository.getSnapshot()
        preferencesRepository.saveNewPinAndResetLockout(
            pinHash = hash,
            fingerprintEnabled = current.fingerprintUnlockEnabled,
        )
    }

    override suspend fun clearPendingHash() {
        stagePrefs.edit().remove(KEY_PENDING_PIN_HASH).commit()
    }

    override suspend fun clearAuthoritativeHash() {
        clearPendingHash()
        preferencesRepository.clearPinHash()
    }

    companion object {
        private const val STAGE_PREFS_NAME = "focus_harbor_pin_stage"
        private const val KEY_PENDING_PIN_HASH = "pin_hash_pending"
    }
}

/**
 * Manages the 5-digit Self-Lock PIN lifecycle (`02_AppFlow.md` §16c):
 * atomic two-step write (stage pending hash then swap authoritative hash) so failures or
 * partial writes keep the previous hash intact.
 */
class PinManager(
    private val storage: PinHashStorage,
    private val hasher: PinHasher = AndroidKeystorePinHasher(),
) {
    suspend fun isPinSet(): Boolean = !storage.readAuthoritativeHash().isNullOrBlank()

    suspend fun verify(pin: String): Boolean {
        if (!isValidPinFormat(pin)) return false
        val stored = storage.readAuthoritativeHash() ?: return false
        return hasher.verifyPin(pin, stored)
    }

    suspend fun setPin(pin: String): Result<Unit> = runCatching {
        require(isValidPinFormat(pin)) { "Self-Lock PIN must be exactly $PIN_LENGTH digits" }
        val hash = hasher.hashPin(pin)
        storage.writePendingHash(hash)
        try {
            storage.commitAuthoritativeHash(hash)
        } finally {
            runCatching { storage.clearPendingHash() }
        }
    }

    suspend fun clearPin() {
        storage.clearAuthoritativeHash()
    }

    companion object {
        const val PIN_LENGTH = 5

        fun isValidPinFormat(pin: String): Boolean =
            pin.length == PIN_LENGTH && pin.all { it in '0'..'9' }
    }
}
