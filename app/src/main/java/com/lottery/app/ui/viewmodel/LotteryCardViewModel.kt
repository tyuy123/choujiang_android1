package com.lottery.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lottery.app.data.local.UserPreferences
import com.lottery.app.data.model.BatchLotteryResult
import com.lottery.app.data.model.LotteryResult
import com.lottery.app.data.model.LotteryType
import com.lottery.app.data.model.Prize
import com.lottery.app.data.model.User
import com.lottery.app.data.repository.LotteryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class LotteryCardUiState {
    object Loading : LotteryCardUiState()
    data class Success(
        val prizes: List<Prize>,
        val lotteryType: LotteryType?
    ) : LotteryCardUiState()
    data class Error(val message: String) : LotteryCardUiState()
}

@HiltViewModel
class LotteryCardViewModel @Inject constructor(
    private val lotteryRepository: LotteryRepository,
    private val userPreferences: UserPreferences
) : ViewModel() {
    
    private val _uiState = MutableStateFlow<LotteryCardUiState>(LotteryCardUiState.Loading)
    val uiState: StateFlow<LotteryCardUiState> = _uiState.asStateFlow()
    
    private val _spinResult = MutableStateFlow<SpinResult>(SpinResult.Idle)
    val spinResult: StateFlow<SpinResult> = _spinResult.asStateFlow()
    
    private val _user = MutableStateFlow<User?>(null)
    val user: StateFlow<User?> = _user.asStateFlow()
    
    private val _isSpinning = MutableStateFlow(false)
    val isSpinning: StateFlow<Boolean> = _isSpinning.asStateFlow()
    
    private val _selectedCardIndex = MutableStateFlow(-1)
    val selectedCardIndex: StateFlow<Int> = _selectedCardIndex.asStateFlow()
    
    private val _flippedCards = MutableStateFlow<Set<Int>>(emptySet())
    val flippedCards: StateFlow<Set<Int>> = _flippedCards.asStateFlow()
    
    private val _winningPrizeId = MutableStateFlow(0)
    val winningPrizeId: StateFlow<Int> = _winningPrizeId.asStateFlow()
    
    private val _cardPositions = MutableStateFlow<List<Int>>(emptyList())
    val cardPositions: StateFlow<List<Int>> = _cardPositions.asStateFlow()
    
    var currentLotteryType: LotteryType? = null
    private var currentWinningIndex: Int = -1
    
    fun setLotteryType(lotteryType: LotteryType?) {
        currentLotteryType = lotteryType
    }
    
    fun loadData() {
        viewModelScope.launch {
            _uiState.value = LotteryCardUiState.Loading
            
            val currentUser = userPreferences.userFlow.firstOrNull()
            _user.value = currentUser
            
            val prizesResult = lotteryRepository.getPrizes()
            
            when (prizesResult) {
                is com.lottery.app.data.repository.Result.Success -> {
                    shuffleCards(prizesResult.data)
                    _uiState.value = LotteryCardUiState.Success(
                        prizes = prizesResult.data,
                        lotteryType = currentLotteryType
                    )
                }
                is com.lottery.app.data.repository.Result.Error -> {
                    _uiState.value = LotteryCardUiState.Error(prizesResult.message)
                }
                is com.lottery.app.data.repository.Result.Loading -> {
                }
            }
        }
    }
    
    private fun shuffleCards(prizes: List<Prize>) {
        val positions = mutableListOf<Int>()
        for (i in 0 until 6) {
            positions.add(i % prizes.size)
        }
        
        for (i in positions.size - 1 downTo 1) {
            val j = (Math.random() * (i + 1)).toInt()
            val temp = positions[i]
            positions[i] = positions[j]
            positions[j] = temp
        }
        
        _cardPositions.value = positions
        _selectedCardIndex.value = -1
        _flippedCards.value = emptySet()
        _winningPrizeId.value = 0
    }
    
    fun selectCard(index: Int) {
        viewModelScope.launch {
            if (_isSpinning.value) return@launch
            if (_flippedCards.value.contains(index)) return@launch
            if (_selectedCardIndex.value != -1) return@launch
            
            _selectedCardIndex.value = index
            startSpin(1)
        }
    }
    
    private fun startSpin(count: Int) {
        viewModelScope.launch {
            if (_isSpinning.value) return@launch
            
            val currentUser = userPreferences.userFlow.firstOrNull()
            val spinCost = currentLotteryType?.costPerSpin ?: 1000
            val totalCost = spinCost * count
            
            val availableLotteryCount = currentUser?.lotteryCount ?: 0
            val useCount = minOf(count, availableLotteryCount)
            val useDiamondsCount = count - useCount
            val requiredDiamonds = useDiamondsCount * spinCost
            
            if (useDiamondsCount > 0 && (currentUser?.diamonds ?: 0) < requiredDiamonds) {
                _spinResult.value = SpinResult.Error("钻石不足，需要 $requiredDiamonds 钻石")
                return@launch
            }
            
            _isSpinning.value = true
            _spinResult.value = SpinResult.Idle
            
            val successState = _uiState.value as? LotteryCardUiState.Success
            val prizes = successState?.prizes ?: emptyList()
            
            if (prizes.isEmpty()) {
                _isSpinning.value = false
                _spinResult.value = SpinResult.Error("暂无可用奖品")
                return@launch
            }
            
            try {
                if (count == 1) {
                    handleSingleSpin(prizes)
                } else {
                    handleBatchSpin(prizes, count)
                }
            } catch (e: Exception) {
                _isSpinning.value = false
                _spinResult.value = SpinResult.Error("抽奖失败: ${e.message}")
            }
        }
    }
    
    private suspend fun handleSingleSpin(prizes: List<Prize>) {
        val result = lotteryRepository.spinLottery(currentLotteryType?.id)
        
        when (result) {
            is com.lottery.app.data.repository.Result.Success -> {
                val prizeIndex = prizes.indexOfFirst { it.id == result.data.prizeId }
                val targetIndex = if (prizeIndex >= 0) prizeIndex else 0
                
                _winningPrizeId.value = result.data.prizeId ?: 0
                currentWinningIndex = targetIndex
                
                ensureWinningPrizeInSelectedCard(prizes, result.data.prizeId)
                
                startFlipAnimation(prizes)
                
                delay(2000)
                
                _isSpinning.value = false
                _spinResult.value = SpinResult.SingleSpin(
                    result = result.data,
                    prizeIndex = targetIndex
                )
                
                val updatedUser = userPreferences.userFlow.firstOrNull()
                _user.value = updatedUser
            }
            is com.lottery.app.data.repository.Result.Error -> {
                _isSpinning.value = false
                _spinResult.value = SpinResult.Error(result.message)
            }
            is com.lottery.app.data.repository.Result.Loading -> {
            }
        }
    }
    
    private suspend fun handleBatchSpin(prizes: List<Prize>, count: Int) {
        val result = lotteryRepository.batchSpinLottery(count, currentLotteryType?.id)
        
        when (result) {
            is com.lottery.app.data.repository.Result.Success -> {
                val firstPrize = result.data.prizes.firstOrNull()
                val firstPrizeIndex = firstPrize?.let { prize ->
                    prizes.indexOfFirst { it.id == prize.prizeId }
                } ?: 0
                
                val targetIndex = if (firstPrizeIndex >= 0) firstPrizeIndex else 0
                
                _winningPrizeId.value = firstPrize?.prizeId ?: 0
                currentWinningIndex = targetIndex
                
                if (firstPrize != null) {
                    ensureWinningPrizeInSelectedCard(prizes, firstPrize.prizeId)
                }
                
                startFlipAnimation(prizes)
                
                delay(2000)
                
                _isSpinning.value = false
                _spinResult.value = SpinResult.BatchSpin(
                    result = result.data,
                    firstPrizeIndex = targetIndex
                )
                
                val updatedUser = userPreferences.userFlow.firstOrNull()
                _user.value = updatedUser
            }
            is com.lottery.app.data.repository.Result.Error -> {
                _isSpinning.value = false
                _spinResult.value = SpinResult.Error(result.message)
            }
            is com.lottery.app.data.repository.Result.Loading -> {
            }
        }
    }
    
    private fun ensureWinningPrizeInSelectedCard(prizes: List<Prize>, winningPrizeId: Int?) {
        if (winningPrizeId == null || _selectedCardIndex.value == -1) return
        
        val winningPrizeIndex = prizes.indexOfFirst { it.id == winningPrizeId }
        if (winningPrizeIndex == -1) return
        
        val positions = _cardPositions.value.toMutableList()
        val selectedCardPrizeIndex = positions[_selectedCardIndex.value]
        
        if (selectedCardPrizeIndex != winningPrizeIndex) {
            var swapIndex = -1
            for (i in positions.indices) {
                if (positions[i] == winningPrizeIndex) {
                    swapIndex = i
                    break
                }
            }
            
            if (swapIndex >= 0 && swapIndex != _selectedCardIndex.value) {
                val temp = positions[_selectedCardIndex.value]
                positions[_selectedCardIndex.value] = winningPrizeIndex
                positions[swapIndex] = temp
                _cardPositions.value = positions
            }
        }
    }
    
    private suspend fun startFlipAnimation(prizes: List<Prize>) {
        val allIndices = (0 until 6).toList()
        val flipped = mutableSetOf<Int>()
        
        var delay = 0L
        allIndices.forEach { idx ->
            delay(200)
            if (!flipped.contains(idx)) {
                flipped.add(idx)
                _flippedCards.value = flipped.toSet()
            }
            delay += 200
        }
    }
    
    fun resetGame() {
        val successState = _uiState.value as? LotteryCardUiState.Success
        val prizes = successState?.prizes ?: emptyList()
        if (prizes.isNotEmpty()) {
            shuffleCards(prizes)
        }
    }
    
    fun resetSpinResult() {
        _spinResult.value = SpinResult.Idle
    }
    
    fun refreshUserInfo() {
        viewModelScope.launch {
            val updatedUser = userPreferences.userFlow.firstOrNull()
            _user.value = updatedUser
        }
    }
}
