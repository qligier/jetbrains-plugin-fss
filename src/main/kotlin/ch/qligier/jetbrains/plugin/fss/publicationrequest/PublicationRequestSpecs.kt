/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.publicationrequest

/**
 * The `publication-request.json` file, as the IG Publisher checks it (`PublicationChecker`) and as the HL7 Confluence page
 * "IG Publication Request Documentation" describes it. Where they disagree, the plugin follows the IG Publisher, since it is what
 * stops a publication. The schema (`/publicationrequest/schema.json`) has the properties and their values.
 */
object PublicationRequestSpecs {
    const val FILENAME = "publication-request.json"

    const val MODE_WORKING = "working"
    const val MODE_MILESTONE = "milestone"
    const val MODE_TECHNICAL_CORRECTION = "technical-correction"
    const val MODE_WITHDRAWAL = "withdrawal"

    /** Required for the first publication, and an error after it. */
    val FIRST_PUBLICATION_ONLY = listOf("title", "category", "introduction", "ci-build")

    /** Required for the first publication, and ignored after it. */
    val FIRST_PUBLICATION_REGISTRY = listOf("registry-description", "registry-country", "registry-authority")

    /** SemVer 2.0.0 (https://semver.org), with the patch number: the IG Publisher's `VersionUtilities.isSemVer(version, false)`. */
    val SEMVER =
        Regex(
            """^(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)""" +
                """(?:-((?:0|[1-9]\d*|\d*[a-zA-Z-][0-9a-zA-Z-]*)(?:\.(?:0|[1-9]\d*|\d*[a-zA-Z-][0-9a-zA-Z-]*))*))?""" +
                """(?:\+([0-9a-zA-Z-]+(?:\.[0-9a-zA-Z-]+)*))?$""",
        )

    /** A URL with a scheme (`https:`, `urn:`), which `changes` must not be. */
    val ABSOLUTE_URL = Regex("^[A-Za-z][A-Za-z0-9+.-]*:")

    /** The IG Publisher's `Utilities.pathURL`: joins two URL parts with a single `/`. */
    fun joinUrl(
        base: String,
        part: String,
    ): String = base.trimEnd('/') + "/" + part.trimStart('/')
}
