// Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.

// This is a generated file. Not intended for manual editing.
package ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.impl;

import java.util.List;

import org.jetbrains.annotations.*;
import com.intellij.lang.ASTNode;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiElementVisitor;
import com.intellij.psi.util.PsiTreeUtil;
import static ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathTypes.*;
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.*;

public class FhirPathMembershipExprImpl extends FhirPathExprImpl implements FhirPathMembershipExpr {

    public FhirPathMembershipExprImpl(@NotNull ASTNode node) {
        super(node);
    }

    @Override
    public void accept(@NotNull FhirPathVisitor visitor) {
        visitor.visitMembershipExpr(this);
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

}
