/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language.lexer

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.FhirPathLexer
import com.intellij.lexer.FlexAdapter

/** The JFlex lexer wrapped for the IntelliJ Platform. */
class FhirPathLexerAdapter : FlexAdapter(FhirPathLexer(null))
