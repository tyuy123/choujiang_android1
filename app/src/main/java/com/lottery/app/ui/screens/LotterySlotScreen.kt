package com.lottery.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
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
import com.lottery.app.ui.viewmodel.LotterySlotUiState
import com.lottery.app.ui.viewmodel.LotterySlotViewModel
import com.lottery.app.ui.viewmodel.SpinResult
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

val JACKPOT_PRIZES = listOf("苹果手机", "华为手机", "苹果笔记本电脑", "1000元现金")

fun isJackpotPrize(prizeName: String?): Boolean {
    return prizeName in JACKPOT_PRIZES
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LotterySlotScreen(
    lotteryType: LotteryType? = null,
    onNavigateBack: () -> Unit,
    viewModel: LotterySlotViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val spinResult by viewModel.spinResult.collectAsStateWithLifecycle()
    val user by viewModel.user.collectAsStateWithLifecycle()
    val isSpinning by viewModel.isSpinning.collectAsStateWithLifecycle()
    val winningIndex by viewModel.winningIndex.collectAsStateWithLifecycle()
    val reel0Position by viewModel.reel0Position.collectAsStateWithLifecycle()
    val reel1Position by viewModel.reel1Position.collectAsStateWithLifecycle()
    val reel2Position by viewModel.reel2Position.collectAsStateWithLifecycle()
    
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
                val successState = uiState as? LotterySlotUiState.Success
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
                        text = lotteryType?.name ?: "老虎机",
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
                is LotterySlotUiState.Loading -> {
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
                
                is LotterySlotUiState.Success -> {
                    SlotContent(
                        prizes = state.prizes,
                        lotteryType = state.lotteryType,
                        isSpinning = isSpinning,
                        winningIndex = winningIndex,
                        reel0Position = reel0Position,
                        reel1Position = reel1Position,
                        reel2Position = reel2Position,
                        userDiamonds = user?.diamonds ?: 0,
                        userLotteryCount = user?.lotteryCount ?: 0,
                        onSpin = { count -> viewModel.startSpin(count) }
                    )
                }
                
                is LotterySlotUiState.Error -> {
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
                viewModel.refreshUserInfo()
            }
        )
    }
}

@Composable
fun SlotContent(
    prizes: List<Prize>,
    lotteryType: LotteryType?,
    isSpinning: Boolean,
    winningIndex: Int,
    reel0Position: Float,
    reel1Position: Float,
    reel2Position: Float,
    userDiamonds: Int,
    userLotteryCount: Int,
    onSpin: (Int) -> Unit
) {
    val spinCost = lotteryType?.costPerSpin ?: 1000
    val coroutineScope = rememberCoroutineScope()
    
    val extendedPrizes = remember(prizes) {
        val extended = mutableListOf<Prize>()
        for (i in 0 until 5) {
            extended.addAll(prizes)
        }
        extended
    }
    
    val itemHeight = 100f
    val itemHeightDp = with(LocalDensity.current) { itemHeight.toDp() }
    
    val lightTransition = rememberInfiniteTransition(label = "lightTransition")
    val lightPhase by lightTransition.animateFloat(
        initialValue = 0f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "lightPhase"
    )
    
    val targetPrize = if (winningIndex >= 0 && winningIndex < prizes.size) prizes[winningIndex] else null
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Text(
            text = "拉动拉杆，赢取豪华大礼！每次消耗 ${spinCost} 钻石",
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
        
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            colors = CardDefaults.cardColors(
                containerColor = PurpleDarker
            ),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    (0 until 8).forEach { index ->
                        val isActive = ((index + lightPhase.toInt()) % 8) < 4
                        val isWinning = winningIndex >= 0 && !isSpinning
                        
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isWinning) {
                                        ErrorRed
                                    } else if (isActive) {
                                        Gold
                                    } else {
                                        Color(0xFF444444)
                                    }
                                )
                                .graphicsLayer {
                                    if (isActive || isWinning) {
                                        shadowElevation = 8f
                                    }
                                }
                        )
                    }
                }
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val positions = listOf(reel0Position, reel1Position, reel2Position)
                    
                    positions.forEachIndexed { reelIndex, position ->
                        ReelView(
                            prizes = extendedPrizes,
                            position = position,
                            itemHeight = itemHeightDp,
                            winningPrizeId = targetPrize?.id,
                            isSpinning = isSpinning
                        )
                    }
                    
                    LeverView(
                        isSpinning = isSpinning,
                        onClick = {
                            if (!isSpinning) {
                                coroutineScope.launch {
                                    onSpin(1)
                                }
                            }
                        }
                    )
                }
                
                if (winningIndex >= 0 && !isSpinning && targetPrize != null) {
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
                                text = targetPrize.name,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val canSpin1 = (userDiamonds >= spinCost) || (userLotteryCount > 0)
            val canSpin3 = (userDiamonds >= spinCost * 3) || (userLotteryCount >= 3)
            val canSpin10 = (userDiamonds >= spinCost * 10) || (userLotteryCount >= 10)
            
            SpinButton(
                text = "一连抽",
                cost = spinCost,
                enabled = canSpin1 && !isSpinning,
                onClick = { onSpin(1) }
            )
            
            SpinButton(
                text = "三连抽",
                cost = spinCost * 3,
                enabled = canSpin3 && !isSpinning,
                onClick = { onSpin(3) }
            )
            
            SpinButton(
                text = "十连抽",
                cost = spinCost * 10,
                enabled = canSpin10 && !isSpinning,
                isPopular = true,
                onClick = { onSpin(10) }
            )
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
                    PrizeItem(prize = prize, isHighlighted = prize.id == targetPrize?.id && !isSpinning)
                }
            }
        }
    }
}

