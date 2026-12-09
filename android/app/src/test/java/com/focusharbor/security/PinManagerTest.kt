package com.focusharbor.security

import java.io.IOException
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

internal class TestJvmSaltedHasher(
    private val random: SecureRandom = SecureRandom(),
) : PinHasher {
    override fun hashPin(pin: String): String {
        val salt = ByteArray(16).also { random.nextBytes(it) }
        val digest = sha256(salt, pin.toByteArray(Charsets.UTF_8))
        val combined = salt + digest
        return Base64.getEncoder().encodeToString(combined)
    }

    override fun verifyPin(pin: String, storedHash: String): Boolean {
        val raw = runCatching { Base64.getDecoder().decode(storedHash) }.getOrNull() ?: return false
        if (raw.size != 48) return false
        val salt = raw.copyOfRange(0, 16)
        val expected = raw.copyOfRange(16, 48)
        val actual = sha256(salt, pin.toByteArray(Charsets.UTF_8))
        return MessageDigest.isEqual(expected, actual)
    }

    private fun sha256(salt: ByteArray, pinBytes: ByteArray): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(salt)
        md.update(pinBytes)
        return md.digest()
    }
}

internal class InMemoryHashStorage : PinHashStorage {
    var authoritative: String? = null
    var pending: String? = null
    var failPendingWrite: Boolean = false
    var failCommitWrite: Boolean = false

    override suspend fun readAuthoritativeHash(): String? = authoritative

    override suspend fun writePendingHash(hash: String) {
        if (failPendingWrite) throw IOException("Simulated staging write failure")
        pending = hash
    }

    override suspend fun commitAuthoritativeHash(hash: String) {
        if (failCommitWrite) throw IOException("Simulated authoritative commit failure")
        authoritative = hash
    }

    override suspend fun clearPendingHash() {
        pending = null
    }

    override suspend fun clearAuthoritativeHash() {
        pending = null
        authoritative = null
    }
}

class PinManagerTest {

    @Test
    fun saltedHashesDifferForSamePinAndNeverContainPlaintext() {
        val hasher = TestJvmSaltedHasher()
        val pin = "13579"
        val hash1 = hasher.hashPin(pin)
        val hash2 = hasher.hashPin(pin)

        assertNotEquals(pin, hash1)
        assertNotEquals(pin, hash2)
        assertFalse(hash1.contains(pin))
        assertFalse(hash2.contains(pin))
        assertNotEquals(hash1, hash2)

        assertTrue(hasher.verifyPin(pin, hash1))
        assertTrue(hasher.verifyPin(pin, hash2))
        assertFalse(hasher.verifyPin("13578", hash1))
    }

    @Test
    fun atomicSetPinKeepsOldHashWhenStagingOrCommitFails() = runTest {
        val storage = InMemoryHashStorage()
        val manager = PinManager(storage = storage, hasher = TestJvmSaltedHasher())

        assertFalse(manager.isPinSet())
        assertTrue(manager.setPin("12345").isSuccess)
        assertTrue(manager.isPinSet())
        assertTrue(manager.verify("12345"))
        assertNull(storage.pending)

        // Simulate failure during pending stage
        storage.failPendingWrite = true
        val stageFailure = manager.setPin("98765")
        assertTrue(stageFailure.isFailure)
        assertTrue(manager.verify("12345"))
        assertFalse(manager.verify("98765"))
        storage.failPendingWrite = false

        // Simulate failure during authoritative commit after pending succeeded
        storage.failCommitWrite = true
        val commitFailure = manager.setPin("98765")
        assertTrue(commitFailure.isFailure)
        assertTrue(manager.verify("12345"))
        assertFalse(manager.verify("98765"))
        assertNull(storage.pending)
        storage.failCommitWrite = false

        // Clear removes PIN
        manager.clearPin()
        assertFalse(manager.isPinSet())
        assertFalse(manager.verify("12345"))
    }
}
