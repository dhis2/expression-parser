import dev.petuska.npm.publish.extension.domain.NpmAccess
import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsSetupTask

plugins {
    id("dev.petuska.npm.publish")
}

project.afterEvaluate {
    npmPublish {
        // npm-publish (<= 3.5.3) derives nodeHome from NodeJsSetupTask.destination, which was removed in
        // Kotlin 2.4. Setting it explicitly from the replacement API prevents the plugin from calling it.
        nodeHome.set(
            layout.dir(
                tasks.named<NodeJsSetupTask>("kotlinNodeJsSetup")
                    .flatMap { it.destinationProvider }
                    .map { it.asFile }
            )
        )
        access.set(NpmAccess.PUBLIC)
        packages {
            named("js") {
                scope.set("dhis2")
                readme.set(File("./README.md"))
                packageJson {
                    "module" by "${project.name}.mjs"
                    "main" by "${project.name}.js"
                    "exports" by {
                        "." by {
                            "import" by "./${project.name}.mjs"
                            "require" by "./${project.name}.js"
                        }
                    }
                    "author" by "${Props.AUTHOR_NAME} <${Props.AUTHOR_EMAIL}>"
                    "description" by Props.DESCRIPTION
                    "license" by Props.LICENSE_NAME
                    "repository" by {
                        "type" by Props.REPOSITORY_TYPE
                        "url" by Props.REPOSITORY_URL
                    }
                    "publishConfig" by {
                        "access" by "public"
                    }
                    "private" by false
                }
            }
        }
    }
}
