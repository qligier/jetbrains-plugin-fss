/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.publicationrequest

import ch.qligier.jetbrains.plugin.fss.publicationrequest.PublicationRequestSpecs.FIRST_PUBLICATION_ONLY
import ch.qligier.jetbrains.plugin.fss.publicationrequest.PublicationRequestSpecs.FIRST_PUBLICATION_REGISTRY
import ch.qligier.jetbrains.plugin.fss.publicationrequest.PublicationRequestSpecs.MODE_MILESTONE
import ch.qligier.jetbrains.plugin.fss.publicationrequest.PublicationRequestSpecs.MODE_TECHNICAL_CORRECTION
import ch.qligier.jetbrains.plugin.fss.publicationrequest.PublicationRequestSpecs.MODE_WITHDRAWAL
import ch.qligier.jetbrains.plugin.fss.publicationrequest.PublicationRequestSpecs.MODE_WORKING
import ch.qligier.jetbrains.plugin.fss.publicationrequest.PublicationRequestSpecs.joinUrl
import ch.qligier.jetbrains.plugin.fss.sushiconfig.SushiConfigSpecs
import com.intellij.codeInspection.InspectionManager
import com.intellij.codeInspection.LocalInspectionTool
import com.intellij.codeInspection.ProblemDescriptor
import com.intellij.codeInspection.ProblemsHolder
import com.intellij.json.psi.JsonFile
import com.intellij.json.psi.JsonObject
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.project.DumbAware
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile

/**
 * Base class of the 'publication-request.json' inspections. They check what the IG Publisher checks (`PublicationChecker`) without
 * the publication history of the IG, which the IG Publisher downloads: whether a version is already published, or whether this is
 * really the first publication, are left to it. Their severity is configured in plugin_with_json.xml and can be changed by the user.
 *
 * @see [Code Inspections](https://plugins.jetbrains.com/docs/intellij/code-inspections.html)
 */
internal abstract class PublicationRequestInspectionBase :
    LocalInspectionTool(),
    DumbAware {
    final override fun checkFile(
        file: PsiFile,
        manager: InspectionManager,
        isOnTheFly: Boolean,
    ): Array<ProblemDescriptor>? {
        if (file !is JsonFile || file.name != PublicationRequestSpecs.FILENAME) return null
        val json = file.topLevelValue as? JsonObject ?: return null
        val holder = ProblemsHolder(manager, file, isOnTheFly)
        check(PublicationRequest(json), file, holder)
        return holder.resultsArray
    }

    protected abstract fun check(
        request: PublicationRequest,
        file: PsiFile,
        holder: ProblemsHolder,
    )
}

/**
 * Reports a property that the request needs in its situation: `path` and `status` (except for a withdrawal), a description (`desc`
 * or `descmd`), `registry-reason` for a withdrawal, and the properties of a first publication. The properties that are always
 * required are in the schema.
 */
internal class PublicationRequestMissingPropertyInspection : PublicationRequestInspectionBase() {
    override fun check(
        request: PublicationRequest,
        file: PsiFile,
        holder: ProblemsHolder,
    ) {
        if (!request.isWithdrawal) {
            for (name in listOf("path", "status")) {
                if (!request.has(name)) {
                    register(request, holder, request.anchor, name, "The property '$name' is required, except for a withdrawal")
                }
            }
        }
        if (!request.has("desc") && !request.has("descmd")) {
            register(request, holder, request.anchor, "desc", "A description of the release is required: 'desc', 'descmd' or both")
        }
        if (request.isWithdrawal && !request.has("registry-reason")) {
            val anchor = request.property("mode") ?: request.anchor
            register(request, holder, anchor, "registry-reason", "The property 'registry-reason' is required for a withdrawal")
        }
        if (request.isFirst) {
            val anchor = request.property("first") ?: request.anchor
            for (name in FIRST_PUBLICATION_ONLY + FIRST_PUBLICATION_REGISTRY) {
                if (!request.has(name)) {
                    register(request, holder, anchor, name, "The property '$name' is required for the first publication")
                }
            }
        }
    }

    private fun register(
        request: PublicationRequest,
        holder: ProblemsHolder,
        anchor: PsiElement,
        name: String,
        message: String,
    ) {
        holder.registerProblem(anchor, message, AddJsonPropertyQuickFix(request.json, name).toQuickFix())
    }
}

/**
 * Reports a property that is not allowed in the request's situation: `path` for a withdrawal, the properties of a first publication
 * after it, `movedFrom` and `previouslyPublishedAs` out of place. `date` and `canonical`, which are never allowed, are reported by the
 * schema, which does not know them.
 */
