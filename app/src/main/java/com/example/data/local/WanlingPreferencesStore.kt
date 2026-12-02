package com.example.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.repository.LlmProviderType
import com.example.data.repository.UniversalProviderConfig
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val TAG = "WanlingPrefs"
private val Context.wanlingDataStore: DataStore<Preferences> by preferencesDataStore(name = "wanling_pu_prefs")

data class PersistedAutopilotPrefs(
    val isEnabled: Boolean = true,
    val speedMultiplier: Int = 1,
    val autoExpeditionEnabled: Boolean = true,
    val autoCaptureEnabled: Boolean = true,
    val autoBreedingEnabled: Boolean = true,
    val autoFormationEnabled: Boolean = false,
    val totalAutoCaptures: Int = 0,
    val totalAutoBreeds: Int = 0,
    val totalAutoExpeditions: Int = 0,
    val totalArenaMatches: Int = 0,
    val totalPeriodicEvolutions: Int = 0
)

data class PersistedGameSnapshot(
    val spiritStones: Int = 2400,
    val bossRaidStage: Int = 1,
    val unlockedRelics: Map<String, Int> = mapOf(
        "relic_xuanyuan" to 1,
        "relic_donghuang" to 1,
        "relic_shennong" to 1
    ),
    val equippedRelicBySpirit: Map<String, String> = mapOf(
        "yinglong" to "relic_xuanyuan",
        "zhuque" to "relic_shennong",
        "baihu" to "relic_donghuang"
    ),
    val providerConfig: UniversalProviderConfig = UniversalProviderConfig(),
    val autopilotPrefs: PersistedAutopilotPrefs = PersistedAutopilotPrefs()
)

/**
 * Persists player economy, relic progression, World Boss stage, autopilot preferences,
 * and AI provider settings via Jetpack DataStore (with AES-GCM Keystore encryption for API keys).
 */
class WanlingPreferencesStore(private val context: Context) {

    private object Keys {
        val SPIRIT_STONES = intPreferencesKey("spirit_stones")
        val BOSS_RAID_STAGE = intPreferencesKey("boss_raid_stage")
        val UNLOCKED_RELICS_JSON = stringPreferencesKey("unlocked_relics_json")
        val EQUIPPED_RELICS_JSON = stringPreferencesKey("equipped_relics_json")

        val PROVIDER_TYPE = stringPreferencesKey("provider_type")
        val CUSTOM_ENDPOINT = stringPreferencesKey("custom_endpoint_url")
        val CUSTOM_MODEL = stringPreferencesKey("custom_model_name")
        val CUSTOM_API_KEY_ENC = stringPreferencesKey("custom_api_key_enc")
        val EVOLUTION_INTERVAL = intPreferencesKey("evolution_interval_matches")

        val AUTOPILOT_ENABLED = booleanPreferencesKey("autopilot_enabled")
        val AUTOPILOT_SPEED = intPreferencesKey("autopilot_speed")
        val AUTO_EXPEDITION = booleanPreferencesKey("auto_expedition_enabled")
        val AUTO_CAPTURE = booleanPreferencesKey("auto_capture_enabled")
        val AUTO_BREEDING = booleanPreferencesKey("auto_breeding_enabled")
        val AUTO_FORMATION = booleanPreferencesKey("auto_formation_enabled")

        val TOTAL_CAPTURES = intPreferencesKey("total_auto_captures")
        val TOTAL_BREEDS = intPreferencesKey("total_auto_breeds")
        val TOTAL_EXPEDITIONS = intPreferencesKey("total_auto_expeditions")
        val TOTAL_MATCHES = intPreferencesKey("total_arena_matches")
        val TOTAL_EVOLUTIONS = intPreferencesKey("total_periodic_evolutions")
    }

