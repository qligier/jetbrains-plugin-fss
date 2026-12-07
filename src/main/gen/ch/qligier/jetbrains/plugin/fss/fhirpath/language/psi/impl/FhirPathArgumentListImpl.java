// Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.

// This is a generated file. Not intended for manual editing.
package ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.impl;

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.*;
import com.intellij.extapi.psi.*;
import com.intellij.lang.*;
import com.intellij.psi.*;
import com.intellij.psi.util.*;
import org.jetbrains.annotations.*;

import java.util.*;

public class FhirPathArgumentListImpl extends ASTWrapperPsiElement implements FhirPathArgumentList {

    public FhirPathArgumentListImpl(@NotNull ASTNode node) {
        super(node);
    }

    public void accept(@NotNull FhirPathVisitor visitor) {
        visitor.visitArgumentList(this);
    }

    @Override
    public void accept(@NotNull PsiElementVisitor visitor) {
        if (visitor instanceof FhirPathVisitor) accept((FhirPathVisitor) visitor);
        else super.accept(visitor);
    }

    @Override
    @NotNull
    public List<FhirPathExpr> getExprList() {
        return PsiTreeUtil.getChildrenOfTypeAsList(this, FhirPathExpr.class);
    }

    @Override
    @NotNull
    public List<FhirPathSortArgument> getSortArgumentList() {
        return PsiTreeUtil.getChildrenOfTypeAsList(this, FhirPathSortArgument.class);
    }

}