@Composable
fun ReelView(
    prizes: List<Prize>,
    position: Float,
    itemHeight: androidx.compose.ui.unit.Dp,
    winningPrizeId: Int?,
    isSpinning: Boolean
) {
    val density = LocalDensity.current
    val offsetPx = with(density) { position.toPx() }
    
    Card(
        modifier = Modifier
            .width(100.dp)
            .height(280.dp),
        colors = CardDefaults.cardColors(
            containerColor = PurpleDarker
        ),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                PurpleDarker.copy(alpha = 0.95f),
                                PurpleDarker.copy(alpha = 0f)
                            )
                        )
                    )
            )
            
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                PurpleDarker.copy(alpha = 0f),
                                PurpleDarker.copy(alpha = 0.95f)
                            )
                        )
                    )
            )
            
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .align(Alignment.Center)
                    .border(
                        width = 2.dp,
                        color = Color(0xFF667EEA),
                        shape = RoundedCornerShape(4.dp)
                    )
            )
            
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = -offsetPx
                    }
            ) {
                prizes.forEach { prize ->
                    ReelItem(
                        prize = prize,
                        itemHeight = itemHeight,
                        isWinning = !isSpinning && prize.id == winningPrizeId
                    )
                }
            }
        }
    }
}

@Composable
fun ReelItem(
    prize: Prize,
    itemHeight: androidx.compose.ui.unit.Dp,
    isWinning: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(itemHeight)
            .background(
                if (isWinning) {
                    Gold.copy(alpha = 0.2f)
                } else {
                    Color.Transparent
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = prize.emoji,
                fontSize = 36.sp
            )
            Text(
                text = prize.name,
                color = TextPrimary,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun LeverView(
    isSpinning: Boolean,
    onClick: () -> Unit
) {
    var isPulled by remember { mutableStateOf(false) }
    
    val leverRotation by remember {
        androidx.compose.animation.core.Animatable(0f)
    }
    
    val coroutineScope = rememberCoroutineScope()
    
    LaunchedEffect(isSpinning) {
        if (isSpinning) {
            leverRotation.animateTo(
                targetValue = 30f,
                animationSpec = tween(200)
            )
        } else {
            leverRotation.animateTo(
                targetValue = 0f,
                animationSpec = tween(200)
            )
        }
    }
    
    Column(
        modifier = Modifier
            .width(60.dp)
            .clickable(
                enabled = !isSpinning,
                onClick = {
                    coroutineScope.launch {
                        isPulled = true
                        onClick()
                        kotlinx.coroutines.delay(300)
                        isPulled = false
                    }
                }
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    rotationZ = leverRotation.value
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                }
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFF6B6B),
                                    Color(0xFFC92A2A)
                                ),
                                center = Offset(0.3f, 0.3f)
                            )
                        ),
                    contentAlignment = Alignment.TopStart
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .offset(x = 10.dp, y = 8.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.4f))
                    )
                }
                
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .height(80.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF8B8B8B),
                                    Color(0xFFD4D4D4),
                                    Color(0xFF8B8B8B)
                                )
                            )
                        )
                )
            }
        }
        
        Box(
            modifier = Modifier
                .width(30.dp)
                .height(20.dp)
                .clip(RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF555555),
                            Color(0xFF333333)
                        )
                    )
                )
        )
    }
}

@Composable
fun SpinButton(
    text: String,
    cost: Int,
    enabled: Boolean,
    isPopular: Boolean = false,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isPopular) ErrorRed else Gold,
            contentColor = PurpleDark,
            disabledContainerColor = if (isPopular) ErrorRed.copy(alpha = 0.5f) else Gold.copy(alpha = 0.5f),
            disabledContentColor = PurpleDark.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.width(100.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "$cost 💎",
                fontSize = 10.sp
            )
        }
    }
}

@Composable
fun PrizeItem(
    prize: Prize,
    isHighlighted: Boolean = false
) {
    val isJackpot = isJackpotPrize(prize.name)
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = when {
                isHighlighted -> Gold.copy(alpha = 0.3f)
                isJackpot -> ErrorRed.copy(alpha = 0.2f)
                else -> PurpleLight.copy(alpha = 0.5f)
            }
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = prize.emoji,
                fontSize = 28.sp
            )
            Text(
                text = prize.name,
                color = TextPrimary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            
            if (isJackpot) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = ErrorRed,
                    contentColor = Color.White,
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Text(
                        text = "大奖",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}
