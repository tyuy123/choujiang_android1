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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class LotterySlotUiState {
    object Loading : LotterySlotUiState()
    data class Success(
        val prizes: List<Prize>,
        val lotteryType: LotteryType?
    ) : LotterySlotUiState()
    data class Error(val message: String) : LotterySlotUiState()
}

@HiltViewModel
class LotterySlotViewModel @Inject constructor(
    private val lotteryRepository: LotteryRepository,
    private val userPreferences: UserPreferences
) : ViewModel() {
    
    private val _uiState = MutableStateFlow<LotterySlotUiState>(LotterySlotUiState.Loading)
    val uiState: StateFlow<LotterySlotUiState> = _uiState.asStateFlow()
    
    private val _spinResult = MutableStateFlow<SpinResult>(SpinResult.Idle)
    val spinResult: StateFlow<SpinResult> = _spinResult.asStateFlow()
    
    private val _user = MutableStateFlow<User?>(null)
    val user: StateFlow<User?> = _user.asStateFlow()
    
    private val _isSpinning = MutableStateFlow(false)
    val isSpinning: StateFlow<Boolean> = _isSpinning.asStateFlow()
    
    private val _winningIndex = MutableStateFlow(-1)
    val winningIndex: StateFlow<Int> = _winningIndex.asStateFlow()
    
    private val _reel0Position = MutableStateFlow(0f)
    val reel0Position: StateFlow<Float> = _reel0Position.asStateFlow()
    
    private val _reel1Position = MutableStateFlow(0f)
    val reel1Position: StateFlow<Float> = _reel1Position.asStateFlow()
    
    private val _reel2Position = MutableStateFlow(0f)
    val reel2Position: StateFlow<Float> = _reel2Position.asStateFlow()
    
    var currentLotteryType: LotteryType? = null
    
    fun setLotteryType(lotteryType: LotteryType?) {
        currentLotteryType = lotteryType
    }
    
    fun loadData() {
        viewModelScope.launch {
            _uiState.value = LotterySlotUiState.Loading
            
            val currentUser = userPreferences.userFlow.firstOrNull()
            _user.value = currentUser
            
            val prizesResult = lotteryRepository.getPrizes()
            
            when (prizesResult) {
                is com.lottery.app.data.repository.Result.Success -> {
                    _uiState.value = LotterySlotUiState.Success(
                        prizes = prizesResult.data,
                        lotteryType = currentLotteryType
                    )
                }
                is com.lottery.app.data.repository.Result.Error -> {
                    _uiState.value = LotterySlotUiState.Error(prizesResult.message)
                }
                is com.lottery.app.data.repository.Result.Loading -> {
                }
            }
        }
    }
    
    fun startSpin(count: Int) {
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
            _winningIndex.value = -1
            
            val successState = _uiState.value as? LotterySlotUiState.Success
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
                
                _winningIndex.value = targetIndex
                startReelAnimation(prizes, targetIndex)
                
                kotlinx.coroutines.delay(4500)
                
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
                
                _winningIndex.value = targetIndex
                startReelAnimation(prizes, targetIndex)
                
                kotlinx.coroutines.delay(4500)
                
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
    
    private suspend fun startReelAnimation(prizes: List<Prize>, targetIndex: Int) {
        val itemHeight = 100f
        val totalItems = prizes.size * 5
        
        _reel0Position.value = 0f
        _reel1Position.value = 0f
        _reel2Position.value = 0f
        
        val totalSpins = 15
        val totalDistance = totalSpins * itemHeight * prizes.size
        
        val targetOffset = targetIndex * itemHeight
        
        var currentPos0 = 0f
        var currentPos1 = 0f
        var currentPos2 = 0f
        
        val steps = 100
        val delayMs = 30L
        
        val speed0 = totalDistance / steps
        val speed1 = totalDistance / steps * 0.9f
        val speed2 = totalDistance / steps * 0.8f
        
        for (i in 0 until steps) {
            val progress = i.toFloat() / steps
            
            val slowdownStart = 0.7f
            val slowdownFactor = if (progress > slowdownStart) {
                1f - (progress - slowdownStart) / (1f - slowdownStart)
            } else {
                1f
            }
            
            if (i < steps * 0.75f) {
                currentPos0 = (currentPos0 + speed0 * slowdownFactor) % (totalItems * itemHeight)
                _reel0Position.value = currentPos0
            }
            
            if (i < steps * 0.85f) {
                currentPos1 = (currentPos1 + speed1 * slowdownFactor) % (totalItems * itemHeight)
                _reel1Position.value = currentPos1
            }
            
            if (i < steps * 0.95f) {
                currentPos2 = (currentPos2 + speed2 * slowdownFactor) % (totalItems * itemHeight)
                _reel2Position.value = currentPos2
            }
            
            kotlinx.coroutines.delay(delayMs)
        }
        
        val finalOffset = targetOffset + prizes.size * 2 * itemHeight
        _reel0Position.value = finalOffset
        kotlinx.coroutines.delay(150)
        _reel1Position.value = finalOffset
        kotlinx.coroutines.delay(150)
        _reel2Position.value = finalOffset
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
