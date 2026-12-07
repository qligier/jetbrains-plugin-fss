/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */
package ch.qligier.jetbrains.plugin.fss.fhirpath

import ch.qligier.jetbrains.plugin.fss.common.FssIcons
import com.intellij.openapi.fileTypes.LanguageFileType
import javax.swing.Icon

/**
 * The FHIRPath file type. FHIRPath is mostly found injected in other languages, the file type gives injected fragments (and
 * `.fhirpath` files) a proper type and icon.
 *
 * @see [Language and File Type](https://plugins.jetbrains.com/docs/intellij/language-and-filetype.html)
 */
class FhirPathFileType private constructor() : LanguageFileType(FhirPathLanguage) {
    companion object {
        @JvmField
        val INSTANCE: FhirPathFileType = FhirPathFileType()
    }

    override fun getName(): String = "FHIRPath"

    override fun getDescription(): String = "FHIRPath expression"

    override fun getDefaultExtension(): String = "fhirpath"

    override fun getIcon(): Icon = FssIcons.FHIR_FLAME
}
