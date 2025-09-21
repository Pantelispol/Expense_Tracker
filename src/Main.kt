import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

// Μικρή, χρήσιμη εφαρμογή διαχείρισης εξόδων (CLI) — μονή αρχείο Kotlin
// Χαρακτηριστικά: προσθήκη εξόδων, εμφάνιση λίστας, σύνοψη ανά κατηγορία/μήνα, αποθήκευση/φόρτωση σε CSV

val CSV_FILE = "expenses.csv"
val DATE_FMT: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

data class Expense(
    val date: LocalDate,
    val amount: Double,
    val category: String,
    val note: String
) {
    fun toCsv(): String = listOf(date.format(DATE_FMT), amount, category.replace(",", " "), note.replace(",", " ")).joinToString(",")
    companion object {
        fun fromCsv(line: String): Expense? {
            val parts = line.split(',')
            if (parts.size < 4) return null
            return try {
                Expense(LocalDate.parse(parts[0], DATE_FMT), parts[1].toDouble(), parts[2], parts.subList(3, parts.size).joinToString(","))
            } catch (e: Exception) {
                null
            }
        }
    }
}

fun readExpenses(): MutableList<Expense> {
    val file = File(CSV_FILE)
    if (!file.exists()) return mutableListOf()
    return file.readLines().mapNotNull { Expense.fromCsv(it) }.toMutableList()
}

fun saveExpenses(list: List<Expense>) {
    val file = File(CSV_FILE)
    file.writeText(list.joinToString("\n") { it.toCsv() })
}

fun prompt(msg: String): String {
    print(msg)
    return readLine()?.trim() ?: ""
}

fun parseDateOrToday(input: String): LocalDate {
    return try {
        if (input.isBlank()) LocalDate.now() else LocalDate.parse(input, DATE_FMT)
    } catch (e: DateTimeParseException) {
        println("Μη έγκυρη ημερομηνία — χρησιμοποιείται η σημερινή.")
        LocalDate.now()
    }
}

fun addExpense(expenses: MutableList<Expense>) {
    println("--- Προσθήκη εξόδου ---")
    val date = parseDateOrToday(prompt("Ημερομηνία (YYYY-MM-DD) [κενό=σήμερα]: "))
    val amountStr = prompt("Ποσό (π.χ. 12.50): ")
    val amount = amountStr.toDoubleOrNull()
    if (amount == null) {
        println("Μη έγκυρο ποσό — ακύρωση.")
        return
    }
    val category = prompt("Κατηγορία (π.χ. Φαγητό, Μετακίνηση): ").ifBlank { "Άλλη" }
    val note = prompt("Σημείωση (προαιρετικό): ")
    val e = Expense(date, amount, category, note)
    expenses.add(e)
    saveExpenses(expenses)
    println("Προστέθηκε: \$e")
}

fun listExpenses(expenses: List<Expense>) {
    if (expenses.isEmpty()) {
        println("Δεν υπάρχουν καταχωρήσεις.")
        return
    }
    println("--- Λίστα εξόδων (παλαιότερα -> νεότερα) ---")
    expenses.sortedBy { it.date }.forEachIndexed { i, e ->
        println("${i + 1}. ${e.date} | ${"%.2f".format(e.amount)}€ | ${e.category} | ${e.note}")
    }
}

fun summaryByCategory(expenses: List<Expense>) {
    if (expenses.isEmpty()) {
        println("Δεν υπάρχουν δεδομένα για σύνοψη.")
        return
    }
    println("--- Σύνοψη ανά κατηγορία ---")
    val map = expenses.groupBy { it.category }.mapValues { entry -> entry.value.sumOf { it.amount } }
    map.entries.sortedByDescending { it.value }.forEach { (cat, sum) ->
        println("$cat: ${"%.2f".format(sum)}€")
    }
}

fun summaryByMonth(expenses: List<Expense>) {
    if (expenses.isEmpty()) {
        println("Δεν υπάρχουν δεδομένα για σύνοψη.")
        return
    }
    println("--- Σύνοψη ανά μήνα ---")
    val map = expenses.groupBy { it.date.withDayOfMonth(1) }.mapValues { entry -> entry.value.sumOf { it.amount } }
    map.entries.sortedByDescending { it.key }.forEach { (monthStart, sum) ->
        println("${monthStart.month} ${monthStart.year}: ${"%.2f".format(sum)}€")
    }
}

fun importCsv(expenses: MutableList<Expense>) {
    val path = prompt("Μονοπάτι αρχείου CSV προς εισαγωγή: ").ifBlank { return }
    val file = File(path)
    if (!file.exists()) { println("Το αρχείο δεν βρέθηκε."); return }
    val imported = file.readLines().mapNotNull { Expense.fromCsv(it) }
    expenses.addAll(imported)
    saveExpenses(expenses)
    println("Εισήχθησαν ${imported.size} καταχωρήσεις.")
}

fun exportCsv(expenses: List<Expense>) {
    val path = prompt("Αποθήκευση ως (μονοπάτι) [κενό=expenses_export.csv]: ").ifBlank { "expenses_export.csv" }
    val file = File(path)
    file.writeText(expenses.joinToString("\n") { it.toCsv() })
    println("Εξαγωγή ολοκληρώθηκε -> ${file.absolutePath}")
}

fun main() {
    val expenses = readExpenses()
    loop@ while (true) {
        println("\n=== ExpenseTracker ===")
        println("1) Προσθήκη εξόδου")
        println("2) Εμφάνιση λίστας")
        println("3) Σύνοψη ανά κατηγορία")
        println("4) Σύνοψη ανά μήνα")
        println("5) Εισαγωγή CSV")
        println("6) Εξαγωγή CSV")
        println("0) Έξοδος")
        when (prompt("Επιλογή: ")) {
            "1" -> addExpense(expenses)
            "2" -> listExpenses(expenses)
            "3" -> summaryByCategory(expenses)
            "4" -> summaryByMonth(expenses)
            "5" -> importCsv(expenses)
            "6" -> exportCsv(expenses)
            "0" -> { println("Αντίο!"); break@loop }
            else -> println("Μη έγκυρη επιλογή.")
        }
    }
}
