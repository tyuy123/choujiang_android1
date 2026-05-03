package com.lottery.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lottery.app.data.model.BatchLotteryPrize
import com.lottery.app.data.model.LotteryType
import com.lottery.app.data.model.Prize
import com.lottery.app.ui.theme.ErrorRed
import com.lottery.app.ui.theme.Gold
import com.lottery.app.ui.theme.GoldDark
import com.lottery.app.ui.theme.PurpleDark
import com.lottery.app.ui.theme.PurpleDarker
import com.lottery.app.ui.theme.PurpleLight
import com.lottery.app.ui.theme.SuccessGreen
import com.lottery.app.ui.theme.TextPrimary
import com.lottery.app.ui.theme.TextSecondary
import com.lottery.app.ui.viewmodel.LotteryHammerUiState
import com.lottery.app.ui.viewmodel.LotteryHammerViewModel
import com.lottery.app.ui.viewmodel.SpinResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LotteryHammerScreen(
    lotteryType: LotteryType? = null,
    onNavigateBack: () -> Unit,
    viewModel: LotteryHammerViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val spinResult by viewModel.spinResult.collectAsStateWithLifecycle()
    val user by viewModel.user.collectAsStateWithLifecycle()
    val isSpinning by viewModel.isSpinning.collectAsStateWithLifecycle()
    val selectedEggIndex by viewModel.selectedEggIndex.collectAsStateWithLifecycle()
    val crackedEggs by viewModel.crackedEggs.collectAsStateWithLifecycle()
    val shakingIndex by viewModel.shakingIndex.collectAsStateWithLifecycle()
    val hammerIndex by viewModel.hammerIndex.collectAsStateWithLifecycle()
    val highlightEggIndex by viewModel.highlightEggIndex.collectAsStateWithLifecycle()
    val winningPrizeId by viewModel.winningPrizeId.collectAsStateWithLifecycle()
    val eggPositions by viewModel.eggPositions.collectAsStateWithLifecycle()
    val showingPrizes by viewModel.showingPrizes.collectAsStateWithLifecycle()
    
    var showSingleResult by remember { mutableStateOf(false) }
    var showBatchResult by remember { mutableStateOf(false) }
    var singleResultPrize by remember { mutableStateOf<Prize?>(null) }
    var singleResultData by remember { mutableStateOf<com.lottery.app.data.model.LotteryResult?>(null) }
    var batchResultData by remember { mutableStateOf<com.lottery.app.data.model.BatchLotteryResult?>(null) }
    var showError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    
    LaunchedEffect(lotteryType) {
        viewModel.setLotteryType(lotteryType)
        viewModel.loadData()
    }
    
    LaunchedEffect(spinResult) {
        when (val result = spinResult) {
            is SpinResult.SingleSpin -> {
                val successState = uiState as? LotteryHammerUiState.Success
                val prizes = successState?.prizes ?: emptyList()
                singleResultPrize = prizes.getOrNull(result.prizeIndex)
                singleResultData = result.result
                showSingleResult = true
                viewModel.resetSpinResult()
            }
            is SpinResult.BatchSpin -> {
                batchResultData = result.result
                showBatchResult = true
                viewModel.resetSpinResult()
            }
            is SpinResult.Error -> {
                errorMessage = result.message
                showError = true
                viewModel.resetSpinResult()
            }
            else -> {}
        }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = lotteryType?.name ?: "砸金蛋",
                        color = Gold,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                            tint = Gold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PurpleDark
                ),
                actions = {
                    if (user != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            if ((user?.lotteryCount ?: 0) > 0) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = SuccessGreen.copy(alpha = 0.3f),
                                    contentColor = SuccessGreen
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "🎁",
                                            fontSize = 12.sp
                                        )
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Text(
                                            text = "${user?.lotteryCount ?: 0} 免费",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFF667EEA).copy(alpha = 0.3f),
                                contentColor = Gold
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Star,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = (user?.diamonds ?: 0).toString(),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            )
        },
        containerColor = PurpleDark
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(PurpleDark)
        ) {
            when (val state = uiState) {
                is LotteryHammerUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = Gold)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(text = "加载中...", color = TextSecondary)
                        }
                    }
                }
                
                is LotteryHammerUiState.Success -> {
                    HammerContent(
                        prizes = state.prizes,
                        lotteryType = state.lotteryType,
                        isSpinning = isSpinning,
                        selectedEggIndex = selectedEggIndex,
                        crackedEggs = crackedEggs,
                        shakingIndex = shakingIndex,
                        hammerIndex = hammerIndex,
                        highlightEggIndex = highlightEggIndex,
                        winningPrizeId = winningPrizeId,
                        eggPositions = eggPositions,
                        showingPrizes = showingPrizes,
                        userDiamonds = user?.diamonds ?: 0,
                        userLotteryCount = user?.lotteryCount ?: 0,
                        onEggClick = { index -> viewModel.selectEgg(index) }
                    )
                }
                
                is LotteryHammerUiState.Error -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "加载失败",
                                color = TextSecondary,
                                fontSize = 16.sp
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { viewModel.loadData() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Gold,
                                    contentColor = PurpleDark
                                )
                            ) {
                                Text("重试")
                            }
                        }
                    }
                }
            }
        }
    }
    
    if (showSingleResult && singleResultPrize != null && singleResultData != null) {
        SingleResultModal(
            prize = singleResultPrize!!,
            diamondsEarned = singleResultData!!.diamondsEarned,
            isJackpot = singleResultData!!.isJackpot,
            onDismiss = {
                showSingleResult = false
                singleResultPrize = null
                singleResultData = null
                viewModel.resetGame()
                viewModel.refreshUserInfo()
            }
        )
    }
    
    if (showBatchResult && batchResultData != null) {
        BatchResultModal(
            result = batchResultData!!,
            onDismiss = {
                showBatchResult = false
                batchResultData = null
                viewModel.resetGame()
                viewModel.refreshUserInfo()
            }
        )
    }
}