internal class PublicationRequestForbiddenPropertyInspection : PublicationRequestInspectionBase() {
    override fun check(
        request: PublicationRequest,
        file: PsiFile,
        holder: ProblemsHolder,
    ) {
        if (request.isWithdrawal) {
            register(request, holder, "path", "The property 'path' is not allowed for a withdrawal")
        }
        if (!request.isFirst) {
            for (name in FIRST_PUBLICATION_ONLY) {
                register(request, holder, name, "The property '$name' is only allowed for the first publication (\"first\": true)")
            }
            register(
                request,
                holder,
                "previouslyPublishedAs",
                "The property 'previouslyPublishedAs' is only allowed for the first publication of the new IG (\"first\": true)",
            )
        } else {
            register(request, holder, "movedFrom", "The property 'movedFrom' needs \"first\": false: the IG keeps its history")
        }
        if (request.has("movedFrom") && request.has("previouslyPublishedAs")) {
            val message = "The properties 'movedFrom' and 'previouslyPublishedAs' cannot be used together"
            register(request, holder, "movedFrom", message)
            register(request, holder, "previouslyPublishedAs", message)
        }
    }

    private fun register(
        request: PublicationRequest,
        holder: ProblemsHolder,
        name: String,
        message: String,
    ) {
        val property = request.property(name) ?: return
        holder.registerProblem(property, message, RemoveJsonPropertyQuickFix(property).toQuickFix())
    }
}

/** Reports a value that the IG Publisher rejects: a version that is not SemVer, an absolute `changes` URL, quotes in `descmd`. */
internal class PublicationRequestInvalidValueInspection : PublicationRequestInspectionBase() {
    override fun check(
        request: PublicationRequest,
        file: PsiFile,
        holder: ProblemsHolder,
    ) {
        request.string("version")?.let { version ->
            if (!PublicationRequestSpecs.SEMVER.matches(version)) {
                holder.registerProblem(
                    request.property("version")!!.value!!,
                    "'$version' is not a valid SemVer version: major.minor.patch, with an optional label, such as 1.0.0 or 1.0.0-ballot",
                )
            }
        }
        request.string("changes")?.let { changes ->
            if (PublicationRequestSpecs.ABSOLUTE_URL.containsMatchIn(changes)) {
                holder.registerProblem(
                    request.property("changes")!!.value!!,
                    "The property 'changes' must be a relative URL into the IG, such as 'changes.html'",
                )
            }
        }
        request.string("descmd")?.let { descmd -> checkDescmd(request, descmd, file, holder) }
    }

    private fun checkDescmd(
        request: PublicationRequest,
        descmd: String,
        file: PsiFile,
        holder: ProblemsHolder,
    ) {
        val value = request.property("descmd")!!.value!!
        if (!descmd.startsWith("@")) {
            if (hasQuotes(descmd)) holder.registerProblem(value, "The property 'descmd' cannot contain ' or \"")
            return
        }
        // `@file.md`: the markdown is in a file next to publication-request.json
        val name = descmd.substring(1)
        val markdown = file.originalFile.virtualFile?.parent?.findFileByRelativePath(name)
        if (markdown == null) {
            holder.registerProblem(value, "The file '$name' does not exist")
            return
        }
        val text = FileDocumentManager.getInstance().getDocument(markdown)?.text ?: return
        if (hasQuotes(text)) holder.registerProblem(value, "The file '$name' of 'descmd' cannot contain ' or \"")
    }

    private fun hasQuotes(text: String): Boolean = text.contains('\'') || text.contains('"')
}

/**
 * Reports a request that is not for the IG next to it, as declared in its `sushi-config.yaml`: another package id or version, or
 * a path outside the IG's canonical URL. Without a `sushi-config.yaml` (an IG without SUSHI), nothing is reported.
 */
internal class PublicationRequestIgMismatchInspection : PublicationRequestInspectionBase() {
    override fun check(
        request: PublicationRequest,
        file: PsiFile,
        holder: ProblemsHolder,
    ) {
        val ig = IgIdentity.of(file) ?: return
        val config = SushiConfigSpecs.FILENAME
        checkSame(request, holder, "package-id", ig.packageId, "The package id of the IG is '%s' ($config)")
        checkSame(request, holder, "version", ig.version, "The version of the IG is '%s' ($config)")

        val canonical = ig.canonical ?: return
        if (request.isWithdrawal) return
        val path = request.string("path") ?: return
        val pathValue = request.property("path")!!.value!!
        when {
            !path.startsWith(canonical) -> {
                holder.registerProblem(pathValue, "The path must start with the canonical URL of the IG, '$canonical' ($config)")
            }

            path == canonical -> {
                holder.registerProblem(
                    pathValue,
                    "The path cannot be the canonical URL itself: add the version or the sequence, such as '${joinUrl(canonical, "1.0.0")}'",
                )
            }
        }
    }

