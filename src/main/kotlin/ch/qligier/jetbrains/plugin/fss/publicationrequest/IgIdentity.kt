/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.publicationrequest

import ch.qligier.jetbrains.plugin.fss.sushiconfig.SushiConfigSpecs
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.psi.PsiFile

/**
 * The identity of the IG that a publication request is for, read from the `sushi-config.yaml` next to it, as the IG Publisher
 * reads it from the built package: SUSHI's package id is `packageId`, or `id` when there is none.
 *
 * The file is read as text, not as YAML PSI, so that this works without the YAML plugin (the JSON and YAML plugins are separate
 * optional dependencies). Only top-level plain or quoted scalars are read, which is how SUSHI configurations write these keys.
 */
internal data class IgIdentity(
    val packageId: String?,
    val version: String?,
    val canonical: String?,
) {
    companion object {
        /** The identity of the IG of [publicationRequest], or null when there is no `sushi-config.yaml` next to it. */
        fun of(publicationRequest: PsiFile): IgIdentity? {
            val directory = publicationRequest.originalFile.virtualFile?.parent ?: return null
            val config = directory.findChild(SushiConfigSpecs.FILENAME) ?: return null
            // The document, so that unsaved changes count
            val text = FileDocumentManager.getInstance().getDocument(config)?.text ?: return null
            return parse(text)
        }

        fun parse(sushiConfig: String): IgIdentity {
            val values = topLevelScalars(sushiConfig)
            return IgIdentity(values["packageId"] ?: values["id"], values["version"], values["canonical"])
        }

        private val TOP_LEVEL_KEY = Regex("""^([A-Za-z][\w-]*)[ \t]*:(?:[ \t]+(.*))?$""")
        private val COMMENT = Regex("""[ \t]+#.*$""")

        /** The top-level `key: value` pairs whose value is a scalar on the same line. The first one wins, as in SUSHI. */
        fun topLevelScalars(yaml: String): Map<String, String> {
            val values = LinkedHashMap<String, String>()
            for (line in yaml.lineSequence()) {
                val match = TOP_LEVEL_KEY.matchEntire(line.trimEnd()) ?: continue
                val value = scalar(match.groupValues[2]) ?: continue
                values.putIfAbsent(match.groupValues[1], value)
            }
            return values
        }

        private fun scalar(raw: String): String? {
            val text = raw.trim()
            if (text.isEmpty()) return null
            return when (text.first()) {
                '"' -> doubleQuoted(text)
                '\'' -> singleQuoted(text)
                // Block scalars, flow collections, anchors, aliases and tags
                '|', '>', '[', '{', '&', '*', '!', '#' -> null
                else -> text.replace(COMMENT, "").ifEmpty { null }
            }
        }

        private fun doubleQuoted(text: String): String? {
            val value = StringBuilder()
            var i = 1
            while (i < text.length) {
                when (val c = text[i]) {
                    '"' -> return value.toString()
                    '\\' -> {
                        if (i + 1 >= text.length) return null
                        value.append(text[i + 1])
                        i++
                    }
                    else -> value.append(c)
                }
                i++
            }
            return null
        }

        private fun singleQuoted(text: String): String? {
            val value = StringBuilder()
            var i = 1
            while (i < text.length) {
                if (text[i] == '\'') {
                    if (i + 1 < text.length && text[i + 1] == '\'') {
                        value.append('\'')
                        i += 2
                        continue
                    }
                    return value.toString()
                }
                value.append(text[i])
                i++
            }
            return null
        }
    }
}
