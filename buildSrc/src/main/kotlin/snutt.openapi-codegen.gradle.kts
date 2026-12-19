import openapi.GenerateOpenApiTask

// 서버 OpenAPI 스펙에서 DTO 와 Retrofit 인터페이스를 생성한다. 규칙은 docs/dto-codegen-plan.md 참조.
tasks.register<GenerateOpenApiTask>("generateOpenApi") {
    group = "codegen"
    description = "dev 서버의 OpenAPI 스펙에서 DTO 와 Retrofit 인터페이스를 생성한다."
    specUrl = "https://snutt-api-dev.wafflestudio.com/v3/api-docs"
    sourceRoot = layout.projectDirectory.dir("src/main/java")
    dtoPackage = "com.wafflestudio.snutt2.network.dto.openapi"
    apiPackage = "com.wafflestudio.snutt2.network.api.openapi"
    apiInterfaceName = "SNUTTRestApi"
    excludedPathPrefixes = listOf("/v1/ev-service/") // Retrofit 으로 표현할 수 없는 강의평 서버 프록시
    opaqueSchemas = setOf("JsonNode") // 서버 Jackson 타입. 임의 JSON 값
    regenerateCommand = "./gradlew :app:generateOpenApi"
    finalizedBy("ktlintFormat")
}
