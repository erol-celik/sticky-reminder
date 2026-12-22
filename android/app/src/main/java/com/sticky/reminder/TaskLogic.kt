package com.sticky.reminder

import java.util.UUID

const val DEFAULT_COLOR = "blue"
private const val DAY_MS = 86_400_000L

/** Veritabanındaki hâliyle görev satırı. `done`, dönem sıfırlaması uygulanmamış ham değerdir. */
data class TaskRow(
    val id: String,
    val title: String,
    val notes: String = "",
    val color: String = DEFAULT_COLOR,
    val tags: List<String> = emptyList(),
    val deadline: String = "",
    val recurring: Boolean = false,
    val recurrence: String? = null,
    val done: Boolean = false,
    val doneAt: Long? = null,
    val updatedAt: Long,
    /** Elle verilen sıra (küçük olan üstte); null ise otomatik sıra. */
    val position: Double? = null,
)

/** Arayüze giden görev. `done` etkin değerdir; `deadlineKey` yazılan metnin okunabilen hâlidir. */
data class Task(
    val id: String,
    val title: String,
    val notes: String,
    val color: String,
    val tags: List<String>,
    val deadline: String,
    val deadlineKey: Long?,
    val recurring: Boolean,
    val recurrence: String?,
    val done: Boolean,
    val doneAt: Long?,
    val updatedAt: Long,
    val position: Double?,
)

data class NewTask(
    val title: String,
    val recurring: Boolean = false,
    val recurrence: String? = null,
)

data class TaskPatch(
    val title: String? = null,
    val notes: String? = null,
    val color: String? = null,
    val tags: List<String>? = null,
    val deadline: String? = null,
    val recurring: Boolean? = null,
    val recurrence: String? = null,
    val done: Boolean? = null,
)

/** Veritabanından bağımsız saf kurallar; Windows tarafındaki `store.rs` ile aynı davranır. */
object TaskLogic {

    /**
     * Tekrarlayan görevin "yapıldı" işareti, işaretlendiği dönem (gün/hafta) bittiyse
     * kendiliğinden geçersiz sayılır. Okuma anında hesaplanır.
     * [utcOffsetMin]: yerel saatin UTC'den farkı, dakika olarak (UTC+3 için 180).
     */
    fun effectiveDone(row: TaskRow, nowMs: Long, utcOffsetMin: Int): Boolean {
        if (!row.done) return false
        if (!row.recurring) return true
        val doneAt = row.doneAt ?: return false
        val localDay = { ms: Long -> Math.floorDiv(ms + utcOffsetMin * 60_000L, DAY_MS) }
        val a = localDay(doneAt)
        val n = localDay(nowMs)
        return when (row.recurrence) {
            // 1970-01-01 perşembe; +3 ile haftalar pazartesi başlar.
            "weekly" -> Math.floorDiv(a + 3, 7L) == Math.floorDiv(n + 3, 7L)
            else -> a == n
        }
    }

    fun toTask(row: TaskRow, nowMs: Long, utcOffsetMin: Int) = Task(
        id = row.id,
        title = row.title,
        notes = row.notes,
        color = row.color,
        tags = row.tags,
        deadline = row.deadline,
        deadlineKey = Deadline.parse(row.deadline),
        recurring = row.recurring,
        recurrence = row.recurrence,
        done = effectiveDone(row, nowMs, utcOffsetMin),
        doneAt = row.doneAt,
        updatedAt = row.updatedAt,
        position = row.position,
    )

    private fun rank(t: Task) = when {
        t.recurring -> 0
        !t.done -> 1
        else -> 2
    }

    private fun byDeadline(a: Task, b: Task): Int {
        val x = a.deadlineKey
        val y = b.deadlineKey
        return when {
            x != null && y != null -> x.compareTo(y)
            x != null -> -1
            y != null -> 1
            else -> 0
        }
    }

    /**
     * Elle sıra verilmiş görevler (küçük `position` üstte) önce gelir; verilmemişler onların
     * arkasında [fallback] kuralıyla sıralanır.
     */
    private fun byPosition(a: Task, b: Task, fallback: () -> Int): Int {
        val x = a.position
        val y = b.position
        return when {
            x != null && y != null -> x.compareTo(y)
            x != null -> -1
            y != null -> 1
            else -> fallback()
        }
    }

