/**
 * ProjectExtensions.kt — Gradle Project 扩展（build-logic）
 *
 * 版本目录（libs.versions.toml）访问器。
 */
package com.hfcypm.reader.buildlogic

import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")
