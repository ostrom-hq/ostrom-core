// SPDX-License-Identifier: Apache-2.0
package run.ostrom.core.client

import io.ktor.client.request.HttpRequestData
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The `label` filter of the cloud sessions list (`runners.cloud.labels.v1`). */
class CloudSessionLabelsClientTest {
    private fun HttpRequestData.call(): String = "${method.value} ${url.encodedPath}" +
        if (url.parameters.isEmpty()) "" else "?" + url.encodedQuery

    @Test
    fun eachLabelIsOneRepeatedFilterAndNoneSendsNone() = runTest {
        val server = ScriptedServer { json("""{"items":[]}""") }
        server.client().use { client ->
            client.cloudSessions.list(labels = mapOf("task" to "a=b", "ostrom.parent" to "s1"))
            client.cloudSessions.list()
        }
        assertEquals(listOf("task=a=b", "ostrom.parent=s1"), server.requests[0].url.parameters.getAll("label"))
        assertEquals(setOf("label"), server.requests[0].url.parameters.names())
        assertEquals("GET /api/v1/cloud/sessions", server.requests[1].call())
    }
}
