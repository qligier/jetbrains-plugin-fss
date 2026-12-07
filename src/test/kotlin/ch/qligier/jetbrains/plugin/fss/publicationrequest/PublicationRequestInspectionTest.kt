/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.publicationrequest

import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.openapi.application.WriteAction
import com.intellij.testFramework.fixtures.BasePlatformTestCase

/**
 * The publication-request.json inspections. Each problem is written `<highlighted text>: <message>`.
 */
class PublicationRequestInspectionTest : BasePlatformTestCase() {
    override fun setUp() {
        super.setUp()
        myFixture.enableInspections(
            PublicationRequestMissingPropertyInspection(),
            PublicationRequestForbiddenPropertyInspection(),
            PublicationRequestInvalidValueInspection(),
            PublicationRequestIgMismatchInspection(),
            PublicationRequestConventionInspection(),
        )
    }

    fun testValidWorkingRelease() {
        assertProblems(
            """
            {
              "package-id": "ch.fhir.ig.example",
              "version": "1.0.0-ballot",
              "path": "http://fhir.ch/ig/example/1.0.0-ballot",
              "mode": "working",
              "status": "ballot",
              "sequence": "STU 1",
              "desc": "Ballot",
              "descmd": "**Ballot**",
              "changes": "changes.html#1.0.0-ballot"
            }
            """,
        )
    }

    fun testValidFirstPublication() {
        assertProblems(
            """
            {
              "package-id": "ch.fhir.ig.example",
              "version": "1.0.0-ballot",
              "path": "http://fhir.ch/ig/example/STU1-ballot",
              "mode": "working",
              "status": "ballot",
              "sequence": "STU1",
              "desc": "First ballot",
              "first": true,
              "title": "Example IG",
              "category": "National Base",
              "introduction": "An example",
              "ci-build": "https://build.fhir.org/ig/example/example",
              "registry-description": "An example",
              "registry-country": "CH",
              "registry-authority": "HL7 Switzerland"
            }
            """,
        )
    }

    fun testValidMilestone() {
        sushiConfig = config("1.0.0")
        assertProblems(milestone("http://fhir.ch/ig/example/STU1"))
        assertProblems(milestone("http://fhir.ch/ig/example/1.0.0"))
    }

    fun testValidWithdrawal() {
        sushiConfig = config("1.0.0-withdrawal")
        assertProblems(
            """
            {
              "package-id": "ch.fhir.ig.example",
              "version": "1.0.0-withdrawal",
              "mode": "withdrawal",
              "status": "withdrawn",
              "sequence": "STU 1",
              "desc": "Withdrawn",
              "descmd": "Replaced by another IG",
              "registry-reason": "Replaced"
            }
            """,
        )
    }

    fun testMissingProperties() {
        assertProblems(
            """
            {
              "package-id": "ch.fhir.ig.example",
              "version": "1.0.0-ballot",
              "mode": "working",
              "sequence": "STU 1"
            }
            """,
            "{: The property 'path' is required, except for a withdrawal",
            "{: The property 'status' is required, except for a withdrawal",
            "{: A description of the release is required: 'desc', 'descmd' or both",
        )
    }

    fun testMissingFirstPublicationProperties() {
        assertProblems(
            """
            {
              "package-id": "ch.fhir.ig.example",
              "version": "1.0.0-ballot",
              "path": "http://fhir.ch/ig/example/1.0.0-ballot",
              "mode": "working",
              "status": "ballot",
              "sequence": "STU 1",
              "desc": "First ballot",
              "first": true,
              "title": "Example IG",
              "registry-country": "CH"
            }
            """,
            "\"first\": true: The property 'category' is required for the first publication",
            "\"first\": true: The property 'introduction' is required for the first publication",
            "\"first\": true: The property 'ci-build' is required for the first publication",
            "\"first\": true: The property 'registry-description' is required for the first publication",
            "\"first\": true: The property 'registry-authority' is required for the first publication",
        )
    }