    suspend fun loadSnapshot(): PersistedGameSnapshot {
        val prefs = context.wanlingDataStore.data.first()
        val defaults = PersistedGameSnapshot()

        val unlockedRelics = prefs[Keys.UNLOCKED_RELICS_JSON]?.let(::decodeIntMap) ?: defaults.unlockedRelics
        val equippedRelics = prefs[Keys.EQUIPPED_RELICS_JSON]?.let(::decodeStringMap) ?: defaults.equippedRelicBySpirit

        val providerType = prefs[Keys.PROVIDER_TYPE]?.let { name ->
            LlmProviderType.entries.find { it.name == name }
        } ?: LlmProviderType.LOCAL_EVOLUTION

        val decryptedKey = prefs[Keys.CUSTOM_API_KEY_ENC]?.let { SecretCipher.decrypt(it) }.orEmpty()

        val providerConfig = UniversalProviderConfig(
            providerType = providerType,
            customEndpointUrl = prefs[Keys.CUSTOM_ENDPOINT] ?: defaults.providerConfig.customEndpointUrl,
            customModelName = prefs[Keys.CUSTOM_MODEL] ?: defaults.providerConfig.customModelName,
            customApiKey = decryptedKey,
            evolutionIntervalMatches = (prefs[Keys.EVOLUTION_INTERVAL] ?: defaults.providerConfig.evolutionIntervalMatches)
                .coerceAtLeast(1)
        )

        val autopilotPrefs = PersistedAutopilotPrefs(
            isEnabled = prefs[Keys.AUTOPILOT_ENABLED] ?: true,
            speedMultiplier = (prefs[Keys.AUTOPILOT_SPEED] ?: 1).coerceIn(1, 4),
            autoExpeditionEnabled = prefs[Keys.AUTO_EXPEDITION] ?: true,
            autoCaptureEnabled = prefs[Keys.AUTO_CAPTURE] ?: true,
            autoBreedingEnabled = prefs[Keys.AUTO_BREEDING] ?: true,
            autoFormationEnabled = prefs[Keys.AUTO_FORMATION] ?: false,
            totalAutoCaptures = prefs[Keys.TOTAL_CAPTURES] ?: 0,
            totalAutoBreeds = prefs[Keys.TOTAL_BREEDS] ?: 0,
            totalAutoExpeditions = prefs[Keys.TOTAL_EXPEDITIONS] ?: 0,
            totalArenaMatches = prefs[Keys.TOTAL_MATCHES] ?: 0,
            totalPeriodicEvolutions = prefs[Keys.TOTAL_EVOLUTIONS] ?: 0
        )

        return PersistedGameSnapshot(
            spiritStones = (prefs[Keys.SPIRIT_STONES] ?: defaults.spiritStones).coerceAtLeast(0),
            bossRaidStage = (prefs[Keys.BOSS_RAID_STAGE] ?: defaults.bossRaidStage).coerceAtLeast(1),
            unlockedRelics = unlockedRelics,
            equippedRelicBySpirit = equippedRelics,
            providerConfig = providerConfig,
            autopilotPrefs = autopilotPrefs
        )
    }

    suspend fun saveEconomyAndProgression(
        spiritStones: Int,
        bossRaidStage: Int,
        unlockedRelics: Map<String, Int>,
        equippedRelicBySpirit: Map<String, String>
    ) {
        context.wanlingDataStore.edit { prefs ->
            prefs[Keys.SPIRIT_STONES] = spiritStones.coerceAtLeast(0)
            prefs[Keys.BOSS_RAID_STAGE] = bossRaidStage.coerceAtLeast(1)
            prefs[Keys.UNLOCKED_RELICS_JSON] = encodeIntMap(unlockedRelics)
            prefs[Keys.EQUIPPED_RELICS_JSON] = encodeStringMap(equippedRelicBySpirit)
        }
    }

