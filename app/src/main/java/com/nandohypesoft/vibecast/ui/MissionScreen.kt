package com.nandohypesoft.vibecast.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Calendar

@Composable
fun MissionScreen(viewModel: MainViewModel, onComplete: () -> Unit) {
    var selectedMissionIndex by remember { mutableIntStateOf(-1) }
    var selectedMissionAds by remember { mutableIntStateOf(0) }
    var adsWatched by remember { mutableIntStateOf(0) }
    var rewardMinutes by remember { mutableIntStateOf(0) }

    val context = androidx.compose.ui.platform.LocalContext.current
    val isRewardedReady = AdManager.isRewardedReady
    val isAdmin by viewModel.isAdmin.collectAsState()
    val streak by viewModel.streak.collectAsState()

    val m0 by viewModel.mission0Completion.collectAsState()
    val m1 by viewModel.mission1Completion.collectAsState()
    val m2 by viewModel.mission2Completion.collectAsState()
    val m3 by viewModel.mission3Completion.collectAsState()

    val todayStart = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val isDone0 = m0 >= todayStart
    val isDone1 = m1 >= todayStart
    val isDone2 = m2 >= todayStart
    val isDone3 = m3 >= todayStart

    val completedList = listOf(isDone0, isDone1, isDone2, isDone3)

    fun isEnabled(index: Int): Boolean {
        if (completedList[index]) return false

        if (index == 0) {
            return true
        }

        val higherCompleted = listOf(isDone1, isDone2, isDone3).mapIndexed { idx, done -> if (done) idx + 1 else -1 }.maxOrNull() ?: -1
        if (higherCompleted == -1) return true

        val target = higherCompleted
        return index == target - 1 && !completedList[target - 1]
    }

    // Carrega Anúncios Recompensados (Rewarded Ads)
    LaunchedEffect(isRewardedReady, isAdmin) {
        if (!isRewardedReady && !isAdmin) {
            AdManager.loadRewarded(context)
            while (!AdManager.isRewardedReady) {
                delay(5000)
                AdManager.loadRewarded(context)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (isAdmin) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                modifier = Modifier.size(80.dp),
                tint = Color.Yellow
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Acesso Especial Ativo",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Por ser um parceiro do app, você utilizará sem interrupções de anúncios.",
                fontSize = 16.sp,
                color = Color.LightGray,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(48.dp))
            Button(
                onClick = onComplete,
                modifier = Modifier.fillMaxWidth().height(64.dp)
            ) {
                Text("ENTRAR NO ESTÚDIO")
            }
        } else if (selectedMissionAds == 0) {
            Text(
                text = "Escolha sua Missão",
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
            Text(
                text = "Assista anúncios recompensados e acumule tempo livre (reseta após 00:00).",
                fontSize = 13.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            if (streak > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "🔥 Sequência Diária: $streak ${if (streak > 1) "dias" else "dia"} (+15min de bônus por dia!)",
                    fontSize = 12.sp,
                    color = Color(0xFFFF9800),
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Missão 0: Locução Rápida (1 Ad = 30 min)
            MissionCard(
                title = "LOCUÇÃO RÁPIDA",
                ads = "1 Anúncio",
                reward = "30 min livre",
                color = Color(0xFF4CAF50),
                enabled = isEnabled(0)
            ) {
                selectedMissionIndex = 0
                selectedMissionAds = 1
                rewardMinutes = 30
            }
            Spacer(modifier = Modifier.height(10.dp))

            // Missão 1: Podcast Rápido (5 Ads = 3 horas)
            MissionCard(
                title = "PODCAST RÁPIDO",
                ads = "5 Anúncios",
                reward = "3 horas livre",
                color = Color(0xFF2196F3),
                enabled = isEnabled(1)
            ) {
                selectedMissionIndex = 1
                selectedMissionAds = 5
                rewardMinutes = 180
            }
            Spacer(modifier = Modifier.height(10.dp))

            // Missão 2: Turno de Trabalho (10 Ads = 8 horas)
            MissionCard(
                title = "TURNO DE TRABALHO",
                ads = "10 Anúncios",
                reward = "8 horas livre",
                color = Color(0xFFFF9800),
                enabled = isEnabled(2)
            ) {
                selectedMissionIndex = 2
                selectedMissionAds = 10
                rewardMinutes = 480
            }
            Spacer(modifier = Modifier.height(10.dp))

            // Missão 3: Rádio Fulltime (12 Ads = 24 horas)
            MissionCard(
                title = "RÁDIO FULLTIME",
                ads = "12 Anúncios",
                reward = "24 horas livre",
                color = Color(0xFFE91E63),
                enabled = isEnabled(3)
            ) {
                selectedMissionIndex = 3
                selectedMissionAds = 12
                rewardMinutes = 1440
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            TextButton(onClick = onComplete) {
                Text("Continuar com interrupções (a cada 60 min)", color = Color.Gray, fontSize = 12.sp)
            }
        } else {
            Text(
                text = "Progresso da Missão",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(16.dp))
            
            LinearProgressIndicator(
                progress = { adsWatched.toFloat() / selectedMissionAds },
                modifier = Modifier.fillMaxWidth().height(12.dp),
                color = MaterialTheme.colorScheme.primary
            )
            
            Text(
                text = "Anúncios assistidos: $adsWatched / $selectedMissionAds",
                color = Color.LightGray,
                modifier = Modifier.padding(top = 8.dp)
            )

            Spacer(modifier = Modifier.height(48.dp))

            val buttonText = if (!isRewardedReady) "CARREGANDO ANÚNCIO..." else "ASSISTIR ANÚNCIO RECOMPENSADO (${adsWatched + 1}/$selectedMissionAds)"

            Button(
                onClick = {
                    val activity = context as? android.app.Activity
                    if (activity != null) {
                        AdManager.showRewarded(
                            activity = activity,
                            onUserEarnedReward = {
                                adsWatched++
                            },
                            onAdDismissed = {
                                if (adsWatched >= selectedMissionAds) {
                                    viewModel.completeMission(selectedMissionIndex, rewardMinutes)
                                    onComplete()
                                }
                            }
                        )
                    } else {
                        adsWatched++
                        if (adsWatched >= selectedMissionAds) {
                            viewModel.completeMission(selectedMissionIndex, rewardMinutes)
                            onComplete()
                        }
                    }
                },
                enabled = isRewardedReady,
                modifier = Modifier.fillMaxWidth().height(64.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = buttonText.uppercase(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
            }
            
            TextButton(onClick = { selectedMissionAds = 0; adsWatched = 0; selectedMissionIndex = -1 }) {
                Text("Cancelar Missão", color = Color.Red.copy(alpha = 0.7f))
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "Privacidade: Este ID é anônimo e usado apenas para liberação de acesso remoto.",
            fontSize = 9.sp,
            color = Color.Gray,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MissionCard(title: String, ads: String, reward: String, color: Color, enabled: Boolean, onClick: () -> Unit) {
    Card(
        onClick = if (enabled) onClick else { {} },
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (enabled) Color(0xFF1E1E1E) else Color(0xFF1E1E1E).copy(alpha = 0.4f)
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        if (enabled) color.copy(alpha = 0.2f) else Color.Gray.copy(alpha = 0.1f),
                        MaterialTheme.shapes.small
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (enabled) Icons.Default.Assignment else Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (enabled) color else Color.Gray
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) Color.White else Color.Gray
                )
                Text(
                    text = if (enabled) "$ads = $reward" else "Concluído ou bloqueado para hoje",
                    fontSize = 12.sp,
                    color = if (enabled) color else Color.Gray.copy(alpha = 0.7f)
                )
            }
        }
    }
}
