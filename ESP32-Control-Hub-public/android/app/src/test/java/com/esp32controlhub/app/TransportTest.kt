package com.esp32controlhub.app
import org.junit.Assert.*
import org.junit.Test
class TransportTest {
 @Test fun retryDelayIsBoundedAndExponential(){assertEquals(250L,retryDelayMs(0));assertEquals(500L,retryDelayMs(1));assertEquals(8000L,retryDelayMs(20))}
 @Test fun commandEnvelopeHasStableFields(){val c=commandEnvelope("LED",true);assertEquals("led",c.getString("command"));assertTrue(c.getBoolean("value"));assertTrue(c.getString("commandId").isNotBlank())}
 @Test fun mockProvidesTelemetryAndAcknowledges(){val t=MockTransport();kotlinx.coroutines.runBlocking{assertTrue(t.health().getBoolean("ok"));assertTrue(t.status("mock").getBoolean("online"));assertTrue(t.command("mock",commandEnvelope("led",true)).getBoolean("success"))}}
}
