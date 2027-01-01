package com.esp32controlhub.app
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
class DeviceRepositoryTest { @Test fun mockCommandAcknowledgesAndEchoes()= runBlocking { val result=DeviceRepository().send("unit-device","gpio",true);assertTrue(result.getBoolean("success"));assertEquals("gpio",result.getJSONObject("echo").getString("command")) };@Test fun mockStatusContainsTelemetry()= runBlocking { val result=DeviceRepository().refresh("unit-device");assertTrue(result.getBoolean("online"));assertEquals(24.8,result.getJSONObject("telemetry").getDouble("temperature"),0.0) } }