    fun testWithdrawal() {
        sushiConfig = config("1.0.0")
        assertProblems(
            """
            {
              "package-id": "ch.fhir.ig.example",
              "version": "1.0.0",
              "path": "http://fhir.ch/ig/example/1.0.0",
              "mode": "withdrawal",
              "sequence": "STU 1",
              "desc": "Withdrawn"
            }
            """,
            // The warning about the missing 'descmd' is on the same text: the platform only shows the error
            "\"mode\": \"withdrawal\": The property 'registry-reason' is required for a withdrawal",
            "\"path\": \"http://fhir.ch/ig/example/1.0.0\": The property 'path' is not allowed for a withdrawal",
            "\"1.0.0\": A 'withdrawal' release should have a label in its version, such as '1.0.0-withdrawal'",
        )
    }

    fun testWithdrawalWithoutDescmd() {
        sushiConfig = config("1.0.0-withdrawal")
        assertProblems(
            """
            {
              "package-id": "ch.fhir.ig.example",
              "version": "1.0.0-withdrawal",
              "mode": "withdrawal",
              "sequence": "STU 1",
              "desc": "Withdrawn",
              "registry-reason": "Replaced"
            }
            """,
            "\"mode\": \"withdrawal\": A withdrawal should explain its reason in 'descmd'",
        )
    }

    fun testFirstPublicationPropertiesAfterIt() {
        assertProblems(
            """
            {
              "package-id": "ch.fhir.ig.example",
              "version": "1.0.0-ballot",
              "path": "http://fhir.ch/ig/example/1.0.0-ballot",
              "mode": "working",
              "status": "ballot",
              "sequence": "STU 1",
              "desc": "Second ballot",
              "first": false,
              "title": "Example IG",
              "ci-build": "https://build.fhir.org/ig/example/example",
              "registry-country": "CH"
            }
            """,
            "\"title\": \"Example IG\": The property 'title' is only allowed for the first publication (\"first\": true)",
            "\"ci-build\": \"https://build.fhir.org/ig/example/example\": " +
                "The property 'ci-build' is only allowed for the first publication (\"first\": true)",
        )
    }

    fun testMovedFromAndPreviouslyPublishedAs() {
        val request = { first: String, extra: String ->
            """
            {
              "package-id": "ch.fhir.ig.example",
              "version": "1.0.0-ballot",
              "path": "http://fhir.ch/ig/example/1.0.0-ballot",
              "mode": "working",
              "status": "ballot",
              "sequence": "STU 1",
              "desc": "Ballot",
              "first": $first,
              $extra
            }
            """
        }
        val moved = "\"movedFrom\": \"http://fhir.ch/ig/old\""
        val replaced = "\"previouslyPublishedAs\": \"http://fhir.ch/ig/old\""
        assertProblems(request("false", moved))
        assertProblems(
            request("false", replaced),
            "$replaced: The property 'previouslyPublishedAs' is only allowed for the first publication of the new IG (\"first\": true)",
        )
        val firstProperties =
            """
            "title": "Example IG", "category": "National Base", "introduction": "An example",
            "ci-build": "https://build.fhir.org/ig/example/example", "registry-description": "An example",
            "registry-country": "CH", "registry-authority": "HL7 Switzerland",
            """.trimIndent()
        assertProblems(
            request("true", "$firstProperties $moved"),
            "$moved: The property 'movedFrom' needs \"first\": false: the IG keeps its history",
        )
        assertProblems(
            request("false", "$moved, $replaced"),
            "$replaced: The property 'previouslyPublishedAs' is only allowed for the first publication of the new IG (\"first\": true)",
            "$moved: The properties 'movedFrom' and 'previouslyPublishedAs' cannot be used together",
            "$replaced: The properties 'movedFrom' and 'previouslyPublishedAs' cannot be used together",
        )
    }

