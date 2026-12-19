package com.tmwidgets.app.data

import android.content.Context
import android.content.SharedPreferences
import com.tmwidgets.app.model.TodoItem
import com.tmwidgets.app.model.TodoSnapshot
import org.json.JSONArray
import org.json.JSONObject

class TodoStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getTasks(): List<TodoItem> {
        if (!prefs.contains(KEY_TASKS)) {
            val isRu = AppLanguageStore.isRussian(appContext)
            val seed = if (isRu) {
                listOf(
                    TodoItem(id = 1L, text = "git pull origin main", done = true),
                    TodoItem(id = 2L, text = "Настроить тему терминала", done = false),
                    TodoItem(id = 3L, text = "Добавить свою задачу (+)", done = false)
                )
            } else {
                listOf(
                    TodoItem(id = 1L, text = "git pull origin main", done = true),
                    TodoItem(id = 2L, text = "Pick a terminal theme", done = false),
                    TodoItem(id = 3L, text = "Add your first task (+)", done = false)
                )
            }
            saveTasks(seed)
            return seed
        }
        val raw = prefs.getString(KEY_TASKS, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        TodoItem(
                            id = obj.getLong("id"),
                            text = obj.getString("text"),
                            done = obj.optBoolean("done", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun getSnapshot(): TodoSnapshot {
        val list = getTasks()
        return TodoSnapshot(
            items = list,
            totalCount = list.size,
            doneCount = list.count { it.done }
        )
    }

    fun addTask(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val current = getTasks().toMutableList()
        val nextId = (current.maxOfOrNull { it.id } ?: 0L) + 1L
        current.add(TodoItem(id = nextId, text = trimmed.take(64), done = false))
        saveTasks(current)
    }

    fun toggleTask(id: Long) {
        val updated = getTasks().map { item ->
            if (item.id == id) item.copy(done = !item.done) else item
        }
        saveTasks(updated)
    }

    fun toggleFirstPending(): Boolean {
        val list = getTasks().toMutableList()
        val idx = list.indexOfFirst { !it.done }
        if (idx < 0) return false
        list[idx] = list[idx].copy(done = true)
        saveTasks(list)
        return true
    }

    fun deleteTask(id: Long) {
        saveTasks(getTasks().filterNot { it.id == id })
    }

    fun clearCompleted() {
        saveTasks(getTasks().filterNot { it.done })
    }

    private fun saveTasks(items: List<TodoItem>) {
        val arr = JSONArray()
        for (item in items) {
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("text", item.text)
                    put("done", item.done)
                }
            )
        }
        prefs.edit().putString(KEY_TASKS, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "tmwidgets_todo_prefs"
        private const val KEY_TASKS = "tasks_json"
    }
}