    private fun checkSame(
        request: PublicationRequest,
        holder: ProblemsHolder,
        name: String,
        expected: String?,
        message: String,
    ) {
        if (expected == null) return
        val actual = request.string(name) ?: return
        if (actual == expected) return
        val property = request.property(name)!!
        holder.registerProblem(
            property.value!!,
            message.format(expected),
            ReplaceJsonStringValueQuickFix(property, expected).toQuickFix(),
        )
    }
}

/**
 * Reports what the IG Publisher warns about: a version label that does not fit the mode, a path that does not follow the usual
 * pattern, and a description that is only in one form.
 */
internal class PublicationRequestConventionInspection : PublicationRequestInspectionBase() {
    override fun check(
        request: PublicationRequest,
        file: PsiFile,
        holder: ProblemsHolder,
    ) {
        checkVersionLabel(request, holder)
        checkDescriptions(request, holder)
        val canonical = IgIdentity.of(file)?.canonical ?: return
        checkPath(request, canonical, holder)
    }

    /** A milestone or a technical correction is a final release, without a label; a working release has one (`-ballot`). */
    private fun checkVersionLabel(
        request: PublicationRequest,
        holder: ProblemsHolder,
    ) {
        val version = request.string("version") ?: return
        val value = request.property("version")!!.value!!
        val hasLabel = version.contains('-')
        when (val mode = request.mode) {
            MODE_MILESTONE, MODE_TECHNICAL_CORRECTION -> {
                if (hasLabel) holder.registerProblem(value, "A '$mode' release should not have a label in its version ('$version')")
            }

            MODE_WORKING, MODE_WITHDRAWAL -> {
                if (!hasLabel) {
                    val example = if (mode == MODE_WITHDRAWAL) "$version-withdrawal" else "$version-ballot"
                    holder.registerProblem(value, "A '$mode' release should have a label in its version, such as '$example'")
                }
            }
        }
    }

    private fun checkDescriptions(
        request: PublicationRequest,
        holder: ProblemsHolder,
    ) {
        val descmd = request.property("descmd")
        if (descmd != null && !request.has("desc")) {
            holder.registerProblem(
                descmd,
                "A short 'desc' is recommended as well as 'descmd'",
                AddJsonPropertyQuickFix(request.json, "desc").toQuickFix(),
            )
        }
        if (request.isWithdrawal && descmd == null) {
            holder.registerProblem(
                request.property("mode")!!,
                "A withdrawal should explain its reason in 'descmd'",
                AddJsonPropertyQuickFix(request.json, "descmd").toQuickFix(),
            )
        }
    }

    /** The IG Publisher's rules for the path, which it reports as warnings. A path outside the canonical is an error elsewhere. */
    private fun checkPath(
        request: PublicationRequest,
        canonical: String,
        holder: ProblemsHolder,
    ) {
        if (request.isWithdrawal) return
        val path = request.string("path") ?: return
        if (!path.startsWith(canonical) || path == canonical) return
        val version = request.string("version") ?: return
        val sequence = request.string("sequence")
        val value = request.property("path")!!.value!!
        if (request.mode == MODE_MILESTONE) {
            val bySequence = sequence?.let { joinUrl(canonical, it.replace(" ", "")) }
            val byVersion = joinUrl(canonical, version)
            if (path != bySequence && path != byVersion) {
                val usual = listOfNotNull(bySequence, byVersion).joinToString("' or '")
                holder.registerProblem(value, "A milestone is usually published at the canonical URL with the sequence or the version: '$usual'")
            }
        } else {
            val byVersion = joinUrl(canonical, version)
            // As in the IG Publisher, the sequence is used as is here, spaces included
            val bySequence = sequence?.let { joinUrl(canonical, it) }
            val usual =
                path == byVersion ||
                    path.startsWith("$byVersion-") ||
                    (bySequence != null && path.startsWith("$bySequence-"))
            if (!usual) {
                holder.registerProblem(
                    value,
                    "This release is usually published at the canonical URL with the version, or with the version or the sequence and a " +
                        "label, such as '$byVersion' or '$byVersion-snapshot'",
                )
            }
        }
    }
}
