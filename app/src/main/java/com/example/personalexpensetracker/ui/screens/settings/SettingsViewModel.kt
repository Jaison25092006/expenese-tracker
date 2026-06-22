package com.example.personalexpensetracker.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.personalexpensetracker.data.local.entity.Category
import com.example.personalexpensetracker.data.local.entity.Transaction
import com.example.personalexpensetracker.data.model.TransactionType
import com.example.personalexpensetracker.data.preferences.ThemePreference
import com.example.personalexpensetracker.data.preferences.UserPreferencesRepository
import com.example.personalexpensetracker.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

data class SettingsUiState(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val currencyCode: String = "USD",
    val currencySymbol: String = "$"
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val repository: TransactionRepository
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.darkModePreference,
        preferencesRepository.currencyCode,
        preferencesRepository.currencySymbol
    ) { theme, currCode, currSymbol ->
        SettingsUiState(
            themePreference = theme,
            currencyCode = currCode,
            currencySymbol = currSymbol
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun setThemePreference(preference: ThemePreference) {
        viewModelScope.launch {
            preferencesRepository.setDarkMode(preference)
        }
    }

    fun setCurrency(code: String, symbol: String) {
        viewModelScope.launch {
            preferencesRepository.setCurrency(code, symbol)
        }
    }

    fun exportBackupJson(): String {
        val categoriesList = repository.allCategories.value
        val transactionsList = repository.allTransactions.value

        val rootJson = JSONObject()

        val categoriesArray = JSONArray()
        categoriesList.forEach { cat ->
            val catJson = JSONObject().apply {
                put("name", cat.name)
                put("icon", cat.icon)
                put("color", cat.color)
            }
            categoriesArray.put(catJson)
        }
        rootJson.put("categories", categoriesArray)

        val transactionsArray = JSONArray()
        transactionsList.forEach { txRelation ->
            val tx = txRelation.transaction
            val cat = txRelation.category
            val txJson = JSONObject().apply {
                put("title", tx.title)
                put("amount", tx.amount)
                put("transactionType", tx.transactionType.name)
                put("date", tx.date)
                put("note", tx.note)
                put("categoryName", cat.name)
            }
            transactionsArray.put(txJson)
        }
        rootJson.put("transactions", transactionsArray)

        return rootJson.toString(4)
    }

    fun restoreBackup(jsonString: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val rootJson = JSONObject(jsonString)
                val categoriesArray = rootJson.optJSONArray("categories") ?: JSONArray()
                val transactionsArray = rootJson.optJSONArray("transactions") ?: JSONArray()

                // Delete current records
                val categories = repository.allCategories.value
                categories.forEach { repository.deleteCategory(it) }

                val transactions = repository.allTransactions.value
                transactions.forEach { repository.deleteTransaction(it.transaction) }

                // Insert categories and map names to new generated database IDs
                val nameToIdMap = mutableMapOf<String, Long>()
                for (i in 0 until categoriesArray.length()) {
                    val catJson = categoriesArray.getJSONObject(i)
                    val name = catJson.getString("name")
                    val icon = catJson.getString("icon")
                    val color = catJson.getString("color")

                    val category = Category(name = name, icon = icon, color = color)
                    val newId = repository.insertCategory(category)
                    nameToIdMap[name] = newId
                }

                // Insert transactions
                for (i in 0 until transactionsArray.length()) {
                    val txJson = transactionsArray.getJSONObject(i)
                    val title = txJson.getString("title")
                    val amount = txJson.getDouble("amount")
                    val transactionType = TransactionType.valueOf(txJson.getString("transactionType"))
                    val date = txJson.getLong("date")
                    val note = txJson.optString("note", "")
                    val categoryName = txJson.getString("categoryName")

                    val categoryId = nameToIdMap[categoryName]
                    if (categoryId != null) {
                        val transaction = Transaction(
                            title = title,
                            amount = amount,
                            categoryId = categoryId,
                            transactionType = transactionType,
                            date = date,
                            note = note
                        )
                        repository.insertTransaction(transaction)
                    }
                }

                onSuccess()
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Invalid backup file format")
            }
        }
    }

    fun exportCsvData(): String {
        val transactionsList = repository.allTransactions.value
        val csv = StringBuilder()
        csv.append("Date,Title,Amount,Type,Category,Note\n")

        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        transactionsList.forEach { relation ->
            val tx = relation.transaction
            val cat = relation.category

            val title = escapeCsv(tx.title)
            val note = escapeCsv(tx.note)
            val dateStr = sdf.format(Date(tx.date))

            csv.append("$dateStr,$title,${tx.amount},${tx.transactionType.name},${cat.name},$note\n")
        }
        return csv.toString()
    }

    private fun escapeCsv(value: String): String {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            val cleanValue = value.replace("\"", "\"\"")
            return "\"$cleanValue\""
        }
        return value
    }

    fun deleteAllData(onSuccess: () -> Unit) {
        viewModelScope.launch {
            val categories = repository.allCategories.value
            categories.forEach { repository.deleteCategory(it) }

            val transactions = repository.allTransactions.value
            transactions.forEach { repository.deleteTransaction(it.transaction) }

            // Re-populate default categories
            val defaults = listOf(
                Category(name = "Food & Dining", icon = "🍽️", color = "#FF9500"),
                Category(name = "Transport", icon = "🚗", color = "#007AFF"),
                Category(name = "Shopping", icon = "🛍️", color = "#FF2D55"),
                Category(name = "Bills & Utilities", icon = "🧾", color = "#AF52DE"),
                Category(name = "Health & Fitness", icon = "💊", color = "#4CD964"),
                Category(name = "Entertainment", icon = "🎬", color = "#FFCC00"),
                Category(name = "Education", icon = "📚", color = "#5856D6"),
                Category(name = "Travel", icon = "✈️", color = "#5AC8FA"),
                Category(name = "Salary", icon = "💼", color = "#34C759"),
                Category(name = "Investment", icon = "📈", color = "#1D2A44"),
                Category(name = "Freelance", icon = "💻", color = "#8E8E93"),
                Category(name = "Other", icon = "💰", color = "#FF3B30")
            )
            defaults.forEach { repository.insertCategory(it) }

            onSuccess()
        }
    }
}
