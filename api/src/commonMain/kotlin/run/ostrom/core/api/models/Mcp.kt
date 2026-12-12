// SPDX-License-Identifier: Apache-2.0
package run.ostrom.core.api.models

import kotlinx.serialization.Serializable

// MCP servers relayed by Ostrom, as a member reads and declares their personal ones (`mcp.personal.v1`, TeamCode
// #269). The same model is the request and the answer: the server ignores the read-only properties it is sent.

/**
 * An MCP server relayed by Ostrom; its credentials stay on the server.
 *
 * @property name 1 to 64 characters of `[a-z0-9._-]`, starting with a letter or a digit.
 * @property url The upstream URL of an HTTP server; for a stdio server, answers read `stdio:<launcher>:<package>`.
 * @property transport `http` or `stdio`.
 * @property secretNames The secrets the server uses (a member's personal secrets for a personal server).
 * @property tools The tools it exposes, when known.
 * @property agentName The name the agent sees, in a member's list (read only).
 * @property state A stdio server's process as last recorded (`idle`, `starting`, `ready`, `failed`, `backoff`,
 *   `unknown`), in a member's list (read only).
 * @property failure The last failure of that process not yet followed by a successful start (read only).
 * @property path The relay endpoint, in a member's list (read only).
 * @property credentialHeader The header carrying the credential, when not `Authorization: Bearer`.
 * @property stdio A command run by the MCP host; its launcher, package, args and env never change after creation, only
 *   its secrets may.
 * @property version Bumped at each change (read only).
 * @property owner The member a personal server belongs to; null for a team server (read only).
 * @property oauth How an HTTPS server that asks for an OAuth sign-in obtains its tokens (`mcp.oauth.v1`, ostrom-server
 *   docs/mcp-oauth.md), instead of a credential; fixed at creation like the URL, except the secret of its client.
 * @property authorization The connection state of an OAuth server in a member's list (read only): `connected`,
 *   `needs_authorization`, `expired` or `failed`, an open list.
 * @property authorizeUrl The console page where that server is connected, in a member's list (read only).
 * @property connection The connection state of a shared OAuth server in an administrator's list (read only), with the
 *   values of [authorization]; a per-member server's connections are on its assignments.
 */
@Serializable
public data class McpServer(
    val name: String,
    val url: String = "",
    val transport: String,
    val secretNames: List<String> = emptyList(),
    val tools: List<String>? = null,
    val enabled: Boolean = true,
    val scope: String = "shared",
    val agentName: String? = null,
    val state: String? = null,
    val failure: String? = null,
    val path: String? = null,
    val credentialHeader: String? = null,
    val stdio: McpStdioSpec? = null,
    val version: Int? = null,
    val createdAt: String? = null,
    val owner: String? = null,
    val oauth: McpOAuthSettings? = null,
    val authorization: String? = null,
    val authorizeUrl: String? = null,
    val connection: String? = null,
)

/**
 * How an HTTPS MCP server obtains OAuth tokens (`mcp.oauth.v1`, TeamCode's docs/mcp-oauth.md). The authorization server,
 * its endpoints and the scopes it offers are discovered from the MCP server; the members (a per-member server) or an
 * administrator (a shared one) connect it from the console, and a service account needs no one.
 *
 * @property grant `authorization_code` (a person signs in from the console) or `client_credentials` (a service
 *   account: a shared server only, with [clientId] and [clientSecret]), an open list.
 * @property clientId A client the administrator registered with the authorization server; required for
 *   `client_credentials`. Without it, Ostrom uses its client ID metadata document or registers itself.
 * @property clientSecret The name of the secret holding that client's secret (an organization secret for a team
 *   server, the owner's personal secret for a personal one), never its value.
 * @property scope Space-separated scopes to request instead of those the server advertises.
 * @property tokenEndpoint `client_credentials` only: the token URL of a server that publishes no metadata.
 * @property clientAuth `client_secret_basic`, `client_secret_post` or `none`; chosen from the authorization server's
 *   metadata when absent.
 */
@Serializable
public data class McpOAuthSettings(
    val grant: String,
    val clientId: String? = null,
    val clientSecret: String? = null,
    val scope: String? = null,
    val tokenEndpoint: String? = null,
    val clientAuth: String? = null,
)

/**
 * A server run by the MCP host from a pinned package.
 *
 * @property launcher `npm` or `pypi`.
 * @property packageName `name@1.2.3` (npm) or `name==1.2.3` (PyPI).
 * @property env Plain environment variables of the process.
 * @property secretEnv Variable name to the name of the secret the server injects.
 */
@Serializable
public data class McpStdioSpec(
    val launcher: String,
    val packageName: String,
    val args: List<String> = emptyList(),
    val env: Map<String, String> = emptyMap(),
    val secretEnv: Map<String, String> = emptyMap(),
)

/** The caller's personal MCP servers (`GET /api/v1/me/mcp/servers`). */
@Serializable
public data class McpServerList(
    val items: List<McpServer>,
    val next: String? = null,
)