    suspend fun saveProviderConfig(config: UniversalProviderConfig) {
        context.wanlingDataStore.edit { prefs ->
            prefs[Keys.PROVIDER_TYPE] = config.providerType.name
            prefs[Keys.CUSTOM_ENDPOINT] = config.customEndpointUrl
            prefs[Keys.CUSTOM_MODEL] = config.customModelName
            prefs[Keys.EVOLUTION_INTERVAL] = config.evolutionIntervalMatches.coerceAtLeast(1)
            if (config.customApiKey.isBlank()) {
                prefs.remove(Keys.CUSTOM_API_KEY_ENC)
            } else {
                prefs[Keys.CUSTOM_API_KEY_ENC] = SecretCipher.encrypt(config.customApiKey)
            }
        }
    }

    suspend fun saveAutopilotPrefs(autopilot: PersistedAutopilotPrefs) {
        context.wanlingDataStore.edit { prefs ->
            prefs[Keys.AUTOPILOT_ENABLED] = autopilot.isEnabled
            prefs[Keys.AUTOPILOT_SPEED] = autopilot.speedMultiplier
            prefs[Keys.AUTO_EXPEDITION] = autopilot.autoExpeditionEnabled
            prefs[Keys.AUTO_CAPTURE] = autopilot.autoCaptureEnabled
            prefs[Keys.AUTO_BREEDING] = autopilot.autoBreedingEnabled
            prefs[Keys.AUTO_FORMATION] = autopilot.autoFormationEnabled
            prefs[Keys.TOTAL_CAPTURES] = autopilot.totalAutoCaptures
            prefs[Keys.TOTAL_BREEDS] = autopilot.totalAutoBreeds
            prefs[Keys.TOTAL_EXPEDITIONS] = autopilot.totalAutoExpeditions
            prefs[Keys.TOTAL_MATCHES] = autopilot.totalArenaMatches
            prefs[Keys.TOTAL_EVOLUTIONS] = autopilot.totalPeriodicEvolutions
        }
    }

    private fun encodeIntMap(map: Map<String, Int>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun decodeIntMap(json: String): Map<String, Int>? {
        return try {
            val obj = JSONObject(json)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    put(key, obj.optInt(key, 1))
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse int map preference", e)
            null
        }
    }

    private fun encodeStringMap(map: Map<String, String>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun decodeStringMap(json: String): Map<String, String>? {
        return try {
            val obj = JSONObject(json)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = obj.optString(key, "")
                    if (value.isNotBlank()) put(key, value)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse string map preference", e)
            null
        }
    }
}

/**
 * Encrypts sensitive user tokens (such as custom OpenAI-compatible API keys) with Android Keystore AES-GCM.
 * Falls back cleanly to a tagged Base64 envelope in JVM/Robolectric unit test environments without Keystore.
 */
internal object SecretCipher {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "wanling_pu_api_key_aes_gcm"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val PREFIX_GCM = "gcm:"
    private const val PREFIX_FALLBACK = "b64:"

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (ks.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGen.init(spec)
        return keyGen.generateKey()
    }

    fun encrypt(plainText: String): String {
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + ciphertext.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
            PREFIX_GCM + Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (_: Exception) {
            // Unit-test / Robolectric environment without AndroidKeyStore provider
            PREFIX_FALLBACK + Base64.encodeToString(plainText.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        }
    }

    fun decrypt(encoded: String): String {
        return try {
            when {
                encoded.startsWith(PREFIX_GCM) -> {
                    val combined = Base64.decode(encoded.removePrefix(PREFIX_GCM), Base64.NO_WRAP)
                    if (combined.size <= 12) return ""
                    val iv = combined.copyOfRange(0, 12)
                    val ciphertext = combined.copyOfRange(12, combined.size)
                    val cipher = Cipher.getInstance(TRANSFORMATION)
                    cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
                    String(cipher.doFinal(ciphertext), Charsets.UTF_8)
                }
                encoded.startsWith(PREFIX_FALLBACK) -> {
                    val bytes = Base64.decode(encoded.removePrefix(PREFIX_FALLBACK), Base64.NO_WRAP)
                    String(bytes, Charsets.UTF_8)
                }
                else -> ""
            }
        } catch (_: Exception) {
            ""
        }
    }
}
