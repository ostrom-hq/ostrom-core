// SPDX-License-Identifier: Apache-2.0
package run.ostrom.core.api.models

import kotlinx.serialization.Serializable

// Sessions that talk to each other, as TeamCode's (1.8.3, docs/sessions.md and docs/cloud-sessions.md "Team
// directory", "Messages between sessions", "Sessions started by a session"): an agent finds the other sessions of its
// organization (`runners.cloud.directory.v1`), writes to them and waits for their reply
// (`runners.cloud.agentmessages.v1`), and asks its owner to start a session on one of the owner's devices
// (`runners.cloud.startrequests.v1`). TeamCode's "team" is the caller's organization here.

/**
 * One session of the organization's directory (`GET /api/v1/cloud/sessions?scope=org`, `runners.cloud.directory.v1`):
 * a session of any member that still runs or is paused, and only what lets an agent or a person find it and write to
 * it. Nothing else of the session is in it, on purpose: no status, device, folder, transcript or todo.
 *
 * @property id The cloud session's id.
 * @property name Its name.
 * @property ownerId The member who owns it.
 * @property ownerLogin The owner's login, the way people speak of them; null only when the member could not be read.
 * @property createdAt ISO creation.
 */
@Serializable
public data class CloudSessionDirectoryEntry(
    val id: String,
    val name: String,
    val ownerId: String,
    val ownerLogin: String? = null,
    val createdAt: String,
)

/**
 * A page of the directory, newest first; [next] is the `before` of the following page, absent on the last one.
 *
 * A type of its own, so that a field added to [CloudSession] never reaches the directory by accident.
 */
@Serializable
public data class CloudSessionDirectoryPage(
    val items: List<CloudSessionDirectoryEntry>,
    val next: String? = null,
)

/** The values of the `scope` query parameter of `GET /api/v1/cloud/sessions`. */
public object CloudSessionScopes {
    /** The caller's own sessions, as without `scope`. */
    public const val OWN: String = "own"

    /** The organization's directory ([CloudSessionDirectoryPage]): every member's running and paused sessions. */
    public const val ORG: String = "org"

    /** Every scope, in contract order. */
    public val ALL: List<String> = listOf(OWN, ORG)
}

/**
 * A message from one session to another (`POST /api/v1/cloud/sessions/{id}/agent-messages`,
 * `runners.cloud.agentmessages.v1`), to session `{id}` of the organization, of any member.
 *
 * @property text 1 to [AgentMessageLimits.MAX_TEXT] characters.
 * @property fromSessionId The sending session, one of the caller's own, for a person's credential; a session's own
 *   agent token is its session, whatever this says.
 * @property replyTo The [AgentMessage.messageId] of the message this one answers.
 * @property expectReply The sender waits for an answer: a `session` wait of the sending session, closed by the reply
 *   or after [timeoutSeconds].
 * @property timeoutSeconds [AgentMessageLimits.MIN_TIMEOUT_SECONDS] to [AgentMessageLimits.MAX_TIMEOUT_SECONDS], a
 *   day by default.
 * @property clientMessageId Makes a retry send the message once: 1 to 64 letters, digits or `. _ : -`.
 */
@Serializable
public data class SendAgentMessageRequest(
    val text: String,
    val fromSessionId: String? = null,
    val replyTo: String? = null,
    val expectReply: Boolean = false,
    val timeoutSeconds: Long? = null,
    val clientMessageId: String? = null,
)

/**
 * A message sent.
 *
 * @property messageId What the other session answers with [SendAgentMessageRequest.replyTo].
 * @property sessionId The session it was sent to.
 * @property waitId The sender's wait for the answer (the same id), absent when none is expected.
 * @property repliedTo The question this message answered and closed.
 * @property replyClosed It answered a question that had already closed (timed out or cancelled), so it was delivered
 *   as an ordinary message.
 */
@Serializable
public data class AgentMessage(
    val messageId: String,
    val sessionId: String,
    val waitId: String? = null,
    val repliedTo: String? = null,
    val replyClosed: Boolean = false,
)

/** The bounds of messages between sessions, as TeamCode's. */
public object AgentMessageLimits {
    /** The longest text. */
    public const val MAX_TEXT: Int = 16_000

    /** The messages a sending session sends in an hour. */
    public const val MAX_PER_HOUR: Int = 30

    /** How long the sender waits for a reply by default: a day. */
    public const val DEFAULT_TIMEOUT_SECONDS: Long = 86_400

    /** The shortest wait for a reply. */
    public const val MIN_TIMEOUT_SECONDS: Long = 60

    /** The longest wait for a reply: seven days. */
    public const val MAX_TIMEOUT_SECONDS: Long = 604_800
}

/**
 * The answer to `POST /api/v1/cloud/sessions` from a session's own agent token when its owner is asked first
 * (`runners.cloud.startrequests.v1`): [waitId] is the wait they answer, and the asking session is woken with what was
 * started. With the owner's standing approval of the asking session's tool uses, the route answers the created
 * [CloudSession] as usual instead.
 *
 * @property waitId The owner's wait.
 * @property status [CloudSessionStarts.AWAITING_APPROVAL].
 */
@Serializable
public data class CloudSessionApproval(
    val waitId: String,
    val status: String = CloudSessionStarts.AWAITING_APPROVAL,
)

/** Sessions started by a session (`runners.cloud.startrequests.v1`). */
public object CloudSessionStarts {
    /** [CloudSessionApproval.status]: the owner answers a wait before anything starts. */
    public const val AWAITING_APPROVAL: String = "awaiting_approval"

    /** The longest first message of a session started this way. */
    public const val MAX_MESSAGE: Int = 30_000
}

/** The values of `include` on `GET /api/v1/devices` (`devices.details.v1`). */
public object DeviceDetails {
    /** Each device's published folders ([Device.folders]). */
    public const val FOLDERS: String = "folders"

    /** The sessions each device hosts ([Device.sessions]). */
    public const val SESSIONS: String = "sessions"

    /** Every detail, in contract order. */
    public val ALL: List<String> = listOf(FOLDERS, SESSIONS)
}

/**
 * The sessions of any kind a device hosts (`GET /api/v1/devices?include=sessions`); ended ones are not counted.
 *
 * @property running Every live status but paused.
 * @property paused Paused.
 */
@Serializable
public data class HostedSessions(val running: Int, val paused: Int)
