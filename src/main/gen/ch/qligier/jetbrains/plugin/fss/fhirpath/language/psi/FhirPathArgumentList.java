// Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.

// This is a generated file. Not intended for manual editing.
package ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi;

import com.intellij.psi.*;
import org.jetbrains.annotations.*;

import java.util.*;

public interface FhirPathArgumentList extends PsiElement {

    @NotNull
    List<FhirPathExpr> getExprList();

    @NotNull
    List<FhirPathSortArgument> getSortArgumentList();

}
