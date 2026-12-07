// Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.

// This is a generated file. Not intended for manual editing.
package ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.impl;

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.*;
import com.intellij.lang.*;
import com.intellij.psi.*;
import org.jetbrains.annotations.*;

public class FhirPathTypeExprImpl extends FhirPathExprImpl implements FhirPathTypeExpr {

    public FhirPathTypeExprImpl(@NotNull ASTNode node) {
        super(node);
    }

    @Override
    public void accept(@NotNull FhirPathVisitor visitor) {
        visitor.visitTypeExpr(this);
    }

    @Override
    public void accept(@NotNull PsiElementVisitor visitor) {
        if (visitor instanceof FhirPathVisitor) accept((FhirPathVisitor) visitor);
        else super.accept(visitor);
    }

    @Override
    @NotNull
    public FhirPathExpr getExpr() {
        return findNotNullChildByClass(FhirPathExpr.class);
    }

    @Override
    @Nullable
    public FhirPathTypeSpecifier getTypeSpecifier() {
        return findChildByClass(FhirPathTypeSpecifier.class);
    }

}
