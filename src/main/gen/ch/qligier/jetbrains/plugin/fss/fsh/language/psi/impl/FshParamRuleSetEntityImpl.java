// This is a generated file. Not intended for manual editing.
package ch.qligier.jetbrains.plugin.fss.fsh.language.psi.impl;

import java.util.List;
import org.jetbrains.annotations.*;
import com.intellij.lang.ASTNode;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiElementVisitor;
import com.intellij.psi.util.PsiTreeUtil;
import static ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshTypes.*;
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.*;
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.stubs.FshEntityStub;
import com.intellij.psi.stubs.IStubElementType;

public class FshParamRuleSetEntityImpl extends FshEntityImpl implements FshParamRuleSetEntity {

  public FshParamRuleSetEntityImpl(@NotNull ASTNode node) {
    super(node);
  }

  public FshParamRuleSetEntityImpl(@NotNull FshEntityStub stub, @NotNull IStubElementType<?, ?> type) {
    super(stub, type);
  }

  @Override
  public void accept(@NotNull FshVisitor visitor) {
    visitor.visitParamRuleSetEntity(this);
  }

  @Override
  public void accept(@NotNull PsiElementVisitor visitor) {
    if (visitor instanceof FshVisitor) accept((FshVisitor)visitor);
    else super.accept(visitor);
  }

  @Override
  @NotNull
  public FshEntityName getEntityName() {
    return notNullChild(PsiTreeUtil.getChildOfType(this, FshEntityName.class));
  }

  @Override
  @NotNull
  public List<FshMetadata> getMetadataList() {
    return PsiTreeUtil.getChildrenOfTypeAsList(this, FshMetadata.class);
  }

  @Override
  @NotNull
  public FshParameterList getParameterList() {
    return notNullChild(PsiTreeUtil.getChildOfType(this, FshParameterList.class));
  }

  @Override
  @NotNull
  public List<FshRawRule> getRawRuleList() {
    return PsiTreeUtil.getChildrenOfTypeAsList(this, FshRawRule.class);
  }

  @Override
  @NotNull
  public List<FshRule> getRuleList() {
    return PsiTreeUtil.getChildrenOfTypeAsList(this, FshRule.class);
  }

}
