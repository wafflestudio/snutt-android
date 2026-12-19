package openapi

import groovy.json.JsonSlurper
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

/**
 * 서버의 api-docs 를 받아 DTO 와 Retrofit 인터페이스를 [sourceRoot] 아래에 생성한다.
 *
 * 대상 패키지 디렉터리는 생성 전에 비운다. 생성 결과는 커밋 대상이다.
 */
abstract class GenerateOpenApiTask : DefaultTask() {
    @get:Input
    abstract val specUrl: Property<String>

    @get:Input
    abstract val dtoPackage: Property<String>

    @get:Input
    abstract val apiPackage: Property<String>

    @get:Input
    abstract val apiInterfaceName: Property<String>

    @get:Input
    abstract val excludedPathPrefixes: ListProperty<String>

    @get:Input
    abstract val includedPathPrefixes: ListProperty<String>

    @get:Input
    abstract val opaqueSchemas: SetProperty<String>


    @get:Input
    abstract val regenerateCommand: Property<String>

    /** 패키지 디렉터리의 루트 (예: `src/main/java`). */
    @get:Internal
    abstract val sourceRoot: DirectoryProperty

    init {
        // 스펙은 네트워크에서 받으므로 항상 실행한다.
        outputs.upToDateWhen { false }
        includedPathPrefixes.convention(emptyList())
    }

    @TaskAction
    fun generate() {
        val url = specUrl.get()
        logger.lifecycle("OpenAPI 스펙 다운로드: $url")
        @Suppress("UNCHECKED_CAST")
        val spec = JsonSlurper().parseText(fetch(url)) as Map<String, Any?>

        val config = OpenApiCodegen.Config(
            dtoPackage = dtoPackage.get(),
            apiPackage = apiPackage.get(),
            apiInterfaceName = apiInterfaceName.get(),
            excludedPathPrefixes = excludedPathPrefixes.get(),
            includedPathPrefixes = includedPathPrefixes.get(),
            opaqueSchemas = opaqueSchemas.get(),
            regenerateCommand = regenerateCommand.get(),
        )
        val files = try {
            OpenApiCodegen(spec, config).generate()
        } catch (e: OpenApiCodegenException) {
            throw GradleException("OpenAPI 코드 생성 실패: ${e.message}", e)
        }

        val root = sourceRoot.get().asFile
        for (pkg in setOf(config.dtoPackage, config.apiPackage)) {
            root.resolve(pkg.replace('.', '/')).deleteRecursively()
        }
        for (file in files) {
            val target = root.resolve(file.packageName.replace('.', '/')).resolve(file.fileName)
            target.parentFile.mkdirs()
            target.writeText(file.content)
        }
        logger.lifecycle("생성 완료: 파일 ${files.size}개 (${config.dtoPackage}, ${config.apiPackage}.${config.apiInterfaceName})")
    }

    private fun fetch(url: String): String {
        val client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build()
        val request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(60)).GET().build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() != 200) throw GradleException("스펙 다운로드 실패 (HTTP ${response.statusCode()}): $url")
        return response.body()
    }
}