@Composable
fun HammerContent(
    prizes: List<Prize>,
    lotteryType: LotteryType?,
    isSpinning: Boolean,
    selectedEggIndex: Int,
    crackedEggs: Set<Int>,
    shakingIndex: Int,
    hammerIndex: Int,
    highlightEggIndex: Int,
    winningPrizeId: Int,
    eggPositions: List<Int>,
    showingPrizes: Boolean,
    userDiamonds: Int,
    userLotteryCount: Int,
    onEggClick: (Int) -> Unit
) {
    val spinCost = lotteryType?.costPerSpin ?: 1000
    val coroutineScope = rememberCoroutineScope()
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Text(
            text = "选择一个金蛋，用小锤子砸开，赢取惊喜奖品！每次消耗 ${spinCost} 钻石",
            color = TextPrimary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
        
        if (!lotteryType?.description.isNullOrEmpty()) {
            Text(
                text = lotteryType?.description ?: "",
                color = TextSecondary,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            items(6) { index ->
                val prizeIndex = eggPositions.getOrNull(index) ?: 0
                val prize = prizes.getOrNull(prizeIndex)
                
                EggItem(
                    index = index,
                    prize = prize,
                    isSelected = selectedEggIndex == index,
                    isCracked = crackedEggs.contains(index),
                    isHighlighted = highlightEggIndex == index && showingPrizes,
                    isShaking = shakingIndex == index,
                    hasHammer = hammerIndex == index,
                    isWinning = showingPrizes && prize?.id == winningPrizeId,
                    isSpinning = isSpinning,
                    onClick = { onEggClick(index) }
                )
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        if (!isSpinning && selectedEggIndex == -1) {
            Surface(
                shape = RoundedCornerShape(25.dp),
                color = Color.White.copy(alpha = 0.05f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 30.dp, vertical = 15.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "选择上方任意金蛋开始抽奖",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "🔨 点击金蛋即可砸开",
                        color = Gold,
                        fontSize = 12.sp
                    )
                }
            }
        } else if (isSpinning) {
            Surface(
                shape = RoundedCornerShape(25.dp),
                color = Color.White.copy(alpha = 0.05f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 30.dp, vertical = 15.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val infiniteTransition = rememberInfiniteTransition(label = "hammer")
                    val rotation by infiniteTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 360f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1000, easing = LinearEasing),
                            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
                        ),
                        label = "rotation"
                    )
                    
                    Text(
                        text = "🔨",
                        fontSize = 32.sp,
                        modifier = Modifier.graphicsLayer {
                            rotationZ = rotation
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "正在砸开金蛋...",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                }
            }
        }
        
        if (highlightEggIndex >= 0 && showingPrizes) {
            val winningPrize = eggPositions.getOrNull(highlightEggIndex)?.let { prizes.getOrNull(it) }
            if (winningPrize != null) {
                Surface(
                    modifier = Modifier.padding(top = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = Gold.copy(alpha = 0.2f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🎊 恭喜中奖！",
                            color = Gold,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = winningPrize.name,
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        
        if (prizes.isNotEmpty()) {
            Spacer(modifier = Modifier.height(24.dp))
            
            Text(
                text = "🎁 奖品一览",
                color = Gold,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            LazyVerticalGrid(
                columns = GridCells.Adaptive(120.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(prizes) { prize ->
                    PrizeItem(
                        prize = prize,
                        isHighlighted = prize.id == winningPrizeId && showingPrizes
                    )
                }
            }
        }
    }
}

@Composable
fun EggItem(
    index: Int,
    prize: Prize?,
    isSelected: Boolean,
    isCracked: Boolean,
    isHighlighted: Boolean,
    isShaking: Boolean,
    hasHammer: Boolean,
    isWinning: Boolean,
    isSpinning: Boolean,
    onClick: () -> Unit
) {
    val shakeRotation = remember { Animatable(0f) }
    
    LaunchedEffect(isShaking) {
        if (isShaking) {
            repeat(6) { i ->
                val angle = if (i % 2 == 0) -10f else 10f
                shakeRotation.animateTo(angle, animationSpec = tween(80))
            }
            shakeRotation.animateTo(0f, animationSpec = tween(50))
        }
    }
    
    val crackScale = remember { Animatable(1f) }
    val crackAlpha = remember { Animatable(1f) }
    
    LaunchedEffect(isCracked) {
        if (isCracked) {
            crackScale.animateTo(1.15f, animationSpec = tween(200))
            crackScale.animateTo(0f, animationSpec = tween(200))
            crackAlpha.animateTo(0f, animationSpec = tween(200))
        }
    }
    
    val prizeScale = remember { Animatable(0.5f) }
    val prizeAlpha = remember { Animatable(0f) }
    
    LaunchedEffect(isCracked) {
        if (isCracked) {
            delay(200)
            prizeScale.animateTo(1.08f, animationSpec = tween(300))
            prizeAlpha.animateTo(1f, animationSpec = tween(300))
            prizeScale.animateTo(1f, animationSpec = tween(200))
        }
    }
    
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(130.dp)
            .clickable(
                enabled = !isSpinning && !isCracked && !isSelected,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .size(100.dp, 120.dp)
                .graphicsLayer {
                    rotationZ = shakeRotation.value
                },
            contentAlignment = Alignment.Center
        ) {
            if (!isCracked) {
                EggShell(
                    isHighlighted = isHighlighted,
                    scale = crackScale.value,
                    alpha = crackAlpha.value
                )
            } else {
                EggPrize(
                    prize = prize,
                    isWinning = isWinning,
                    isHighlighted = isHighlighted,
                    scale = prizeScale.value,
                    alpha = prizeAlpha.value
                )
            }
            
            if (hasHammer && !isCracked) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 10.dp, y = (-20).dp)
                ) {
                    val hammerSwing = rememberInfiniteTransition(label = "hammerSwing")
                    val swing by hammerSwing.animateFloat(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(600),
                            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
                        ),
                        label = "swing"
                    )
                    
                    Text(
                        text = "🔨",
                        fontSize = 32.sp,
                        modifier = Modifier.graphicsLayer {
                            rotationZ = -45f * swing
                            translationY = -10f * swing
                        }
                    )
                }
            }
        }
        
        if (!isCracked) {
            Text(
                text = "第${index + 1}号",
                color = Gold,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
fun EggShell(
    isHighlighted: Boolean,
    scale: Float,
    alpha: Float
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                this.scaleX = scale
                this.scaleY = scale
                this.alpha = alpha
            },
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent
        ),
        shape = RoundedCornerShape(
            topStart = 50.dp,
            topEnd = 50.dp,
            bottomStart = 40.dp,
            bottomEnd = 40.dp
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFFFD700),
                            Color(0xFFFFB300),
                            Color(0xFFFF8C00),
                            Color(0xFFFF6B00)
                        )
                    )
                )
                .border(
                    width = 3.dp,
                    color = if (isHighlighted) Gold else Color.White.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(
                        topStart = 50.dp,
                        topEnd = 50.dp,
                        bottomStart = 40.dp,
                        bottomEnd = 40.dp
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "🥚",
                fontSize = 56.sp,
                modifier = Modifier.graphicsLayer {
                    shadowElevation = 8f
                }
            )
        }
    }
}

@Composable
fun EggPrize(
    prize: Prize?,
    isWinning: Boolean,
    isHighlighted: Boolean,
    scale: Float,
    alpha: Float
) {
    val isJackpot = prize?.name?.let { isJackpotPrize(it) } ?: false
    
    Card(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                this.scaleX = scale
                this.scaleY = scale
                this.alpha = alpha
            },
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent
        ),
        shape = RoundedCornerShape(
            topStart = 50.dp,
            topEnd = 50.dp,
            bottomStart = 40.dp,
            bottomEnd = 40.dp
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isHighlighted) 8.dp else 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    when {
                        isHighlighted -> Brush.linearGradient(
                            colors = listOf(
                                Gold.copy(alpha = 0.3f),
                                PurpleDarker
                            )
                        )
                        isJackpot -> Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF2A1A2E),
                                Color(0xFF1E162E)
                            )
                        )
                        else -> Brush.linearGradient(
                            colors = listOf(
                                PurpleDarker,
                                PurpleDark
                            )
                        )
                    }
                )
                .border(
                    width = if (isHighlighted) 3.dp else 2.dp,
                    color = when {
                        isHighlighted -> Gold
                        isJackpot -> ErrorRed.copy(alpha = 0.6f)
                        else -> Gold.copy(alpha = 0.5f)
                    },
                    shape = RoundedCornerShape(
                        topStart = 50.dp,
                        topEnd = 50.dp,
                        bottomStart = 40.dp,
                        bottomEnd = 40.dp
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(8.dp)
            ) {
                Text(
                    text = prize?.emoji ?: "🎁",
                    fontSize = 40.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = prize?.name ?: "神秘奖品",
                    color = TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                
                if (isJackpot) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ErrorRed,
                        contentColor = Color.White
                    ) {
                        Text(
                            text = "大奖",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            
            if (isHighlighted) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            shadowElevation = 16f
                        }
                )
            }
        }
    }
}
