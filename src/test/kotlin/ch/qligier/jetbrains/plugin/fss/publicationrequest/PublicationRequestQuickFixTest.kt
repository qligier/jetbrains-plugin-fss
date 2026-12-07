/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.publicationrequest

import com.intellij.testFramework.fixtures.BasePlatformTestCase

/**
 * Applies the publication-request.json quick fixes, checking both their preview and their result.
 */
class PublicationRequestQuickFixTest : BasePlatformTestCase() {
    override fun setUp() {
        super.setUp()
        myFixture.enableInspections(
            PublicationRequestMissingPropertyInspection(),
            PublicationRequestForbiddenPropertyInspection(),
            PublicationRequestIgMismatchInspection(),
        )
        myFixture.addFileToProject("sushi-config.yaml", "id: ch.fhir.ig.example\ncanonical: http://fhir.ch/ig/example\nversion: 1.0.0\n")
    }

    fun testAddMissingProperty() {
        doTest(
            """
            {
              "package-id": "ch.fhir.ig.example",
              "version": "1.0.0",
              "mode": "<caret>withdrawal",
              "sequence": "STU 1",
              "desc": "Withdrawn"
            }
            """,
            "Add property 'registry-reason'",
            """
            {
              "package-id": "ch.fhir.ig.example",
              "version": "1.0.0",
              "mode": "withdrawal",
              "sequence": "STU 1",
              "desc": "Withdrawn",
              "registry-reason": "<caret>"
            }
            """,
        )
    }

    fun testRemovePropertyInTheMiddle() {
        doTest(
            """
            {
              "package-id": "ch.fhir.ig.example",
              "version": "1.0.0",
              "<caret>path": "http://fhir.ch/ig/example/1.0.0",
              "mode": "withdrawal",
              "sequence": "STU 1",
              "desc": "Withdrawn",
              "registry-reason": "Replaced"
            }
            """,
            "Remove property 'path'",
            """
            {
              "package-id": "ch.fhir.ig.example",
              "version": "1.0.0",
              "mode": "withdrawal",
              "sequence": "STU 1",
              "desc": "Withdrawn",
              "registry-reason": "Replaced"
            }
            """,
        )
    }

    fun testRemoveTheLastProperty() {
        doTest(
            """
            {
              "package-id": "ch.fhir.ig.example",
              "version": "1.0.0",
              "path": "http://fhir.ch/ig/example/1.0.0",
              "mode": "working",
              "status": "release",
              "sequence": "STU 1",
              "desc": "Release",
              "<caret>title": "Example IG"
            }
            """,
            "Remove property 'title'",
            """
            {
              "package-id": "ch.fhir.ig.example",
              "version": "1.0.0",
              "path": "http://fhir.ch/ig/example/1.0.0",
              "mode": "working",
              "status": "release",
              "sequence": "STU 1",
              "desc": "Release"
            }
            """,
        )
    }

    fun testReplaceWithTheValueOfSushiConfig() {
        doTest(
            """
            {
              "package-id": "ch.fhir.ig.<caret>other",
              "version": "1.0.0",
              "path": "http://fhir.ch/ig/example/1.0.0",
              "mode": "working",
              "status": "release",
              "sequence": "STU 1",
              "desc": "Release"
            }
            """,
            "Replace with 'ch.fhir.ig.example'",
            """
            {
              "package-id": "ch.fhir.ig.example",
              "version": "1.0.0",
              "path": "http://fhir.ch/ig/example/1.0.0",
              "mode": "working",
              "status": "release",
              "sequence": "STU 1",
              "desc": "Release"
            }
            """,
        )
    }

    private fun doTest(
        before: String,
        fixName: String,
        after: String,
    ) {
        myFixture.configureByText(PublicationRequestSpecs.FILENAME, before.trimIndent() + "\n")
        val fix = myFixture.findSingleIntention(fixName)
        myFixture.checkPreviewAndLaunchAction(fix)
        myFixture.checkResult(after.trimIndent() + "\n")
    }
}
