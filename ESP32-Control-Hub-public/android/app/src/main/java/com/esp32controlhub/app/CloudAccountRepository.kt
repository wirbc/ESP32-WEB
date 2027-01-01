package com.esp32controlhub.app

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Encrypts the short-lived bearer session with a non-exportable Android Keystore AES key. */
class SecureSessionStore(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("hub_session", Context.MODE_PRIVATE)
    private val alias = "esp32-control-hub-session-v1"
    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(alias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setRandomizedEncryptionRequired(true).build())
        return generator.generateKey()
    }
    fun save(token: String) { val cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key());val encrypted=cipher.doFinal(token.toByteArray());prefs.edit().putString("iv",Base64.encodeToString(cipher.iv,Base64.NO_WRAP)).putString("token",Base64.encodeToString(encrypted,Base64.NO_WRAP)).apply() }
    fun load(): String? = try { val iv=prefs.getString("iv",null)?:return null;val blob=prefs.getString("token",null)?:return null;val cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,Base64.decode(iv,Base64.NO_WRAP)));String(cipher.doFinal(Base64.decode(blob,Base64.NO_WRAP))) } catch (_: Exception) { clear(); null }
    fun clear() { prefs.edit().clear().apply() }
}

class CloudAccountRepository(private val baseUrl: String) {
    suspend fun login(email: String,password: String)=request("/api/auth/login",null,JSONObject().put("email",email).put("password",password))
    suspend fun register(email: String,password: String)=request("/api/auth/register",null,JSONObject().put("email",email).put("password",password))
    suspend fun me(session: String)=request("/api/auth/me",session,null)
    suspend fun devices(session: String)=request("/api/devices",session,null)
    suspend fun latestApp()=request("/api/app/latest",null,null)
    suspend fun latestFirmware(board:String="esp32dev")=request("/api/firmware/latest?board=$board",null,null)
    suspend fun updateHistory(session:String,deviceId:String)=request("/api/devices/$deviceId/updates",session,null)
    suspend fun addDevice(session: String,id: String,name: String,transport: String)=request("/api/devices",session,JSONObject().put("id",id).put("name",name).put("transport",transport))
    private suspend fun request(path:String,session:String?,body:JSONObject?):JSONObject=withContext(Dispatchers.IO){val c=URL(baseUrl.trimEnd('/')+path).openConnection() as HttpURLConnection;c.requestMethod=if(body==null)"GET" else "POST";c.connectTimeout=5000;c.readTimeout=7000;if(session!=null)c.setRequestProperty("Authorization","Bearer $session");if(body!=null){c.doOutput=true;c.setRequestProperty("Content-Type","application/json");c.outputStream.use{it.write(body.toString().toByteArray())}};val code=c.responseCode;val stream=if(code in 200..299)c.inputStream else c.errorStream;val result=JSONObject(stream?.bufferedReader()?.use{it.readText()}.orEmpty());c.disconnect();if(code !in 200..299)throw IllegalStateException(result.optString("error","HTTP $code"));result}
}