    fun testInvalidValues() {
        myFixture.addFileToProject("changes.md", "It's **new**")
        sushiConfig = config("1.0")
        assertProblems(
            """
            {
              "package-id": "ch.fhir.ig.example",
              "version": "1.0",
              "path": "http://fhir.ch/ig/example/1.0",
              "mode": "working",
              "status": "ballot",
              "sequence": "STU 1",
              "desc": "Ballot",
              "descmd": "It's \"new\"",
              "changes": "https://fhir.ch/ig/example/changes.html"
            }
            """,
            // The warning about the missing label is on the same text: the platform only shows the error
            "\"1.0\": '1.0' is not a valid SemVer version: major.minor.patch, with an optional label, such as 1.0.0 or 1.0.0-ballot",
            "\"It's \\\"new\\\"\": The property 'descmd' cannot contain ' or \"",
            "\"https://fhir.ch/ig/example/changes.html\": The property 'changes' must be a relative URL into the IG, such as 'changes.html'",
        )
        sushiConfig = SUSHI_CONFIG
        assertDescmdProblems("@changes.md", "\"@changes.md\": The file 'changes.md' of 'descmd' cannot contain ' or \"")
        assertDescmdProblems("@missing.md", "\"@missing.md\": The file 'missing.md' does not exist")
    }

    fun testDescmdFileWithoutQuotes() {
        myFixture.addFileToProject("changes.md", "**New**")
        assertDescmdProblems("@changes.md")
    }

    fun testIgMismatch() {
        assertProblems(
            """
            {
              "package-id": "ch.fhir.ig.other",
              "version": "2.0.0-ballot",
              "path": "http://fhir.ch/ig/other/2.0.0-ballot",
              "mode": "working",
              "status": "ballot",
              "sequence": "STU 2",
              "desc": "Ballot"
            }
            """,
            "\"ch.fhir.ig.other\": The package id of the IG is 'ch.fhir.ig.example' (sushi-config.yaml)",
            "\"2.0.0-ballot\": The version of the IG is '1.0.0-ballot' (sushi-config.yaml)",
            "\"http://fhir.ch/ig/other/2.0.0-ballot\": The path must start with the canonical URL of the IG, " +
                "'http://fhir.ch/ig/example' (sushi-config.yaml)",
        )
    }

    fun testPathIsTheCanonical() {
        assertProblems(
            working(path = "http://fhir.ch/ig/example"),
            "\"http://fhir.ch/ig/example\": The path cannot be the canonical URL itself: add the version or the sequence, " +
                "such as 'http://fhir.ch/ig/example/1.0.0'",
        )
    }

    fun testPackageIdFromPackageId() {
        sushiConfig = "id: example\npackageId: ch.fhir.ig.example\ncanonical: http://fhir.ch/ig/example\nversion: 1.0.0-ballot\n"
        assertProblems(working())
    }

    fun testWithoutSushiConfig() {
        // An IG without SUSHI: nothing to compare with
        sushiConfig = null
        assertProblems(working(path = "http://example.org/elsewhere"))
    }

    fun testUnusualPaths() {
        assertProblems(working(path = "http://fhir.ch/ig/example/STU1-ballot", sequence = "STU1"))
        assertProblems(working(path = "http://fhir.ch/ig/example/1.0.0-ballot-snapshot"))
        assertProblems(
            working(path = "http://fhir.ch/ig/example/ballot"),
            "\"http://fhir.ch/ig/example/ballot\": This release is usually published at the canonical URL with the version, or with " +
                "the version or the sequence and a label, such as 'http://fhir.ch/ig/example/1.0.0-ballot' or " +
                "'http://fhir.ch/ig/example/1.0.0-ballot-snapshot'",
        )
        sushiConfig = config("1.0.0")
        assertProblems(
            milestone("http://fhir.ch/ig/example/release"),
            "\"http://fhir.ch/ig/example/release\": A milestone is usually published at the canonical URL with the sequence or the " +
                "version: 'http://fhir.ch/ig/example/STU1' or 'http://fhir.ch/ig/example/1.0.0'",
        )
    }

