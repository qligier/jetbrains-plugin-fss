/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.publicationrequest

import junit.framework.TestCase

class IgIdentityTest : TestCase() {
    fun testPlainValues() {
        val ig = IgIdentity.parse("id: ch.fhir.ig.example\ncanonical: http://fhir.ch/ig/example\nversion: 1.0.0\n")
        assertEquals(IgIdentity("ch.fhir.ig.example", "1.0.0", "http://fhir.ch/ig/example"), ig)
    }

    fun testPackageIdWinsOverId() {
        val ig = IgIdentity.parse("id: example\npackageId: ch.fhir.ig.example\n")
        assertEquals("ch.fhir.ig.example", ig.packageId)
    }

    fun testQuotesAndComments() {
        val ig =
            IgIdentity.parse(
                """
                id: "ch.fhir.ig.example" # the id
                canonical: 'http://fhir.ch/ig/it''s'
                version: 1.0.0-ballot   # a comment
                """.trimIndent(),
            )
        assertEquals(IgIdentity("ch.fhir.ig.example", "1.0.0-ballot", "http://fhir.ch/ig/it's"), ig)
    }

    fun testOnlyTopLevelScalars() {
        val values =
            IgIdentity.topLevelScalars(
                """
                description: |
                  version: 9.9.9
                dependencies:
                  hl7.fhir.uv.extensions:
                    version: 5.2.0
                jurisdiction: urn:iso:std:iso:3166#CH "Switzerland"
                version: 1.0.0
                version: 2.0.0
                status:
                """.trimIndent(),
            )
        assertEquals(mapOf("jurisdiction" to "urn:iso:std:iso:3166#CH \"Switzerland\"", "version" to "1.0.0"), values)
    }

    fun testUnterminatedQuotes() {
        assertEquals(IgIdentity(null, null, null), IgIdentity.parse("id: \"example\nversion: 'abc\n"))
    }
}
