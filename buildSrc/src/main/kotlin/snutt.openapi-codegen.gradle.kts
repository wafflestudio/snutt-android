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

// snutt-v2 의 v2 API. 앱은 아직 대부분 v1(위 태스크)을 쓰고, v2 로 옮긴 기능의 경로만 골라 별도 패키지·인터페이스로 생성한다.
// 위 태스크가 생성 전에 openapi 패키지를 하위까지 비우므로, 그 아래가 아닌 형제 패키지(v2openapi)에 둔다.
// v2 로 옮기는 기능이 늘면 includedPathPrefixes 에 경로를 추가한다.
tasks.register<GenerateOpenApiTask>("generateV2OpenApi") {
    group = "codegen"
    description = "dev 서버 스펙의 v2 API 중 앱이 쓰는 경로에서 DTO 와 Retrofit 인터페이스를 생성한다."
    specUrl = "https://snutt-api-dev.wafflestudio.com/v3/api-docs"
    sourceRoot = layout.projectDirectory.dir("src/main/java")
    dtoPackage = "com.wafflestudio.snutt2.network.dto.v2openapi"
    apiPackage = "com.wafflestudio.snutt2.network.api.v2openapi"
    apiInterfaceName = "SNUTTV2Api"
    includedPathPrefixes = listOf(
        // 인증: v1 토큰을 v2 토큰으로 교환, 갱신
        "/v2/auth/token/exchange",
        "/v2/auth/refresh",
        // 강의평
        "/v2/courses",
        "/v2/evaluations",
        "/v2/lectures/{lectureId}/evaluations",
        "/v2/tags/courses",
        "/v2/users/me/lectures/latest",
    )
    excludedPathPrefixes = emptyList()
    opaqueSchemas = emptySet()
    regenerateCommand = "./gradlew :app:generateV2OpenApi"
    finalizedBy("ktlintFormat")
}
