// SPDX-License-Identifier: Apache-2.0
package run.ostrom.core.api

import run.ostrom.core.api.models.CloudSession
import run.ostrom.core.api.models.CloudSessionLabels
import run.ostrom.core.api.models.CreateCloudSessionRequest
import run.ostrom.core.api.models.ServerFeatures
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Labels on cloud sessions (`runners.cloud.labels.v1`, TeamCode's `cloud_session_labels`). */
class CloudSessionLabelsModelsTest {
    private val session = """{"id":"s1","name":"n","owner":"m1","agent":"claude","status":"running",""" +
        """"desiredStatus":"running","epoch":1,"limits":{"idleTimeoutMinutes":30,"maxRunMinutes":240,""" +
        """"restrictedEgress":false},"updatedAt":"t","createdAt":"t""""

    @Test
    fun theBoundsAndTheParentLabelAreTeamCodes() {
        assertEquals(16, CloudSessionLabels.MAX)
        assertEquals(256, CloudSessionLabels.MAX_VALUE)
        assertEquals("ostrom.parent", CloudSessionLabels.PARENT)
        assertEquals(63, CloudSessionLabels.MAX_KEY)
        assertEquals("runners.cloud.labels.v1", ServerFeatures.RUNNERS_CLOUD_LABELS)
        assertTrue(ServerFeatures.RUNNERS_CLOUD_LABELS in ServerFeatures.ALL)
    }

    @Test
    fun aSessionReadsItsLabelsAndAnOlderAnswerHasNone() {
        val older = OstromJson.decodeFromString(CloudSession.serializer(), "$session}")
        assertNull(older.labels)
        val labelled = OstromJson.decodeFromString(
            CloudSession.serializer(),
            """$session,"labels":{"ostrom.parent":"s0","task":"1234"}}""",
        )
        assertEquals(mapOf("ostrom.parent" to "s0", "task" to "1234"), labelled.labels)
    }

    @Test
    fun aCreationLeavesOutLabelsItDoesNotSend() {
        val serializer = CreateCloudSessionRequest.serializer()
        val plain = OstromJson.encodeToString(serializer, CreateCloudSessionRequest("claude"))
        assertFalse("labels" in plain, plain)
        val labelled = CreateCloudSessionRequest("claude", labels = mapOf("task" to "1234"))
        val text = OstromJson.encodeToString(serializer, labelled)
        assertTrue(""""labels":{"task":"1234"}""" in text, text)
    }

    @Test
    fun aKeyFollowsTeamCodesLabelRules() {
        listOf("a", "ostrom.parent", "a/b-c_d", "automation-test", "k1", "x".repeat(63)).forEach {
            assertTrue(CloudSessionLabels.KEY.matches(it), it)
        }
        listOf("", "A", "-a", "a-", "a.", "_a", "a b", "a=b", "x".repeat(64)).forEach {
            assertFalse(CloudSessionLabels.KEY.matches(it), it)
        }
    }

    @Test
    fun aValueIsShortAndHoldsNoControlCharacter() {
        listOf("", "1234", "a=b c", "é", "x".repeat(256)).forEach { assertTrue(CloudSessionLabels.isValue(it), it) }
        listOf("x".repeat(257), "a\nb", "\u0000", "tab\t").forEach { assertFalse(CloudSessionLabels.isValue(it), it) }
    }
}
