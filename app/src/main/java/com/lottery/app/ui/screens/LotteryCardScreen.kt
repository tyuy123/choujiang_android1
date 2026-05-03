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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.lottery.app.ui.viewmodel.LotteryCardUiState
import com.lottery.app.ui.viewmodel.LotteryCardViewModel
import com.lottery.app.ui.viewmodel.SpinResult
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LotteryCardScreen(
    lotteryType: LotteryType? = null,
    onNavigateBack: () -> Unit,
    viewModel: LotteryCardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val spinResult by viewModel.spinResult.collectAsStateWithLifecycle()
    val user by viewModel.user.collectAsStateWithLifecycle()
    val isSpinning by viewModel.isSpinning.collectAsStateWithLifecycle()
    val selectedCardIndex by viewModel.selectedCardIndex.collectAsStateWithLifecycle()
    val flippedCards by viewModel.flippedCards.collectAsStateWithLifecycle()
    val winningPrizeId by viewModel.winningPrizeId.collectAsStateWithLifecycle()
    val cardPositions by viewModel.cardPositions.collectAsStateWithLifecycle()
    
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
                val successState = uiState as? LotteryCardUiState.Success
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
                        text = lotteryType?.name ?: "翻牌抽奖",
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
                is LotteryCardUiState.Loading -> {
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
                
                is LotteryCardUiState.Success -> {
                    CardContent(
                        prizes = state.prizes,
                        lotteryType = state.lotteryType,
                        isSpinning = isSpinning,
                        selectedCardIndex = selectedCardIndex,
                        flippedCards = flippedCards,
                        winningPrizeId = winningPrizeId,
                        cardPositions = cardPositions,
                        userDiamonds = user?.diamonds ?: 0,
                        userLotteryCount = user?.lotteryCount ?: 0,
                        onCardClick = { index -> viewModel.selectCard(index) }
                    )
                }
                
                is LotteryCardUiState.Error -> {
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
fun CardContent(
    prizes: List<Prize>,
    lotteryType: LotteryType?,
    isSpinning: Boolean,
    selectedCardIndex: Int,
    flippedCards: Set<Int>,
    winningPrizeId: Int,
    cardPositions: List<Int>,
    userDiamonds: Int,
    userLotteryCount: Int,
    onCardClick: (Int) -> Unit
) {
    val spinCost = lotteryType?.costPerSpin ?: 1000
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Text(
            text = "选择一张卡片翻开，赢取奖品！每次消耗 ${spinCost} 钻石",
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(6) { index ->
                val prizeIndex = cardPositions.getOrNull(index) ?: 0
                val prize = prizes.getOrNull(prizeIndex)
                
                CardItem(
                    index = index,
                    prize = prize,
                    isSelected = selectedCardIndex == index,
                    isFlipped = flippedCards.contains(index),
                    isWinning = flippedCards.contains(index) && prize?.id == winningPrizeId,
                    isSpinning = isSpinning,
                    onClick = { onCardClick(index) }
                )
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        if (!isSpinning && selectedCardIndex == -1) {
            Surface(
                shape = RoundedCornerShape(25.dp),
                color = Color.White.copy(alpha = 0.05f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 30.dp, vertical = 15.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "选择上方任意卡片开始抽奖",
                        color = TextSecondary,
                        fontSize = 14.sp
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
                    LoadingDots()
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "正在揭晓...",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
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
                        isHighlighted = prize.id == winningPrizeId && flippedCards.isNotEmpty()
                    )
                }
            }
        }
    }
}

@Composable
fun CardItem(
    index: Int,
    prize: Prize?,
    isSelected: Boolean,
    isFlipped: Boolean,
    isWinning: Boolean,
    isSpinning: Boolean,
    onClick: () -> Unit
) {
    val rotationY = remember { Animatable(0f) }
    
    LaunchedEffect(isFlipped) {
        if (isFlipped) {
            rotationY.animateTo(
                targetValue = 180f,
                animationSpec = tween(durationMillis = 600)
            )
        }
    }
    
    val isFront = rotationY.value > 90f
    
    Box(
        modifier = Modifier
            .size(120.dp, 160.dp)
            .clickable(
                enabled = !isSpinning && !isFlipped && !isSelected,
                onClick = onClick
            )
            .graphicsLayer {
                rotationY = rotationY.value
                cameraDistance = 12f * density
            },
        contentAlignment = Alignment.Center
    ) {
        if (!isFront) {
            CardBack(
                index = index,
                isSelected = isSelected,
                isWinning = isWinning && isFlipped
            )
        } else {
            CardFront(
                prize = prize,
                isWinning = isWinning
            )
        }
    }
}

@Composable
fun CardBack(
    index: Int,
    isSelected: Boolean,
    isWinning: Boolean
) {
    Card(
        modifier = Modifier.fillMaxSize(),
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent
        ),
        shape = RoundedCornerShape(15.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF667EEA),
                            Color(0xFF764BA2)
                        )
                    )
                )
                .border(
                    width = 2.dp,
                    color = if (isWinning) Gold else Color.White.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(15.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "❓",
                    fontSize = 48.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "点击翻牌",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun CardFront(
    prize: Prize?,
    isWinning: Boolean
) {
    val isJackpot = prize?.let { isJackpotPrize(it.name) } ?: false
    
    Card(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                rotationY = 180f
            },
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent
        ),
        shape = RoundedCornerShape(15.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    when {
                        isWinning -> Brush.linearGradient(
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
                    width = if (isWinning) 3.dp else 2.dp,
                    color = when {
                        isWinning -> Gold
                        isJackpot -> ErrorRed.copy(alpha = 0.6f)
                        else -> Gold.copy(alpha = 0.5f)
                    },
                    shape = RoundedCornerShape(15.dp)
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
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = prize?.name ?: "神秘奖品",
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                
                if (isJackpot) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ErrorRed.copy(alpha = 0.3f),
                        contentColor = ErrorRed
                    ) {
                        Text(
                            text = "大奖",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            
            if (isWinning) {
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

@Composable
fun LoadingDots() {
    val infiniteTransition = rememberInfiniteTransition(label = "dots")
    
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        val delays = listOf(-0.32f, -0.16f, 0f)
        delays.forEach { delay ->
            val scale by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1400, easing = LinearEasing),
                    repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
                ),
                label = "dot"
            )
            
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Gold)
                    .graphicsLayer {
                        val progress = if (scale > 0.8f) 1f - (scale - 0.8f) / 0.2f else scale / 0.8f
                        scaleX = progress.coerceAtLeast(0.3f)
                        scaleY = progress.coerceAtLeast(0.3f)
                    }
            )
        }
    }
}
