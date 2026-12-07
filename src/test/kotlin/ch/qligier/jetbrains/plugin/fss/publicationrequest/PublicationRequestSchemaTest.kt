/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.publicationrequest

import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.openapi.application.PathManager
import com.intellij.openapi.vfs.newvfs.impl.VfsRootAccess
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import com.jetbrains.jsonSchema.impl.inspections.JsonSchemaComplianceInspection

/**
 * The JSON schema of publication-request.json: validation by the platform's schema inspection, and completion.
 */
class PublicationRequestSchemaTest : BasePlatformTestCase() {
    override fun setUp() {
        super.setUp()
        myFixture.enableInspections(JsonSchemaComplianceInspection())
        // Allow access to the JAR file itself, for the embedded JSON schema resource
        PathManager.getJarPathForClass(PublicationRequestSchemaProvider::class.java)?.let { jarOrClassesPath ->
            VfsRootAccess.allowRootAccess(testRootDisposable, jarOrClassesPath)
        }
    }

    fun testValidRequest() {
        assertEmpty(
            problems(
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
                  "changes": "changes.html",
                  "first": true,
                  "title": "Example IG",
                  "category": "National Base",
                  "introduction": "An example",
                  "ci-build": "https://build.fhir.org/ig/example/example",
                  "registry-description": "An example",
                  "registry-country": "ch",
                  "registry-authority": "HL7 Switzerland",
                  "related": { "other": "1.0.0" },
                  "allow-current-dependencies": false,
                  "publish-pattern": "current-only"
                }
                """,
            ),
        )
    }

    fun testInvalidRequest() {
        val problems =
            problems(
                """
                {
                  "package-id": "ch.fhir.ig.example",
                  "version": "1.0.0",
                  "mode": "draft",
                  "status": "final",
                  "first": "yes",
                  "registry-country": "CHE",
                  "date": "2026-01-01",
                  "canonical": "http://fhir.ch/ig/example"
                }
                """,
            )
        assertHas(problems, "\"draft\"")
        assertHas(problems, "\"final\"")
        assertHas(problems, "\"yes\"")
        assertHas(problems, "\"CHE\"")
        assertHas(problems, "\"date\"")
        assertHas(problems, "\"canonical\"")
        assertTrue("The missing 'sequence' is not reported: $problems", problems.any { it.contains("sequence") })
    }

    fun testCompletionOfTheMode() {
        myFixture.configureByText(PublicationRequestSpecs.FILENAME, "{\n  \"mode\": \"<caret>\"\n}\n")
        myFixture.completeBasic()
        val variants = myFixture.lookupElementStrings.orEmpty().map { it.trim('"') }
        assertContainsElements(variants, "working", "milestone", "technical-correction", "withdrawal")
    }

    fun testCompletionOfTheProperties() {
        myFixture.configureByText(PublicationRequestSpecs.FILENAME, "{\n  \"<caret>\"\n}\n")
        myFixture.completeBasic()
        val variants = myFixture.lookupElementStrings.orEmpty().map { it.trim('"') }
        assertContainsElements(variants, "package-id", "registry-reason", "previouslyPublishedAs")
    }

    fun testOtherJsonFilesHaveNoSchema() {
        myFixture.configureByText("other.json", "{\n  \"mode\": \"draft\"\n}\n")
        assertEmpty(myFixture.doHighlighting(HighlightSeverity.WEAK_WARNING))
    }

    /** The problems, as `<highlighted text>: <message>`. */
    private fun problems(request: String): List<String> {
        myFixture.configureByText(PublicationRequestSpecs.FILENAME, request.trimIndent() + "\n")
        return myFixture.doHighlighting(HighlightSeverity.WEAK_WARNING).map { "${it.text}: ${it.description}" }
    }

    private fun assertHas(
        problems: List<String>,
        text: String,
    ) {
        assertTrue("No problem on $text: $problems", problems.any { it.startsWith(text) })
    }
}
