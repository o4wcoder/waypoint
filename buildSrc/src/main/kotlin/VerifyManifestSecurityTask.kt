import javax.xml.parsers.DocumentBuilderFactory
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.w3c.dom.Element

/**
 * Fails the build when the merged manifest requests a forbidden permission or exports a
 * component that isn't on the allowlist. Waypoint is local-only, so a dependency that
 * quietly adds network access or an exported entry point must be caught here.
 */
@CacheableTask
abstract class VerifyManifestSecurityTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val mergedManifest: RegularFileProperty

    @get:Input
    abstract val forbiddenPermissions: SetProperty<String>

    @get:Input
    abstract val allowedExportedComponents: SetProperty<String>

    @get:OutputFile
    abstract val verificationReport: RegularFileProperty

    @TaskAction
    fun verify() {
        val manifest = DocumentBuilderFactory.newInstance()
            .apply { isNamespaceAware = true }
            .newDocumentBuilder()
            .parse(mergedManifest.get().asFile)
            .documentElement

        val requestedPermissions = manifest.childElements("uses-permission", "uses-permission-sdk-23")
            .map { it.androidAttribute("name") }
        val forbiddenRequested = requestedPermissions.filter { it in forbiddenPermissions.get() }

        val exportedComponents = manifest.childElements("application")
            .flatMap { it.childElements(*COMPONENT_TAGS) }
            .filter { it.androidAttribute("exported") == "true" }
            .map { it.androidAttribute("name") }
        val unexpectedExported = exportedComponents.filterNot { it in allowedExportedComponents.get() }

        val problems = forbiddenRequested.map { "Forbidden permission requested: $it" } +
            unexpectedExported.map { "Exported component not on the allowlist: $it" }
        if (problems.isNotEmpty()) {
            throw GradleException(
                problems.joinToString(
                    separator = "\n",
                    prefix = "Manifest security check failed for ${mergedManifest.get().asFile}:\n",
                    postfix = "\nSee the Security section in CLAUDE.md before adding a permission or allowlist entry.",
                ),
            )
        }

        verificationReport.get().asFile.writeText(
            "Permissions: ${requestedPermissions.sorted()}\nExported: ${exportedComponents.sorted()}\n",
        )
    }

    private fun Element.childElements(vararg tagNames: String): List<Element> {
        val nodes = childNodes
        return (0 until nodes.length)
            .map { nodes.item(it) }
            .filterIsInstance<Element>()
            .filter { it.tagName in tagNames }
    }

    private fun Element.androidAttribute(name: String): String = getAttributeNS(ANDROID_NAMESPACE, name)

    private companion object {
        const val ANDROID_NAMESPACE = "http://schemas.android.com/apk/res/android"
        val COMPONENT_TAGS = arrayOf("activity", "activity-alias", "service", "receiver", "provider")
    }
}
