// SPDX-License-Identifier: Apache-2.0
package run.ostrom.core.api

import run.ostrom.core.api.models.AgentMessage
import run.ostrom.core.api.models.AgentMessageLimits
import run.ostrom.core.api.models.CloudSessionApproval
import run.ostrom.core.api.models.CloudSessionDirectoryEntry
import run.ostrom.core.api.models.CloudSessionDirectoryPage
import run.ostrom.core.api.models.CloudSessionScopes
import run.ostrom.core.api.models.CloudSessionStarts
import run.ostrom.core.api.models.Device
import run.ostrom.core.api.models.DeviceDetails
import run.ostrom.core.api.models.DeviceFolder
import run.ostrom.core.api.models.HostedSessions
import run.ostrom.core.api.models.SendAgentMessageRequest
import run.ostrom.core.api.models.ServerFeatures
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SessionDirectoryModelsTest {
    @Test
    fun theScopesDetailsAndBoundsAreTeamCodes() {
        assertEquals(listOf("own", "org"), CloudSessionScopes.ALL)
        assertEquals(listOf("folders", "sessions"), DeviceDetails.ALL)
        val bounds = listOf(
            AgentMessageLimits.MAX_TEXT.toLong(),
            AgentMessageLimits.MAX_PER_HOUR.toLong(),
            AgentMessageLimits.DEFAULT_TIMEOUT_SECONDS,
            AgentMessageLimits.MIN_TIMEOUT_SECONDS,
            AgentMessageLimits.MAX_TIMEOUT_SECONDS,
            CloudSessionStarts.MAX_MESSAGE.toLong(),
        )
        assertEquals(listOf(16_000L, 30L, 86_400L, 60L, 604_800L, 30_000L), bounds)
    }

    @Test
    fun theFeatureKeysAreListed() {
        val keys = listOf(
            ServerFeatures.RUNNERS_CLOUD_DIRECTORY,
            ServerFeatures.RUNNERS_CLOUD_AGENT_MESSAGES,
            ServerFeatures.RUNNERS_CLOUD_START_REQUESTS,
            ServerFeatures.DEVICES_DETAILS,
            ServerFeatures.SESSIONS_MCP,
        )
        assertTrue(ServerFeatures.ALL.containsAll(keys))
        assertEquals("sessions.mcp.v1", ServerFeatures.SESSIONS_MCP)
    }

    @Test
    fun aDirectoryPageCarriesOnlyWhatFindsASession() {
        val text = """{"items":[{"id":"s1","name":"Fix the login","ownerId":"u1","ownerLogin":"ada",""" +
            """"createdAt":"2026-12-12T10:00:00Z"}],"next":"s1"}"""
        val page = OstromJson.decodeFromString(CloudSessionDirectoryPage.serializer(), text)
        val entry = CloudSessionDirectoryEntry("s1", "Fix the login", "u1", "ada", "2026-12-12T10:00:00Z")
        assertEquals(entry, page.items.single())
        assertEquals("s1", page.next)
    }

    @Test
    fun aMessageAndItsAnswerKeepTheirDefaults() {
        val text = """{"text":"Is the API merged?"}"""
        val request = OstromJson.decodeFromString(SendAgentMessageRequest.serializer(), text)
        assertEquals(SendAgentMessageRequest("Is the API merged?"), request)
        assertEquals(false, request.expectReply)
        val sent = OstromJson.decodeFromString(AgentMessage.serializer(), """{"messageId":"m1","sessionId":"s2"}""")
        assertNull(sent.waitId)
        assertEquals(false, sent.replyClosed)
        val approval = OstromJson.decodeFromString(CloudSessionApproval.serializer(), """{"waitId":"w1"}""")
        assertEquals(CloudSessionStarts.AWAITING_APPROVAL, approval.status)
    }

    @Test
    fun aDeviceCarriesItsDetailsOnlyWhenAsked() {
        val plain = OstromJson.decodeFromString(Device.serializer(), """{"id":"d1","name":"Laptop"}""")
        assertNull(plain.folders)
        assertNull(plain.sessions)
        val detailed = OstromJson.decodeFromString(
            Device.serializer(),
            """{"id":"d1","name":"Laptop","folders":[{"id":"api","name":"api"}],"sessions":{"running":1,"paused":2}}""",
        )
        assertEquals(listOf(DeviceFolder("api", "api")), detailed.folders)
        assertEquals(HostedSessions(1, 2), detailed.sessions)
    }
}
