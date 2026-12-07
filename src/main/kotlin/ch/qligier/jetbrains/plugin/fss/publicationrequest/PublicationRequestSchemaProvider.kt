/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.publicationrequest

import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.jetbrains.jsonSchema.extension.JsonSchemaFileProvider
import com.jetbrains.jsonSchema.extension.JsonSchemaProviderFactory
import com.jetbrains.jsonSchema.extension.SchemaType
import com.jetbrains.jsonSchema.impl.JsonSchemaVersion
import org.jetbrains.annotations.Nls

/**
 * Provides a JSON schema for the 'publication-request.json' file: completion, documentation and validation of its properties.
 */
class PublicationRequestSchemaProvider : JsonSchemaFileProvider {
    override fun isAvailable(file: VirtualFile): Boolean = file.name == PublicationRequestSpecs.FILENAME

    override fun getName(): @Nls String = PublicationRequestSpecs.FILENAME

    override fun getSchemaType(): SchemaType = SchemaType.embeddedSchema

    override fun getSchemaVersion(): JsonSchemaVersion = JsonSchemaVersion.SCHEMA_2020_12

    override fun getSchemaFile(): VirtualFile? = JsonSchemaProviderFactory.getResourceFile(javaClass, "/publicationrequest/schema.json")
}

internal class PublicationRequestSchemaProviderFactory :
    JsonSchemaProviderFactory,
    DumbAware {
    override fun getProviders(project: Project): List<JsonSchemaFileProvider> = listOf(PublicationRequestSchemaProvider())
}