    fun testSequenceWithSpacesInAWorkingPath() {
        // As in the IG Publisher, the spaces of the sequence are kept for a working release (but removed for a milestone)
        assertProblems(
            working(path = "http://fhir.ch/ig/example/STU1-ballot", sequence = "STU 1"),
            "\"http://fhir.ch/ig/example/STU1-ballot\": This release is usually published at the canonical URL with the version, or " +
                "with the version or the sequence and a label, such as 'http://fhir.ch/ig/example/1.0.0-ballot' or " +
                "'http://fhir.ch/ig/example/1.0.0-ballot-snapshot'",
        )
    }

    fun testVersionLabels() {
        assertProblems(
            milestone("http://fhir.ch/ig/example/1.0.0-ballot", version = "1.0.0-ballot"),
            "\"1.0.0-ballot\": A 'milestone' release should not have a label in its version ('1.0.0-ballot')",
        )
        sushiConfig = config("1.0.0")
        assertProblems(
            working(path = "http://fhir.ch/ig/example/1.0.0").replace("1.0.0-ballot", "1.0.0"),
            "\"1.0.0\": A 'working' release should have a label in its version, such as '1.0.0-ballot'",
        )
    }

    fun testDescmdWithoutDesc() {
        assertProblems(
            working().replace("\"desc\": \"Ballot\"", "\"descmd\": \"**Ballot**\""),
            "\"descmd\": \"**Ballot**\": A short 'desc' is recommended as well as 'descmd'",
        )
    }

    fun testOtherJsonFilesAreNotInspected() {
        myFixture.configureByText("package.json", "{\"name\": \"example\"}")
        assertEmpty(myFixture.doHighlighting(HighlightSeverity.WEAK_WARNING))
    }

    private fun working(
        path: String = "http://fhir.ch/ig/example/1.0.0-ballot",
        sequence: String = "STU 1",
    ): String =
        """
        {
          "package-id": "ch.fhir.ig.example",
          "version": "1.0.0-ballot",
          "path": "$path",
          "mode": "working",
          "status": "ballot",
          "sequence": "$sequence",
          "desc": "Ballot"
        }
        """

    private fun milestone(
        path: String,
        version: String = "1.0.0",
    ): String =
        """
        {
          "package-id": "ch.fhir.ig.example",
          "version": "$version",
          "path": "$path",
          "mode": "milestone",
          "status": "trial-use",
          "sequence": "STU 1",
          "desc": "STU 1"
        }
        """

    private fun assertDescmdProblems(
        descmd: String,
        vararg expected: String,
    ) = assertProblems(working().replace("\"desc\": \"Ballot\"", "\"desc\": \"Ballot\", \"descmd\": \"$descmd\""), *expected)

    /** Checks the problems of [request], next to a `sushi-config.yaml` with [sushiConfig] (none when null). */
    private fun assertProblems(
        request: String,
        vararg expected: String,
    ) {
        val existing = myFixture.tempDirFixture.getFile("sushi-config.yaml")
        val config = sushiConfig
        if (config != null) {
            if (existing == null) myFixture.addFileToProject("sushi-config.yaml", config) else myFixture.saveText(existing, config)
        } else if (existing != null) {
            WriteAction.run<Throwable> { existing.delete(this) }
        }
        myFixture.configureByText(PublicationRequestSpecs.FILENAME, request.trimIndent() + "\n")
        val problems = myFixture.doHighlighting(HighlightSeverity.WEAK_WARNING).map { "${it.text}: ${it.description}" }
        assertSameElements(problems, *expected)
    }

    /** The `sushi-config.yaml` next to the request, or none when null. */
    private var sushiConfig: String? = SUSHI_CONFIG

    private companion object {
        fun config(version: String) = "id: ch.fhir.ig.example\ncanonical: http://fhir.ch/ig/example\nversion: $version\n"

        val SUSHI_CONFIG = config("1.0.0-ballot")
    }
}
