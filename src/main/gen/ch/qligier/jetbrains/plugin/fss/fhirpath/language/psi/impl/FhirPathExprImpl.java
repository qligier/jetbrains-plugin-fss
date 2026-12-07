// Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.

// This is a generated file. Not intended for manual editing.
package ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.impl;

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.*;
import com.intellij.extapi.psi.*;
import com.intellij.lang.*;
import com.intellij.psi.*;
import org.jetbrains.annotations.*;

public abstract class FhirPathExprImpl extends ASTWrapperPsiElement implements FhirPathExpr {

    public FhirPathExprImpl(@NotNull ASTNode node) {
        super(node);
    }

    public void accept(@NotNull FhirPathVisitor visitor) {
        visitor.visitExpr(this);
    }

    @Override
    public void accept(@NotNull PsiElementVisitor visitor) {
        if (visitor instanceof FhirPathVisitor) accept((FhirPathVisitor) visitor);
        else super.accept(visitor);
    }

}
