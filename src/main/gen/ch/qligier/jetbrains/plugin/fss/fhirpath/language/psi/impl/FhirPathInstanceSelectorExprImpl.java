// Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.

// This is a generated file. Not intended for manual editing.
package ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.impl;

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.*;
import com.intellij.lang.*;
import com.intellij.psi.*;
import com.intellij.psi.util.*;
import org.jetbrains.annotations.*;

import java.util.*;

public class FhirPathInstanceSelectorExprImpl extends FhirPathExprImpl implements FhirPathInstanceSelectorExpr {

    public FhirPathInstanceSelectorExprImpl(@NotNull ASTNode node) {
        super(node);
    }

    @Override
    public void accept(@NotNull FhirPathVisitor visitor) {
        visitor.visitInstanceSelectorExpr(this);
    }

    @Override
    public void accept(@NotNull PsiElementVisitor visitor) {
        if (visitor instanceof FhirPathVisitor) accept((FhirPathVisitor) visitor);
        else super.accept(visitor);
    }

    @Override
    @NotNull
    public List<FhirPathElementSelector> getElementSelectorList() {
        return PsiTreeUtil.getChildrenOfTypeAsList(this, FhirPathElementSelector.class);
    }

    @Override
    @Nullable
    public FhirPathTypeSpecifier getTypeSpecifier() {
        return findChildByClass(FhirPathTypeSpecifier.class);
    }

}
