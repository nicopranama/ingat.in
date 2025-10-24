package com.example.ingatin.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ingatin.data.model.Task
import com.example.ingatin.data.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class TaskViewModel(
    private val repository: TaskRepository = TaskRepository()
) : ViewModel() {

    private val _tasks = MutableStateFlow<List<Task>>(emptyList())
    val tasks: StateFlow<List<Task>> = _tasks.asStateFlow()

    init {
        viewModelScope.launch {
            repository.getTasks().collect { taskList ->
                _tasks.value = taskList
            }
        }
    }

    fun addTask(title: String, dateTime: String) {
        val task = Task(
            title = title,
            dateTime = dateTime,
            timestamp = System.currentTimeMillis()
        )
        repository.addTask(task) { success ->
            if (success) {
                println("Task berhasil ditambahkan ke Firebase")
            } else {
                println("Gagal menambahkan task ke Firebase")
            }
        }
    }

    fun updateTaskDetails(task: Task) {
        repository.updateTask(task) { }
    }

    fun toggleTaskCompletion(task: Task) {
        val newStatus = !task.isCompleted
        _tasks.value = _tasks.value.map {
            if (it.id == task.id) it.copy(isCompleted = newStatus) else it
        }

        repository.updateTaskCompletion(task.id, newStatus) { success ->
            if (!success) {
                _tasks.value = _tasks.value.map {
                    if (it.id == task.id) it.copy(isCompleted = !newStatus) else it
                }
            }
        }
    }




    fun deleteTask(taskId: String) {
        repository.deleteTask(taskId) { }
    }
}