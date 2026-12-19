package openapi

/**
 * OpenAPI 3 스펙(JSON 을 Map/List 로 파싱한 값)에서 Moshi DTO 와 Retrofit 인터페이스 소스를 만든다.
 *
 * 스펙에서 지원하지 않는 형태를 만나면 추측하지 않고 [OpenApiCodegenException] 으로 실패한다.
 * 규칙의 근거는 `docs/dto-codegen-plan.md` 참조.
 */
class OpenApiCodegen(
    spec: Map<String, Any?>,
    private val config: Config,
) {
    data class Config(
        val dtoPackage: String,
        val apiPackage: String,
        val apiInterfaceName: String,
        /** 이 prefix 로 시작하는 path 는 생성하지 않는다. */
        val excludedPathPrefixes: List<String>,
        /** 비어 있지 않으면 이 prefix 중 하나로 시작하는 path 만 생성한다. [excludedPathPrefixes] 보다 먼저 적용한다. */
        val includedPathPrefixes: List<String> = emptyList(),
        /** 생성하지 않고 `Any?` 로 다루는 스키마 (서버 내부 타입이 스키마로 노출된 경우). */
        val opaqueSchemas: Set<String>,
        val regenerateCommand: String,
    )

    data class GeneratedFile(val packageName: String, val fileName: String, val content: String)

    private data class Operation(val method: String, val path: String, val node: Map<String, Any?>) {
        val key get() = "${method.uppercase()} $path"
    }

    private val paths: Map<String, Any?> = spec.obj("paths", "spec")
    private val schemas: Map<String, Any?> = spec.obj("components", "spec").obj("schemas", "components")

    private val operations: List<Operation> = paths.keys.sorted()
        .filter { path -> config.includedPathPrefixes.isEmpty() || config.includedPathPrefixes.any { path.startsWith(it) } }
        .filterNot { path -> config.excludedPathPrefixes.any { path.startsWith(it) } }
        .flatMap { path ->
            val item = paths.obj(path, "paths")
            val unsupported = item.keys - SUPPORTED_METHODS - setOf("parameters", "summary", "description")
            if (unsupported.isNotEmpty()) fail("$path: 지원하지 않는 method $unsupported")
            if (item.containsKey("parameters")) fail("$path: path 수준 parameters 는 지원하지 않는다")
            SUPPORTED_METHODS.mapNotNull { method -> item[method]?.let { Operation(method, path, it.asObj("$method $path")) } }
        }

    /** 요청 방향(request body, parameter)에서 도달하는 스키마 */
    private val requestSchemas = mutableSetOf<String>()

    /** 응답 방향에서 도달하는 스키마 */
    private val responseSchemas = mutableSetOf<String>()

    init {
        for (op in operations) {
            collectRefs(op.node["requestBody"], requestSchemas)
            collectRefs(op.node["parameters"], requestSchemas)
            collectRefs(op.node["responses"], responseSchemas)
        }
    }

    /** 생성한 enum 의 Kotlin 이름 (`TimetableThemeDto.Status`). [generateEnumAdapters] 가 adapter 를 등록한다. */
    private val generatedEnums = mutableListOf<String>()

    fun generate(): List<GeneratedFile> {
        val dtoNames = (requestSchemas + responseSchemas - config.opaqueSchemas).sorted()
        if (ENUM_ADAPTERS_FILE_NAME.removeSuffix(".kt") in dtoNames) fail("스키마 이름이 생성 파일 '$ENUM_ADAPTERS_FILE_NAME' 과 겹친다")
        generatedEnums.clear()
        val dtos = dtoNames.map { generateDto(it) }
        return dtos + generateEnumAdapters() + generateApi()
    }

    // region DTO

    private class ClassScope(val className: String) {
        val enums = linkedMapOf<String, List<String>>()
    }

    private fun generateDto(name: String): GeneratedFile {
        val where = "schema $name"
        val schema = schemas.obj(name, "components.schemas")
        if (schema["type"] != "object") fail("$where: type '${schema["type"]}' 스키마는 지원하지 않는다")
        COMPOSITION_KEYWORDS.firstOrNull { it in schema }?.let { fail("$where: '$it' 는 지원하지 않는다") }
        if (schema["additionalProperties"] != null && schema["additionalProperties"] != false) {
            fail("$where: properties 와 additionalProperties 를 함께 가진 스키마는 지원하지 않는다")
        }

        val required = (schema["required"] as? List<*>).orEmpty().map { it as String }.toSet()
        val properties = (schema["properties"] as? Map<*, *>).orEmpty()
        val usedInRequest = name in requestSchemas
        val usedInResponse = name in responseSchemas
        val scope = ClassScope(name)
        val lines = mutableListOf<String>()

        for ((rawKey, rawProp) in properties) {
            val key = rawKey as String
            val prop = rawProp.asObj("$where.$key")
            val writeOnly = prop["writeOnly"] == true
            val readOnly = prop["readOnly"] == true
            // 응답에 나오지 않는 필드(writeOnly)는 응답 전용 스키마에서, 요청에 보내지 않는 필드(readOnly)는 요청 전용 스키마에서 뺀다.
            if (writeOnly && !usedInRequest) continue
            if (readOnly && !usedInResponse) continue

            val propName = Naming.propertyName(key)

            // 양방향에 쓰이는 스키마의 writeOnly/readOnly 필드는 한쪽 방향에서 빠지므로 required 여도 optional 로 둔다.
            val isRequired = key in required && !writeOnly && !readOnly
            val type = typeOf(prop, "$where.$key", scope, propName)
            val nullable = !isRequired || type.endsWith("?")
            val rendered = if (nullable && !type.endsWith("?")) "$type?" else type

            prop["description"]?.let { lines += "    /** ${(it as String).replace("*/", "* /")} */" }
            allowedIntValues(prop)?.let { lines += "    /** 허용 값: $it */" }
            if (prop["deprecated"] == true) lines += "    @Deprecated(\"서버 스펙에서 deprecated\")"
            // 프로퍼티명이 서버 필드명과 같으므로 @Json(name) 없이 Moshi codegen 이 프로퍼티명을 JSON 키로 쓴다.
            lines += "    val ${Naming.escape(propName)}: $rendered${if (isRequired) "" else " = null"},"
        }

        val body = buildString {
            appendHeader(config.dtoPackage)
            appendLine("import com.squareup.moshi.JsonClass")
            appendLine()
            appendLine("@JsonClass(generateAdapter = true)")
            if (lines.isEmpty()) {
                append("class $name")
            } else {
                appendLine("data class $name(")
                lines.forEach { appendLine(it) }
                append(")")
            }
            if (scope.enums.isNotEmpty()) {
                appendLine(" {")
                scope.enums.entries.forEachIndexed { index, (enumName, values) ->
                    if (index > 0) appendLine()
                    appendLine("    enum class $enumName {")
                    values.forEach { appendLine("        $it,") }
                    appendLine()
                    appendLine("        /** 스펙에 없는 값. [${ENUM_ADAPTERS_FUNCTION}] 로 등록한 adapter 가 모르는 값을 이 상수로 읽는다. */")
                    appendLine("        $UNKNOWN_CONSTANT,")
                    appendLine("    }")
                    generatedEnums += "$name.$enumName"
                }
                appendLine("}")
            } else {
                appendLine()
            }
        }
        return GeneratedFile(config.dtoPackage, "$name.kt", body)
    }

    private fun allowedIntValues(prop: Map<String, Any?>): String? {
        val target = if (prop.nonNullType() == "array") prop["items"] as? Map<*, *> ?: return null else prop
        if (target.nonNullType() != "integer") return null
        val values = target["enum"] as? List<*> ?: return null
        return values.joinToString(", ")
    }

    // endregion

    // region enum adapter

    /**
     * 생성 enum 마다 모르는 값을 `UNKNOWN` 으로 읽는 adapter 를 등록하는 `Moshi.Builder` 확장 함수를 만든다.
     * 서버가 enum 값을 추가해도 이미 설치된 앱이 그 응답 전체를 파싱하지 못하는 일을 막는다.
     */
    private fun generateEnumAdapters(): GeneratedFile {
        val body = buildString {
            appendHeader(config.dtoPackage)
            appendLine("import com.squareup.moshi.Moshi")
            if (generatedEnums.isNotEmpty()) appendLine("import com.squareup.moshi.adapters.EnumJsonAdapter")
            appendLine()
            appendLine("/** 생성 enum 마다 스펙에 없는 값을 `$UNKNOWN_CONSTANT` 으로 읽는 adapter 를 등록한다. */")
            appendLine("fun Moshi.Builder.$ENUM_ADAPTERS_FUNCTION(): Moshi.Builder = this")
            if (generatedEnums.isNotEmpty()) {
                generatedEnums.sorted().forEach { appendLine("    .addUnknownFallback($it::class.java, $it.$UNKNOWN_CONSTANT)") }
                appendLine()
                appendLine("private fun <T : Enum<T>> Moshi.Builder.addUnknownFallback(type: Class<T>, unknown: T): Moshi.Builder =")
                appendLine("    add(type, EnumJsonAdapter.create(type).withUnknownFallback(unknown).nullSafe())")
            }
        }
        return GeneratedFile(config.dtoPackage, ENUM_ADAPTERS_FILE_NAME, body)
    }

    // endregion

    // region API

    private fun generateApi(): GeneratedFile {
        val retrofitImports = sortedSetOf<String>()
        val dtoImports = sortedSetOf<String>()
        val names = mutableMapOf<String, String>()
        val parameterEnums = sortedMapOf<String, List<String>>()
        val functions = operations.map { op ->
            val name = Naming.operationName(op.method, op.path)
            // Naming.operationName 은 단사이므로 겹치지 않아야 한다. 규칙이 깨졌을 때를 대비한 검사다.
            names.put(name, op.key)?.let { fail("'$it' 와 '${op.key}' 가 같은 함수명 '$name' 이 된다") }
            generateFunction(op, name, retrofitImports, dtoImports, parameterEnums)
        }

        val body = buildString {
            appendHeader(config.apiPackage)
            dtoImports.forEach { appendLine("import ${config.dtoPackage}.$it") }
            retrofitImports.forEach { appendLine("import retrofit2.http.$it") }
            appendLine()
            appendLine("interface ${config.apiInterfaceName} {")
            appendLine(functions.joinToString("\n\n"))
            parameterEnums.forEach { (enumName, values) ->
                appendLine()
                appendLine("    enum class $enumName(private val value: String) {")
                values.forEach { appendLine("        ${Naming.parameterEnumConstant(it)}(\"$it\"),") }
                appendLine("        ;")
                appendLine()
                appendLine("        /** Retrofit 은 parameter 값을 toString() 으로 보낸다. */")
                appendLine("        override fun toString(): String = value")
                appendLine("    }")
            }
            appendLine("}")
        }
        return GeneratedFile(config.apiPackage, "${config.apiInterfaceName}.kt", body)
    }

    private fun generateFunction(
        op: Operation,
        name: String,
        retrofitImports: MutableSet<String>,
        dtoImports: MutableSet<String>,
        parameterEnums: MutableMap<String, List<String>>,
    ): String {
        val where = op.key
        fun use(type: String) = SCHEMA_NAME.findAll(type).map { it.value }.filter { it in schemas && it !in config.opaqueSchemas }.forEach { dtoImports += it }

        val params = mutableListOf<String>()
        val paramNames = mutableSetOf<String>()
        for (raw in (op.node["parameters"] as? List<*>).orEmpty()) {
            val param = raw.asObj(where)
            val paramName = param["name"] as String
            val location = param["in"] as String
            val annotation = when (location) {
                "path" -> "Path"
                "query" -> "Query"
                else -> fail("$where: '$location' parameter('$paramName') 는 지원하지 않는다")
            }
            val schema = param["schema"].asObj("$where parameter $paramName")
            if (schema.containsKey("\$ref")) fail("$where: 객체 타입 parameter('$paramName') 는 지원하지 않는다")
            val enumValues = (schema["enum"] as? List<*>)?.takeIf { schema.nonNullType() == "string" }
            val type = if (enumValues != null) {
                registerParameterEnum(paramName, enumValues, "$where parameter $paramName", parameterEnums) +
                    if ("null" in (schema["type"] as? List<*>).orEmpty()) "?" else ""
            } else {
                typeOf(schema, "$where parameter $paramName", scope = null, propName = null)
            }
            val required = param["required"] == true || location == "path"
            val kotlinName = Naming.propertyName(paramName)
            if (!paramNames.add(kotlinName) || kotlinName == "body") fail("$where: parameter 이름 '$kotlinName' 이 겹친다")
            retrofitImports += annotation
            val rendered = if (required) type else "${type.removeSuffix("?")}? = null"
            params += "        @$annotation(\"$paramName\") ${Naming.escape(kotlinName)}: $rendered,"
        }

        val requestBody = op.node["requestBody"]?.asObj("$where requestBody")
        if (requestBody != null) {
            val schema = jsonContentSchema(requestBody, "$where requestBody")
            val type = typeOf(schema, "$where requestBody", scope = null, propName = null)
            use(type)
            retrofitImports += "Body"
            // Retrofit 은 @Body 에 null 을 허용하지 않으므로 스펙의 required 와 무관하게 non-null 이다.
            params += "        @Body body: $type,"
        }

        val responses = op.node["responses"].asObj("$where responses")
        val unsupportedSuccess = responses.keys.filter { it.startsWith("2") && it != "200" }
        if (unsupportedSuccess.isNotEmpty()) fail("$where: 200 이외의 성공 응답 $unsupportedSuccess 는 지원하지 않는다")
        val success = responses["200"]?.asObj("$where 200") ?: fail("$where: 200 응답이 없다")
        val returnType = if ((success["content"] as? Map<*, *>).isNullOrEmpty()) {
            null
        } else {
            typeOf(jsonContentSchema(success, "$where 200"), "$where 200", scope = null, propName = null).also(::use)
        }

        val hasBody = requestBody != null
        val annotation = when {
            op.method == "get" && hasBody -> fail("$where: body 가 있는 GET 은 지원하지 않는다")
            op.method == "delete" && hasBody -> "HTTP(method = \"DELETE\", path = \"${op.path}\", hasBody = true)".also { retrofitImports += "HTTP" }
            else -> op.method.uppercase().let { retrofitImports += it; "$it(\"${op.path}\")" }
        }

        return buildString {
            appendLine("    @$annotation")
            append("    suspend fun $name(")
            if (params.isNotEmpty()) {
                appendLine()
                params.forEach { appendLine(it) }
                append("    ")
            }
            append(")")
            if (returnType != null) append(": $returnType")
        }
    }

    /**
     * parameter 의 string enum 을 인터페이스의 nested enum 으로 등록한다. 이름은 parameter 이름의 PascalCase 다.
     * 같은 이름이 같은 값이면 하나를 함께 쓰고, 다른 값이면 생성을 실패시킨다.
     * 요청 방향이라 서버에서 모르는 값을 받을 일이 없으므로 `UNKNOWN` 은 두지 않는다.
     */
    private fun registerParameterEnum(
        paramName: String,
        values: List<*>,
        where: String,
        parameterEnums: MutableMap<String, List<String>>,
    ): String {
        val constants = values.map { it as? String ?: fail("$where: 문자열이 아닌 enum 값 '$it'") }
        val constantNames = constants.map { runCatching { Naming.parameterEnumConstant(it) }.getOrElse { e -> fail("$where: ${e.message}") } }
        if (constantNames.toSet().size != constantNames.size) fail("$where: enum 값 $constants 이 같은 상수명이 된다")
        val enumName = Naming.enumTypeName(paramName)
        if (enumName == config.apiInterfaceName || enumName in schemas) fail("$where: parameter enum 이름 '$enumName' 이 다른 타입과 겹친다")
        val previous = parameterEnums.putIfAbsent(enumName, constants)
        if (previous != null && previous != constants) {
            fail("$where: parameter enum '$enumName' 의 값 $constants 이 다른 parameter 의 값 $previous 과 다르다")
        }
        return enumName
    }

    private fun jsonContentSchema(node: Map<String, Any?>, where: String): Map<String, Any?> {
        val content = node.obj("content", where)
        val mediaType = JSON_MEDIA_TYPES.firstOrNull { it in content }
            ?: fail("$where: 지원하지 않는 content type ${content.keys}")
        if (content.size > 1) fail("$where: content type 이 여러 개다 ${content.keys}")
        return content.obj(mediaType, where).obj("schema", "$where $mediaType")
    }

    // endregion

    // region 타입

    /**
     * 스키마를 Kotlin 타입으로 바꾼다. nullability 는 호출부가 결정하며, 결과가 `?` 로 끝나면 값 자체가 nullable 인 타입이다.
     * enum 은 [scope] 의 nested enum 으로 등록한다.
     */
    private fun typeOf(schema: Map<String, Any?>, where: String, scope: ClassScope?, propName: String?): String {
        (schema["\$ref"] as? String)?.let { ref ->
            val name = refName(ref)
            return if (name in config.opaqueSchemas) "Any?" else name
        }
        COMPOSITION_KEYWORDS.firstOrNull { it in schema }?.let { fail("$where: '$it' 는 지원하지 않는다") }
        // OpenAPI 3.1 은 nullable 을 `type: ["string", "null"]` 로 표기한다. null 이 아닌 타입이 하나일 때만 지원한다.
        (schema["type"] as? List<*>)?.let { types ->
            val nonNull = types.filter { it != "null" }
            if (nonNull.size != 1) fail("$where: type '$types' 는 지원하지 않는다")
            val inner = typeOf(schema + ("type" to nonNull.single()), where, scope, propName)
            return if ("null" in types && !inner.endsWith("?")) "$inner?" else inner
        }
        val enumValues = schema["enum"] as? List<*>
        return when (val type = schema["type"]) {
            "string" -> if (enumValues != null) {
                registerEnum(enumValues, where, scope, propName)
            } else {
                "String"
            }
            "integer" -> if (schema["format"] == "int64") "Long" else "Int"
            "number" -> if (schema["format"] == "float") "Float" else "Double"
            "boolean" -> "Boolean"
            "array" -> "List<${typeOf(schema.obj("items", where), "$where[]", scope, propName)}>"
            "object" -> {
                if (schema["properties"] != null) fail("$where: inline object 스키마는 지원하지 않는다")
                when (val additional = schema["additionalProperties"]) {
                    null, true, false -> "Map<String, Any?>"
                    is Map<*, *> -> if (additional.isEmpty()) {
                        "Map<String, Any?>"
                    } else {
                        "Map<String, ${typeOf(additional.asObj(where), "$where{}", scope, propName)}>"
                    }
                    else -> fail("$where: additionalProperties '$additional' 는 지원하지 않는다")
                }
            }
            null -> if (schema.keys.none { it in TYPE_KEYWORDS }) "Any?" else fail("$where: type 이 없는 스키마 $schema")
            else -> fail("$where: type '$type' 는 지원하지 않는다")
        }
    }

    private fun registerEnum(values: List<*>, where: String, scope: ClassScope?, propName: String?): String {
        if (scope == null || propName == null) fail("$where: DTO 프로퍼티가 아닌 곳의 enum 은 지원하지 않는다")
        val constants = values.map { it as String }
        constants.firstOrNull { !Naming.isValidEnumConstant(it) }?.let { fail("$where: enum 값 '$it' 은 Kotlin 식별자로 쓸 수 없다") }
        if (UNKNOWN_CONSTANT in constants) fail("$where: enum 값 '$UNKNOWN_CONSTANT' 는 모르는 값의 fallback 상수와 겹친다")
        val enumName = Naming.enumTypeName(propName)
        if (enumName == scope.className) fail("$where: enum 이름 '$enumName' 이 클래스명과 같다")
        val previous = scope.enums.put(enumName, constants)
        if (previous != null) fail("$where: enum 이름 '$enumName' 이 한 클래스 안에서 겹친다")
        return "${scope.className}.$enumName"
    }

    // endregion

    // region 유틸

    private fun collectRefs(node: Any?, into: MutableSet<String>) {
        when (node) {
            is Map<*, *> -> {
                (node["\$ref"] as? String)?.let { ref ->
                    val name = refName(ref)
                    if (name !in config.opaqueSchemas && into.add(name)) collectRefs(schemas.obj(name, "components.schemas"), into)
                }
                node.values.forEach { collectRefs(it, into) }
            }
            is List<*> -> node.forEach { collectRefs(it, into) }
        }
    }

    private fun refName(ref: String): String {
        if (!ref.startsWith(SCHEMA_REF_PREFIX)) fail("지원하지 않는 \$ref: $ref")
        val name = ref.removePrefix(SCHEMA_REF_PREFIX)
        if (name !in schemas) fail("존재하지 않는 스키마 참조: $ref")
        return name
    }

    private fun StringBuilder.appendHeader(packageName: String) {
        appendLine("// 이 파일은 서버 OpenAPI 스펙에서 생성되었습니다. 직접 수정하지 마세요.")
        appendLine("// 재생성: ${config.regenerateCommand}")
        appendLine()
        appendLine("package $packageName")
        appendLine()
    }

    // endregion

    private companion object {
        val SUPPORTED_METHODS = listOf("get", "post", "put", "patch", "delete")
        val JSON_MEDIA_TYPES = listOf("application/json", "*/*")
        val COMPOSITION_KEYWORDS = listOf("oneOf", "anyOf", "allOf", "not", "discriminator")
        val TYPE_KEYWORDS = setOf("properties", "items", "enum", "format", "additionalProperties")
        const val SCHEMA_REF_PREFIX = "#/components/schemas/"
        val SCHEMA_NAME = Regex("[A-Z][A-Za-z0-9_]*")
        const val UNKNOWN_CONSTANT = "UNKNOWN"
        const val ENUM_ADAPTERS_FUNCTION = "addGeneratedEnumAdapters"
        const val ENUM_ADAPTERS_FILE_NAME = "GeneratedEnumAdapters.kt"
    }
}

class OpenApiCodegenException(message: String) : RuntimeException(message)

private fun fail(message: String): Nothing = throw OpenApiCodegenException(message)

@Suppress("UNCHECKED_CAST")
private fun Any?.asObj(where: String): Map<String, Any?> = this as? Map<String, Any?> ?: fail("$where: 객체가 아니다 ($this)")

private fun Map<String, Any?>.obj(key: String, where: String): Map<String, Any?> = this[key].asObj("$where.$key")

/** `type` 이 3.1 의 배열 표기(`["integer", "null"]`)여도 null 이 아닌 타입을 돌려준다. */
private fun Map<*, *>.nonNullType(): Any? = when (val type = this["type"]) {
    is List<*> -> type.singleOrNull { it != "null" }
    else -> type
}
