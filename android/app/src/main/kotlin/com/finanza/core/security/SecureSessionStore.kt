package com.finanza.core.security

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import androidx.datastore.tink.AeadSerializer
import com.google.crypto.tink.Aead
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.aead.AesGcmKeyManager
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private object SessionJsonSerializer : Serializer<SessionModel> {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override val defaultValue: SessionModel = SessionModel()

    override suspend fun readFrom(input: InputStream): SessionModel {
        return try {
            val bytes = input.readBytes()
            if (bytes.isEmpty()) defaultValue else json.decodeFromString(SessionModel.serializer(), bytes.decodeToString())
        } catch (ex: SerializationException) {
            throw CorruptionException("Sesión corrupta en DataStore", ex)
        }
    }

    override suspend fun writeTo(t: SessionModel, output: OutputStream) {
        output.write(json.encodeToString(SessionModel.serializer(), t).encodeToByteArray())
    }
}

/**
 * Almacenamiento seguro de tokens JWT mediante Jetpack DataStore + Tink AES-256-GCM + Android Keystore.
 * Nunca guarda tokens en texto plano.
 */
@Singleton
class SecureSessionStore @Inject constructor(
    private val context: Context
) {

    private val dataStore: DataStore<SessionModel> by lazy {
        AeadConfig.register()

        val keysetHandle = AndroidKeysetManager.Builder()
            .withSharedPref(context, "finanza_tink_keyset_prefs", "finanza_session_keyset")
            .withKeyTemplate(AesGcmKeyManager.aes256GcmTemplate())
            .withMasterKeyUri("android-keystore://finanza_session_master_key")
            .build()
            .keysetHandle

        val aead = keysetHandle.getPrimitive(RegistryConfiguration.get(), Aead::class.java)

        val aeadSerializer = AeadSerializer(
            aead = aead,
            wrappedSerializer = SessionJsonSerializer,
            associatedData = "finanza_session_v1".encodeToByteArray()
        )

        DataStoreFactory.create(
            serializer = aeadSerializer,
            corruptionHandler = ReplaceFileCorruptionHandler { SessionModel() },
            scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
            produceFile = { context.dataStoreFile("finanza_secure_session.enc") }
        )
    }

    val sessionFlow: Flow<SessionModel>
        get() = dataStore.data

    suspend fun currentSession(): SessionModel = dataStore.data.first()

    suspend fun getOrCreateDeviceIdentifier(): String {
        val current = currentSession()
        if (current.deviceIdentifier.isNotBlank()) return current.deviceIdentifier
        val generated = UUID.randomUUID().toString()
        dataStore.updateData { it.copy(deviceIdentifier = generated) }
        return generated
    }

    suspend fun saveSession(session: SessionModel) {
        val existingDeviceId = currentSession().deviceIdentifier.ifBlank { UUID.randomUUID().toString() }
        dataStore.updateData {
            session.copy(deviceIdentifier = session.deviceIdentifier.ifBlank { existingDeviceId })
        }
    }

    suspend fun clearSessionPreservingDevice() {
        val existingDeviceId = currentSession().deviceIdentifier.ifBlank { UUID.randomUUID().toString() }
        dataStore.updateData {
            SessionModel(deviceIdentifier = existingDeviceId)
        }
    }
}
