package com.emmanuelyator.mydistro.feature.customer.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emmanuelyator.mydistro.core.common.DataResult
import com.emmanuelyator.mydistro.core.model.Order
import com.emmanuelyator.mydistro.feature.customer.domain.OrderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CustomerOrdersUiState(
    val orders: List<Order> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null
)

@HiltViewModel
class CustomerOrdersViewModel @Inject constructor(
    private val orderRepository: OrderRepository
) : ViewModel() {

    private val loading = MutableStateFlow(true)
    private val error = MutableStateFlow<String?>(null)

    val uiState: StateFlow<CustomerOrdersUiState> = combine(
        orderRepository.observeOrders(),
        loading,
        error
    ) { orders, isLoading, err ->
        CustomerOrdersUiState(orders = orders, isLoading = isLoading, error = err)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CustomerOrdersUiState())

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            loading.value = true
            error.value = null
            when (val result = orderRepository.refreshOrders()) {
                is DataResult.Success -> Unit
                is DataResult.Failure -> error.value = result.error.message
            }
            loading.value = false
        }
    }
}
