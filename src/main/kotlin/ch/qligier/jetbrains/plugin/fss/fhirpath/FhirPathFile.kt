/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */
package ch.qligier.jetbrains.plugin.fss.fhirpath

import com.intellij.extapi.psi.PsiFileBase
import com.intellij.openapi.fileTypes.FileType
import com.intellij.psi.FileViewProvider

/**
 * A FHIRPath file: a `.fhirpath` file, or a FHIRPath expression injected in another language (e.g. FSH invariant expressions).
 */
class FhirPathFile(
    viewProvider: FileViewProvider,
) : PsiFileBase(viewProvider, FhirPathLanguage) {
    override fun getFileType(): FileType = FhirPathFileType.INSTANCE

    override fun toString(): String = "FHIRPath File"
}