    /**
     * Sıra: tekrarlayanlar ve açık görevler elle sırayla (verilmemişlerde açıkta deadline'a göre,
     * deadline'sızlar ve okunamayanlar sonda, tekrarlayanda ekleme sırası), yapılanlar (en yeni
     * üstte). Girdi ekleme sırasında gelmelidir.
     */
    fun sorted(tasks: List<Task>): List<Task> = tasks.sortedWith { a, b ->
        val byRank = rank(a).compareTo(rank(b))
        when {
            byRank != 0 -> byRank
            rank(a) == 1 -> byPosition(a, b) { byDeadline(a, b) }
            rank(a) == 2 -> compareValues(b.doneAt, a.doneAt)
            else -> byPosition(a, b) { 0 }
        }
    }

    /** Yeni görev kendi bölümünün en üstüne girer: mevcut en küçük sıranın da üstüne. */
    fun topPosition(minExisting: Double?): Double = minOf(minExisting ?: 0.0, 0.0) - 1.0

    /**
     * Bir bölümün (tekrarlayan / açık) yeni sırasında [moved] için gereken sıra değişiklikleri.
     * [section]: bölümdeki görevlerin bırakma sonrası sırası ve mevcut `position` değerleri.
     * Komşuların ortasına tek görev konur; sırası olmayan ya da sıkışmış bölümde hepsi 1, 2, 3…
     * diye yeniden numaralanır. `store.rs::plan_move` ile aynı kurallar.
     */
    fun planMove(section: List<Pair<String, Double?>>, moved: String): List<Pair<String, Double>> {
        val renumber = { section.mapIndexed { i, (id, _) -> id to (i + 1).toDouble() } }
        val idx = section.indexOfFirst { it.first == moved }
        if (idx < 0) return emptyList()
        if (section.any { it.second == null }) return renumber()
        val prev = section.getOrNull(idx - 1)?.second
        val next = section.getOrNull(idx + 1)?.second
        val position = when {
            prev != null && next != null -> if (next - prev > 1e-9) (prev + next) / 2 else return renumber()
            next != null -> next - 1
            prev != null -> prev + 1
            else -> return emptyList()
        }
        return listOf(moved to position)
    }

    fun normalizeTags(tags: List<String>): List<String> {
        val out = mutableListOf<String>()
        for (raw in tags) {
            val tag = raw.trim().trimStart('#').trim()
            if (tag.isNotEmpty() && tag !in out) out += tag
        }
        return out
    }

    private fun normalizeRecurrence(value: String?) = if (value == "weekly") "weekly" else "daily"

    private fun cleanTitle(title: String): String {
        val t = title.trim()
        require(t.isNotEmpty()) { "başlık boş olamaz" }
        return t
    }

    fun newRow(
        new: NewTask,
        nowMs: Long,
        id: String = UUID.randomUUID().toString(),
        position: Double? = null,
    ) = TaskRow(
        id = id,
        title = cleanTitle(new.title),
        recurring = new.recurring,
        recurrence = if (new.recurring) normalizeRecurrence(new.recurrence) else null,
        updatedAt = nowMs,
        position = position,
    )

    fun applyPatch(row: TaskRow, patch: TaskPatch, nowMs: Long, utcOffsetMin: Int): TaskRow {
        var r = row
        // Geçen dönemden kalan "yapıldı" işareti, tekrar ayarı değişince geri gelmesin.
        if (patch.recurring != null && !effectiveDone(row, nowMs, utcOffsetMin)) {
            r = r.copy(done = false, doneAt = null)
        }
        patch.title?.let { r = r.copy(title = cleanTitle(it)) }
        patch.notes?.let { r = r.copy(notes = it) }
        patch.color?.let { r = r.copy(color = it) }
        patch.tags?.let { r = r.copy(tags = normalizeTags(it)) }
        patch.deadline?.let { r = r.copy(deadline = it.trim()) }
        patch.recurring?.let { r = r.copy(recurring = it) }
        r = if (r.recurring) {
            // Tekrarlayan görevlerde deadline yoktur.
            r.copy(recurrence = normalizeRecurrence(patch.recurrence ?: r.recurrence), deadline = "")
        } else {
            r.copy(recurrence = null)
        }
        patch.done?.let { r = r.copy(done = it, doneAt = if (it) nowMs else null) }
        return r.copy(updatedAt = nowMs)
    }
}
