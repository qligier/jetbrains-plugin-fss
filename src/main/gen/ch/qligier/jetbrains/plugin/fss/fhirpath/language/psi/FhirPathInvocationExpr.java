// Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.

// This is a generated file. Not intended for manual editing.
package ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi;

import org.jetbrains.annotations.*;

public interface FhirPathInvocationExpr extends FhirPathExpr, FhirPathInvocation {

    @Nullable
    FhirPathArgumentList getArgumentList();

    @Nullable
    FhirPathExpr getExpr();

}
