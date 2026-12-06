package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.repository.FinanceDataSource

/**
 * Factory for creating an instance of [ExpenseTrackerViewModel] scoped to the signed-in user.
 */
class ExpenseTrackerViewModelFactory(
    private val userId: String,
    private val accountDisplayName: String,
    private val accountEmail: String,
    private val repository: FinanceDataSource
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ExpenseTrackerViewModel::class.java)) {
            return ExpenseTrackerViewModel(
                currentUserId = userId,
                accountDisplayName = accountDisplayName,
                accountEmail = accountEmail,
                repository = repository
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
