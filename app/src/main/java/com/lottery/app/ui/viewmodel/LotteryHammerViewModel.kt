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

sealed class LotteryHammerUiState {
    object Loading : LotteryHammerUiState()
    data class Success(
        val prizes: List<Prize>,
        val lotteryType: LotteryType?
    ) : LotteryHammerUiState()
    data class Error(val message: String) : LotteryHammerUiState()
}

@HiltViewModel
class LotteryHammerViewModel @Inject constructor(
    private val lotteryRepository: LotteryRepository,
    private val userPreferences: UserPreferences
) : ViewModel() {
    
    private val _uiState = MutableStateFlow<LotteryHammerUiState>(LotteryHammerUiState.Loading)
    val uiState: StateFlow<LotteryHammerUiState> = _uiState.asStateFlow()
    
    private val _spinResult = MutableStateFlow<SpinResult>(SpinResult.Idle)
    val spinResult: StateFlow<SpinResult> = _spinResult.asStateFlow()
    
    private val _user = MutableStateFlow<User?>(null)
    val user: StateFlow<User?> = _user.asStateFlow()
    
    private val _isSpinning = MutableStateFlow(false)
    val isSpinning: StateFlow<Boolean> = _isSpinning.asStateFlow()
    
    private val _selectedEggIndex = MutableStateFlow(-1)
    val selectedEggIndex: StateFlow<Int> = _selectedEggIndex.asStateFlow()
    
    private val _crackedEggs = MutableStateFlow<Set<Int>>(emptySet())
    val crackedEggs: StateFlow<Set<Int>> = _crackedEggs.asStateFlow()
    
    private val _shakingIndex = MutableStateFlow(-1)
    val shakingIndex: StateFlow<Int> = _shakingIndex.asStateFlow()
    
    private val _hammerIndex = MutableStateFlow(-1)
    val hammerIndex: StateFlow<Int> = _hammerIndex.asStateFlow()
    
    private val _highlightEggIndex = MutableStateFlow(-1)
    val highlightEggIndex: StateFlow<Int> = _highlightEggIndex.asStateFlow()
    
    private val _winningPrizeId = MutableStateFlow(0)
    val winningPrizeId: StateFlow<Int> = _winningPrizeId.asStateFlow()
    
    private val _eggPositions = MutableStateFlow<List<Int>>(emptyList())
    val eggPositions: StateFlow<List<Int>> = _eggPositions.asStateFlow()
    
    private val _showingPrizes = MutableStateFlow(false)
    val showingPrizes: StateFlow<Boolean> = _showingPrizes.asStateFlow()
    
    var currentLotteryType: LotteryType? = null
    private var currentWinningIndex: Int = -1
    
    fun setLotteryType(lotteryType: LotteryType?) {
        currentLotteryType = lotteryType
    }
    
    fun loadData() {
        viewModelScope.launch {
            _uiState.value = LotteryHammerUiState.Loading
            
            val currentUser = userPreferences.userFlow.firstOrNull()
            _user.value = currentUser
            
            val prizesResult = lotteryRepository.getPrizes()
            
            when (prizesResult) {
                is com.lottery.app.data.repository.Result.Success -> {
                    shuffleEggs(prizesResult.data)
                    _uiState.value = LotteryHammerUiState.Success(
                        prizes = prizesResult.data,
                        lotteryType = currentLotteryType
                    )
                }
                is com.lottery.app.data.repository.Result.Error -> {
                    _uiState.value = LotteryHammerUiState.Error(prizesResult.message)
                }
                is com.lottery.app.data.repository.Result.Loading -> {
                }
            }
        }
    }
    
    private fun shuffleEggs(prizes: List<Prize>) {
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
        
        _eggPositions.value = positions
        _selectedEggIndex.value = -1
        _crackedEggs.value = emptySet()
        _highlightEggIndex.value = -1
        _shakingIndex.value = -1
        _hammerIndex.value = -1
        _winningPrizeId.value = 0
        _showingPrizes.value = false
    }
    
    fun selectEgg(index: Int) {
        viewModelScope.launch {
            if (_isSpinning.value) return@launch
            if (_crackedEggs.value.contains(index)) return@launch
            if (_selectedEggIndex.value != -1) return@launch
            
            _selectedEggIndex.value = index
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
            
            val successState = _uiState.value as? LotteryHammerUiState.Success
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
                
                ensureWinningPrizeInSelectedEgg(prizes, result.data.prizeId)
                
                startCrackAnimation(prizes)
                
                delay(2500)
                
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
                    ensureWinningPrizeInSelectedEgg(prizes, firstPrize.prizeId)
                }
                
                startCrackAnimation(prizes)
                
                delay(2500)
                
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
    
    private fun ensureWinningPrizeInSelectedEgg(prizes: List<Prize>, winningPrizeId: Int?) {
        if (winningPrizeId == null || _selectedEggIndex.value == -1) return
        
        val winningPrizeIndex = prizes.indexOfFirst { it.id == winningPrizeId }
        if (winningPrizeIndex == -1) return
        
        val positions = _eggPositions.value.toMutableList()
        val selectedEggPrizeIndex = positions[_selectedEggIndex.value]
        
        if (selectedEggPrizeIndex != winningPrizeIndex) {
            var swapIndex = -1
            for (i in positions.indices) {
                if (positions[i] == winningPrizeIndex) {
                    swapIndex = i
                    break
                }
            }
            
            if (swapIndex >= 0 && swapIndex != _selectedEggIndex.value) {
                val temp = positions[_selectedEggIndex.value]
                positions[_selectedEggIndex.value] = winningPrizeIndex
                positions[swapIndex] = temp
                _eggPositions.value = positions
            }
        }
    }
    
    private suspend fun startCrackAnimation(prizes: List<Prize>) {
        if (_selectedEggIndex.value == -1) return
        
        _highlightEggIndex.value = _selectedEggIndex.value
        _hammerIndex.value = _selectedEggIndex.value
        _shakingIndex.value = _selectedEggIndex.value
        
        delay(600)
        
        val cracked = _crackedEggs.value.toMutableSet()
        cracked.add(_selectedEggIndex.value)
        _crackedEggs.value = cracked
        _hammerIndex.value = -1
        _shakingIndex.value = -1
        
        delay(200)
        _showingPrizes.value = true
        
        val remainingIndices = (0 until 6).filter { it != _selectedEggIndex.value }
        
        var delay = 400L
        remainingIndices.forEachIndexed { i, idx ->
            delay(delay)
            if (!_crackedEggs.value.contains(idx)) {
                val updated = _crackedEggs.value.toMutableSet()
                updated.add(idx)
                _crackedEggs.value = updated
            }
            
            if (i == remainingIndices.size - 1) {
                delay(600)
            }
            delay += 250L
        }
    }
    
    fun resetGame() {
        val successState = _uiState.value as? LotteryHammerUiState.Success
        val prizes = successState?.prizes ?: emptyList()
        if (prizes.isNotEmpty()) {
            shuffleEggs(prizes)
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
