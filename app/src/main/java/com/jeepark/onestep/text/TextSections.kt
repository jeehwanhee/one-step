package com.jeepark.onestep.text

// 앱 문구를 담은 텍스트 파일(src/main/resources/*.txt)을 읽는다.
//
//   [구역 이름]
//   이름: 한 줄로 적는 글
//   말 걸기:
//   - 여러 줄로 적는 글
//
// #으로 시작하는 줄과 빈 줄은 건너뛴다.

private const val COMMENT = '#'
private const val BULLET = '-'
private const val BYTE_ORDER_MARK = "\uFEFF"

/** 파일의 한 구역. 항목 이름별로 적힌 글들을 갖는다. */
internal class TextSection(
    private val location: String,
    private val entries: Map<String, List<String>>,
) {
    /** [key]에 적힌 글들. 하나도 없으면 어디의 무엇이 빠졌는지 알려 주는 예외를 던진다. */
    fun lines(key: String): List<String> =
        requireNotNull(entries[key]?.takeIf { it.isNotEmpty() }) { "$location: '$key'이(가) 없습니다" }

    fun line(key: String): String = lines(key).single()

    operator fun contains(key: String): Boolean = key in entries

    /** [key]에 적힌 글을 [convert]로 바꾼 값. 바꿀 수 없으면 [expected]처럼 적으라고 알려 주는 예외를 던진다. */
    fun <T : Any> value(key: String, expected: String, convert: (String) -> T?): T {
        val line = line(key)
        return requireNotNull(convert(line)) { "$location: '$key'에 적을 수 있는 값은 [$expected]입니다 → $line" }
    }
}

/** 앱에 들어 있는 [fileName]을 읽는다. Context 없이 읽으므로 단위 테스트에서도 같은 파일을 쓴다. */
internal fun readTextFile(fileName: String): String {
    val stream = checkNotNull(TextSection::class.java.getResourceAsStream("/$fileName")) { "$fileName 파일이 없습니다" }
    return stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
}

/**
 * [text]를 구역 이름별로 나눈다. 잘못 적은 곳이 있으면 몇 번째 줄인지 알려 주는 [IllegalArgumentException]을 던진다.
 *
 * @param singleKeys `이름: 글`처럼 한 줄로 적는 항목
 * @param listKeys 다음 줄부터 `- 글`로 여러 개 적는 항목
 */
internal fun parseTextSections(
    fileName: String,
    text: String,
    singleKeys: Set<String>,
    listKeys: Set<String> = emptySet(),
): Map<String, TextSection> {
    val sections = linkedMapOf<String, MutableMap<String, MutableList<String>>>()
    var sectionName: String? = null
    var listKey: String? = null

    text.removePrefix(BYTE_ORDER_MARK).lines().forEachIndexed { index, raw ->
        val line = raw.trim()
        fun fail(reason: String): Nothing =
            throw IllegalArgumentException("$fileName ${index + 1}번째 줄: $reason → $line")

        if (line.isEmpty() || line.startsWith(COMMENT)) return@forEachIndexed
        if (line.startsWith('[') && line.endsWith(']')) {
            val newName = line.substring(1, line.length - 1).trim()
            if (sections.put(newName, mutableMapOf()) != null) fail("같은 제목이 두 번 나옵니다")
            sectionName = newName
            listKey = null
            return@forEachIndexed
        }

        val section = sections[sectionName] ?: fail("[ ]로 된 제목보다 위에 글이 있습니다")
        if (line.startsWith(BULLET)) {
            val key = listKey ?: fail("이 줄이 어느 항목의 글인지 알 수 없습니다")
            val item = line.drop(1).trim()
            if (item.isEmpty()) fail("글이 비어 있습니다")
            section.getValue(key).add(item)
            return@forEachIndexed
        }

        val key = line.substringBefore(':').trim()
        val value = line.substringAfter(':', missingDelimiterValue = "").trim()
        when {
            ':' !in line -> fail("'항목: 글' 또는 '- 글'처럼 적어야 합니다")
            key in section -> fail("'$key'이(가) 두 번 나옵니다")
            key in singleKeys -> {
                if (value.isEmpty()) fail("'$key'이(가) 비어 있습니다")
                section[key] = mutableListOf(value)
                listKey = null
            }
            key in listKeys -> {
                if (value.isNotEmpty()) fail("글은 다음 줄에 '- '로 시작해 적어야 합니다")
                section[key] = mutableListOf()
                listKey = key
            }
            else -> fail("모르는 항목입니다")
        }
    }
    return sections.mapValues { (name, entries) -> TextSection("$fileName [$name]", entries) }
}
