package openapi

/**
 * 생성 코드의 식별자 규칙. 모든 규칙은 입력만으로 결정되며, 서로 다른 입력은 서로 다른 이름이 된다.
 */
object Naming {
    private val kotlinHardKeywords = setOf(
        "as", "break", "class", "continue", "do", "else", "false", "for", "fun", "if", "in",
        "interface", "is", "null", "object", "package", "return", "super", "this", "throw",
        "true", "try", "typealias", "typeof", "val", "var", "when", "while",
    )

    private val identifier = Regex("[A-Za-z_][A-Za-z0-9_]*")
    private val alphanumeric = Regex("[A-Za-z0-9]+")
    private val pathWord = Regex("[A-Za-z0-9]+(?:[-_][A-Za-z0-9]+)*")

    /**
     * JSON 키를 그대로 프로퍼티명으로 쓴다 (`_id` → `_id`, `class_time_json` → `class_time_json`).
     * 한 클래스의 JSON 키는 서로 다르므로 프로퍼티명도 서로 다르다.
     */
    fun propertyName(jsonKey: String): String {
        require(identifier.matches(jsonKey)) { "Kotlin 식별자로 쓸 수 없는 JSON 키: '$jsonKey'" }
        return jsonKey
    }

    /**
     * 프로퍼티의 nested enum 타입명. JSON 키를 `_` 기준으로 나눠 PascalCase 로 잇는다 (`status` → `Status`).
     * 한 클래스 안에서 겹칠 수 있으므로 호출부가 충돌을 검사한다.
     */
    fun enumTypeName(jsonKey: String): String {
        val words = jsonKey.split('_').filter { it.isNotEmpty() }
        require(words.isNotEmpty()) { "enum 타입명으로 쓸 수 없는 JSON 키: '$jsonKey'" }
        return words.joinToString("") { it.replaceFirstChar(Char::uppercaseChar) }
    }

    /**
     * method + path 로 Retrofit 함수명을 만든다. 영숫자는 그대로 두고 구분자를 `_` 개수로 치환한다.
     * path 에 많이 나오는 구분자일수록 `_` 가 적다. `{` 는 항상 `/` 뒤에 오므로 `/{` 를 하나로 묶는다.
     *
     * | path | 함수명 |
     * |---|---|
     * | `/` | `_` |
     * | `/{x}` | `__x` |
     * | `-` | `___` |
     * | `_` | `____` |
     *
     * 예: `POST /v1/auth/login/apple` → `post_v1_auth_login_apple`, `POST /v1/auth/login_apple` → `post_v1_auth_login____apple`,
     * `GET /v1/tables/{timetableId}` → `get_v1_tables__timetableId`
     *
     * 구분자끼리 붙어 있지 않으면 `_` 의 각 연속 구간이 정확히 하나의 구분자에 대응하므로, 서로 다른 path 는 서로 다른 이름이 된다.
     * 이를 보장하기 위해 segment 는 영숫자로 시작하고 끝나야 하며, `-`/`_` 가 연속될 수 없다.
     */
    fun operationName(method: String, path: String): String {
        require(alphanumeric.matches(method)) { "지원하지 않는 method: '$method'" }
        require(path.startsWith("/")) { "path 는 / 로 시작해야 한다: '$path'" }
        val encoded = path.removePrefix("/").split('/').joinToString("") { segment ->
            val isVariable = segment.startsWith("{") && segment.endsWith("}")
            val word = if (isVariable) segment.substring(1, segment.length - 1) else segment
            require(pathWord.matches(word)) { "함수명 규칙으로 표현할 수 없는 path segment '$segment': $path" }
            (if (isVariable) "__" else "_") + word.replace("_", "____").replace("-", "___")
        }
        return method.lowercase() + encoded
    }

    /**
     * 요청 parameter enum 의 상수명. 값을 대문자로 바꾸고 `-` 를 `_` 로 바꾼다 (`latest` → `LATEST`).
     * 서로 다른 값이 같은 상수명이 될 수 있으므로 호출부가 충돌을 검사한다.
     */
    fun parameterEnumConstant(value: String): String {
        val constant = value.uppercase().replace('-', '_')
        require(isValidEnumConstant(constant)) { "enum 상수명으로 쓸 수 없는 값: '$value'" }
        return constant
    }

    fun isValidEnumConstant(value: String): Boolean = identifier.matches(value) && value !in kotlinHardKeywords

    /** Kotlin 예약어이면 backtick 으로 감싼다. */
    fun escape(name: String): String = if (name in kotlinHardKeywords) "`$name`" else name
}
