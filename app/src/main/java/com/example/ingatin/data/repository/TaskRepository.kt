package com.example.ingatin.data.repository

import com.example.ingatin.data.model.Task
import com.google.firebase.database.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class TaskRepository {
    private val dbRef: DatabaseReference = FirebaseDatabase
        .getInstance("https://ingatin-ad82c-default-rtdb.asia-southeast1.firebasedatabase.app")
        .getReference("tasks")

    fun getTasks(): Flow<List<Task>> = callbackFlow {
        val currentTasks = mutableListOf<Task>()

        val listener = object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                val task = snapshot.getValue(Task::class.java)?.copy(id = snapshot.key ?: "")
                if (task != null && currentTasks.none { it.id == task.id }) {
                    currentTasks.add(task)
                    trySend(currentTasks.sortedByDescending { it.timestamp })
                }
            }

            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {
                val updated = snapshot.getValue(Task::class.java)?.copy(id = snapshot.key ?: "")
                updated?.let {
                    val index = currentTasks.indexOfFirst { it.id == updated.id }
                    if (index != -1) {
                        currentTasks[index] = updated
                        trySend(currentTasks.sortedByDescending { it.timestamp })
                    }
                }
            }

            override fun onChildRemoved(snapshot: DataSnapshot) {
                val removedId = snapshot.key
                currentTasks.removeAll { it.id == removedId }
                trySend(currentTasks.sortedByDescending { it.timestamp })
            }

            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) {}
            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }

        dbRef.addChildEventListener(listener)
        awaitClose { dbRef.removeEventListener(listener) }
    }



    // Tambah data baru
    fun addTask(task: Task, onComplete: (Boolean) -> Unit) {
        val newId = dbRef.push().key ?: return onComplete(false)
        val newTask = task.copy(id = newId)
        dbRef.child(newId).setValue(newTask)
            .addOnSuccessListener {
                onComplete(true)
            }
            .addOnFailureListener {
                onComplete(false)
            }
    }


    // Update keseluruhan task (edit judul/waktu)
    fun updateTask(task: Task, onComplete: (Boolean) -> Unit) {
        dbRef.child(task.id).setValue(task)
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { onComplete(false) }
    }

    // Update status checkbox
    fun updateTaskCompletion(taskId: String, isCompleted: Boolean, onComplete: (Boolean) -> Unit) {
        dbRef.child(taskId).child("isCompleted").setValue(isCompleted)
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { onComplete(false) }
    }

    // Hapus task
    fun deleteTask(taskId: String, onComplete: (Boolean) -> Unit) {
        dbRef.child(taskId).removeValue()
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { onComplete(false) }
    }
}
