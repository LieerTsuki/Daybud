package com.example.lifemanager.data.growth

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.example.lifemanager.data.local.*
import com.example.lifemanager.domain.growth.*
import java.security.KeyStore
import java.util.Base64
import javax.crypto.*
import javax.crypto.spec.GCMParameterSpec

/** A missing key never turns an unreadable letter into an empty snapshot. */
object GrowthStorage {
    private const val alias = "daybud.letter.v1"

    @Synchronized private fun key(create: Boolean): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        check(create)
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).build())
        }.generateKey()
    }

    suspend fun read(db: LifeManagerDatabase): GrowthSnapshot {
        val raw = db.growthDao().read() ?: return GrowthSnapshot()
        val secret by lazy { key(false) }
        return GrowthJson.decode(raw) { encoded ->
            val bytes = Base64.getDecoder().decode(encoded)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secret, GCMParameterSpec(128, bytes, 0, 12))
            cipher.doFinal(bytes, 12, bytes.size - 12).toString(Charsets.UTF_8)
        }
    }

    suspend fun write(db: LifeManagerDatabase, data: GrowthSnapshot) {
        val secret by lazy { key(true) }
        val raw = GrowthJson.encode(data) { body ->
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, secret)
            check(cipher.iv.size == 12)
            Base64.getEncoder().encodeToString(cipher.iv + cipher.doFinal(body.toByteArray()))
        }
        require(raw.toByteArray().size < 1_800_000) { "成长工具存储容量不足" }
        db.growthDao().put(GrowthEntity(content = raw))
    }
}
