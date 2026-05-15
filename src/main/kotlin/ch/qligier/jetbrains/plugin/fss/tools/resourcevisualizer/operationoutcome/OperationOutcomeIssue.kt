/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.tools.resourcevisualizer.operationoutcome

import ch.qligier.jetbrains.plugin.fss.common.displayString
import ch.qligier.jetbrains.plugin.fss.common.integerOrNull
import ch.qligier.jetbrains.plugin.fss.common.textOrNull
import dev.ohs.fhir.model.r4.OperationOutcome
import dev.ohs.fhir.model.r4.terminologies.IssueSeverity
import dev.ohs.fhir.model.r4.terminologies.IssueType
import dev.ohs.fhir.model.r4.Extension as FhirExtension

data class OperationOutcomeIssue(
    val id: String?,
    val severity: OperationOutcomeIssueSeverity,
    val code: IssueType?,
    val details: String?,
    val diagnostics: String?,
    val locations: List<String>,
    val expressions: List<String>,
    // Supported extensions
    val line: Int? = null,
    val column: Int? = null,
    val issueSource: String? = null,
    val detectedIssue: String? = null,
    val messageId: String? = null,
    val instanceId: String? = null,
    val otherExtensions: List<ExtensionNode> = emptyList(),
) {
    companion object {
        // https://hl7.org/fhir/extensions/extensions-OperationOutcome.html
        const val EXT_URL_LINE = "http://hl7.org/fhir/StructureDefinition/operationoutcome-issue-line"
        const val EXT_URL_COL = "http://hl7.org/fhir/StructureDefinition/operationoutcome-issue-col"
        const val EXT_URL_ISSUE_SOURCE = "http://hl7.org/fhir/StructureDefinition/operationoutcome-issue-source"
        const val EXT_URL_DETECTED_ISSUE = "http://hl7.org/fhir/StructureDefinition/operationoutcome-detectedIssue"
        const val EXT_URL_MESSAGE_ID = "http://hl7.org/fhir/StructureDefinition/operationoutcome-message-id"
        const val EXT_URL_INSTANCE_ID = "http://hl7.org/fhir/StructureDefinition/operationoutcome-instance-id"
        private val KNOWN_EXTENSION_URLS =
            setOf(
                EXT_URL_LINE,
                EXT_URL_COL,
                EXT_URL_ISSUE_SOURCE,
                EXT_URL_DETECTED_ISSUE,
                EXT_URL_MESSAGE_ID,
                EXT_URL_INSTANCE_ID,
            )

        // Matches the inline comments added by the HL7 validator in expressions (e.g. a slash-star comment
        // containing the resource type and id).
        private val EXPRESSION_COMMENT = Regex("""/\*.*?\*/""")

        fun from(issue: OperationOutcome.Issue): OperationOutcomeIssue {
            val severity =
                when (issue.severity.value) {
                    IssueSeverity.Fatal -> OperationOutcomeIssueSeverity.FATAL
                    IssueSeverity.Error -> OperationOutcomeIssueSeverity.ERROR
                    IssueSeverity.Warning -> OperationOutcomeIssueSeverity.WARNING
                    IssueSeverity.Information -> OperationOutcomeIssueSeverity.INFORMATION
                    else -> OperationOutcomeIssueSeverity.UNKNOWN
                }
            return OperationOutcomeIssue(
                id = issue.id,
                severity = severity,
                code = issue.code.value,
                details = issue.details?.text?.value,
                diagnostics = issue.diagnostics?.value,
                locations = issue.location.mapNotNull { it.value },
                expressions = issue.expression.mapNotNull { it.value },
                line = issue.extension.integerOrNull(EXT_URL_LINE),
                column = issue.extension.integerOrNull(EXT_URL_COL),
                issueSource = issue.extension.textOrNull(EXT_URL_ISSUE_SOURCE),
                detectedIssue = issue.extension.textOrNull(EXT_URL_DETECTED_ISSUE),
                messageId = issue.extension.textOrNull(EXT_URL_MESSAGE_ID),
                instanceId = issue.extension.textOrNull(EXT_URL_INSTANCE_ID),
                otherExtensions =
                    issue.extension
                        .filter { it.url !in KNOWN_EXTENSION_URLS }
                        .map { ExtensionNode.from(it) },
            )
        }
    }

    fun humanDetails(): String = details ?: diagnostics ?: code?.code ?: "No details provided"

    /** The main message, re-flowed to be readable (see [IssueMessageFormatter]). */
    val formattedMessage: String by lazy { IssueMessageFormatter.format(humanDetails(), expressions + locations) }

    /** The diagnostics, if they are not already shown as the main message. */
    val separateDiagnostics: String? by lazy {
        if (details != null && diagnostics != null && diagnostics != details) {
            IssueMessageFormatter.format(diagnostics, expressions + locations)
        } else {
            null
        }
    }

    /** A one-line summary of the message, for lists. */
    fun summary(): String = formattedMessage.lineSequence().first().trim()

    /** The most precise location of the issue: the first expression, or the first location. */
    fun primaryLocation(): String? = expressions.firstOrNull() ?: locations.firstOrNull()

    /** The primary location without the validator inline comments, which are often very long. */
    fun shortPrimaryLocation(): String? = primaryLocation()?.replace(EXPRESSION_COMMENT, "")

    fun sourcePosition(): String? =
        when {
            line != null && column != null -> "Line $line, column $column"
            line != null -> "Line $line"
            column != null -> "Column $column"
            else -> null
        }

    /** Whether the issue contains the given (lowercase) text in one of its textual elements. */
    fun matches(lowercaseQuery: String): Boolean =
        sequenceOf(details, diagnostics, code?.code, messageId, issueSource, instanceId)
            .plus(expressions)
            .plus(locations)
            .filterNotNull()
            .any { it.lowercase().contains(lowercaseQuery) }

    fun codeDisplay(): String? = code?.display

    @Suppress("ktlint:standard:max-line-length")
    fun codeDefinition(): String? =
        when (code) {
            IssueType.Invalid -> "Content invalid against the specification or a profile."
            IssueType.Structure -> "A structural issue in the content such as wrong namespace, unable to parse the content completely, invalid syntax, etc."
            IssueType.Required -> "A required element is missing."
            IssueType.Value -> "An element or header value is invalid."
            IssueType.Invariant -> "A content validation rule failed - e.g. a schematron rule."
            IssueType.Security -> "An authentication/authorization/permissions issue of some kind."
            IssueType.Login -> "The client needs to initiate an authentication process."
            IssueType.Unknown -> "The user or system was not able to be authenticated (either there is no process, or the proferred token is unacceptable)."
            IssueType.Expired -> "User session expired; a login may be required."
            IssueType.Forbidden -> "The user does not have the rights to perform this action."
            IssueType.Suppressed -> "Some information was not or might not have been returned due to business rules, consent or privacy rules, or access permission constraints. This information may be accessible through alternate processes."
            IssueType.Processing -> "Processing issues. These are expected to be final e.g. there is no point resubmitting the same content unchanged."
            IssueType.Not_Supported -> "The interaction, operation, resource or profile is not supported."
            IssueType.Duplicate -> "An attempt was made to create a duplicate record."
            IssueType.Multiple_Matches -> "Multiple matching records were found when the operation required only one match."
            IssueType.Not_Found -> "The reference provided was not found. In a pure RESTful environment, this would be an HTTP 404 error, but this code may be used where the content is not found further into the application architecture."
            IssueType.Deleted -> "The reference pointed to content (usually a resource) that has been deleted."
            IssueType.Too_Long -> "Provided content is too long (typically, this is a denial of service protection type of error)."
            IssueType.Code_Invalid -> "The code or system could not be understood, or it was not valid in the context of a particular ValueSet.code."
            IssueType.Extension -> "An extension was found that was not acceptable, could not be resolved, or a modifierExtension was not recognized."
            IssueType.Too_Costly -> "The operation was stopped to protect server resources; e.g. a request for a value set expansion on all of SNOMED CT."
            IssueType.Business_Rule -> "The content/operation failed to pass some business rule and so could not proceed."
            IssueType.Conflict -> "Content could not be accepted because of an edit conflict (i.e. version aware updates). (In a pure RESTful environment, this would be an HTTP 409 error, but this code may be used where the conflict is discovered further into the application architecture.)."
            IssueType.Transient -> "Transient processing issues. The system receiving the message may be able to resubmit the same content once an underlying issue is resolved."
            IssueType.Lock_Error -> "A resource/record locking failure (usually in an underlying database)."
            IssueType.No_Store -> "The persistent store is unavailable; e.g. the database is down for maintenance or similar action, and the interaction or operation cannot be processed."
            IssueType.Exception -> "An unexpected internal error has occurred."
            IssueType.Timeout -> "An internal timeout has occurred."
            IssueType.Incomplete -> "Not all data sources typically accessed could be reached or responded in time, so the returned information might not be complete (applies to search interactions and some operations)."
            IssueType.Throttled -> "The system is not prepared to handle this request due to load management."
            IssueType.Informational -> "A message unrelated to the processing success of the completed operation (examples of the latter include things like reminders of password expiry, system maintenance times, etc.)."
            else -> null
        }
}

/**
 * An enumeration representing the severity of an issue in an OperationOutcome resource, plus the unknown value.
 **/
enum class OperationOutcomeIssueSeverity(
    val label: String,
    val pluralLabel: String,
) {
    FATAL("Fatal", "Fatal"),
    ERROR("Error", "Errors"),
    WARNING("Warning", "Warnings"),
    INFORMATION("Information", "Information"),
    UNKNOWN("Unknown", "Unknown"), // Represents an unknown value that is not part of the standard enumeration
}

/**
 * A simplified representation of an extension that isn't specifically supported, to display it generically.
 **/
data class ExtensionNode(
    val url: String,
    val value: String?,
    val children: List<ExtensionNode>,
) {
    companion object {
        fun from(extension: FhirExtension): ExtensionNode =
            ExtensionNode(
                url = extension.url,
                value = extension.value?.displayString(),
                children = extension.extension.map { from(it) },
            )
    }

    /** The last segment of the URL, which is usually a meaningful name. */
    fun shortName(): String = url.trimEnd('/').substringAfterLast('/')
}
