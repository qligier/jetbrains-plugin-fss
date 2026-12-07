// Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.

// This is a generated file. Not intended for manual editing.
package ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi;

import com.intellij.psi.*;
import org.jetbrains.annotations.*;

public class FhirPathVisitor extends PsiElementVisitor {

    public void visitAdditiveExpr(@NotNull FhirPathAdditiveExpr o) {
        visitExpr(o);
    }

    public void visitAndExpr(@NotNull FhirPathAndExpr o) {
        visitExpr(o);
    }

    public void visitArgumentList(@NotNull FhirPathArgumentList o) {
        visitPsiElement(o);
    }

    public void visitElementSelector(@NotNull FhirPathElementSelector o) {
        visitSelectorElement(o);
    }

    public void visitEnvVariableExpr(@NotNull FhirPathEnvVariableExpr o) {
        visitExpr(o);
        // visitConstant(o);
    }

    public void visitEqualityExpr(@NotNull FhirPathEqualityExpr o) {
        visitExpr(o);
    }

    public void visitExpr(@NotNull FhirPathExpr o) {
        visitPsiElement(o);
    }

    public void visitImpliesExpr(@NotNull FhirPathImpliesExpr o) {
        visitExpr(o);
    }

    public void visitIndexExpr(@NotNull FhirPathIndexExpr o) {
        visitExpr(o);
    }

    public void visitInequalityExpr(@NotNull FhirPathInequalityExpr o) {
        visitExpr(o);
    }

    public void visitInstanceSelectorExpr(@NotNull FhirPathInstanceSelectorExpr o) {
        visitExpr(o);
    }

    public void visitInvocationExpr(@NotNull FhirPathInvocationExpr o) {
        visitExpr(o);
        // visitInvocation(o);
    }

    public void visitLiteralExpr(@NotNull FhirPathLiteralExpr o) {
        visitExpr(o);
        // visitLiteral(o);
    }

    public void visitMembershipExpr(@NotNull FhirPathMembershipExpr o) {
        visitExpr(o);
    }

    public void visitMultiplicativeExpr(@NotNull FhirPathMultiplicativeExpr o) {
        visitExpr(o);
    }

    public void visitOrExpr(@NotNull FhirPathOrExpr o) {
        visitExpr(o);
    }

    public void visitParenExpr(@NotNull FhirPathParenExpr o) {
        visitExpr(o);
    }

    public void visitPolarityExpr(@NotNull FhirPathPolarityExpr o) {
        visitExpr(o);
    }

    public void visitQuantityExpr(@NotNull FhirPathQuantityExpr o) {
        visitExpr(o);
        // visitLiteral(o);
    }

    public void visitSortArgument(@NotNull FhirPathSortArgument o) {
        visitSortKey(o);
    }

    public void visitTypeExpr(@NotNull FhirPathTypeExpr o) {
        visitExpr(o);
    }

    public void visitTypeSpecifier(@NotNull FhirPathTypeSpecifier o) {
        visitTypeName(o);
    }

    public void visitUnionExpr(@NotNull FhirPathUnionExpr o) {
        visitExpr(o);
    }

    public void visitSelectorElement(@NotNull FhirPathSelectorElement o) {
        visitPsiElement(o);
    }

    public void visitSortKey(@NotNull FhirPathSortKey o) {
        visitPsiElement(o);
    }

    public void visitTypeName(@NotNull FhirPathTypeName o) {
        visitPsiElement(o);
    }

    public void visitPsiElement(@NotNull PsiElement o) {
        visitElement(o);
    }

}
