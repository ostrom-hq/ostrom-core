// SPDX-License-Identifier: Apache-2.0
package run.ostrom.core.client.contract

/**
 * What the core models and the client carry that the server's document does not serve yet. Each entry is a server gap
 * reported to the coordinator, to be ported to ostrom-server, not a model to delete: [ContractTest] lets these
 * differences through and fails once one is served (the entry is then stale and goes, with the bump of
 * `client/openapi.version`). Any other difference fails the check.
 */
internal object ServerGaps {

    /** `Model.property`: a property of a core model that the document's schema lacks, with why it stays. */
    val properties: Map<String, String> = mapOf(
        "Device.folders" to "devices.details.v1 (TeamCode #290): served with the sessions port in ostrom-server",
        "Device.sessions" to "devices.details.v1 (TeamCode #290): served with the sessions port in ostrom-server",
        // mcp.oauth.v1 (TeamCode 1.8.4, docs/mcp-oauth.md): in the ostrom-server pull request that follows.
        "McpServer.oauth" to "OAuth with upstream MCP servers, served by the next server release",
        "McpServer.authorization" to "OAuth with upstream MCP servers, served by the next server release",
        "McpServer.authorizeUrl" to "OAuth with upstream MCP servers, served by the next server release",
        "McpServer.connection" to "OAuth with upstream MCP servers, served by the next server release",
    )

    /** `client.call?parameter`: a query parameter a client call sends that the document's operation lacks. */
    val queryParameters: Map<String, String> = emptyMap()
}
