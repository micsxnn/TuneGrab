package com.tunegrab.app.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

/**
 * CAMADA DE MOVIMENTO (v0.24.0) — o vocabulário de animação do app num lugar só.
 *
 * A v0.23.5 fechou a migração das abas para Compose e o app ficou rápido, mas
 * mudo: card não responde ao toque, lista nasce pronta, item some do nada. Aqui
 * ficam as três peças que faltavam para o app inteiro falar a MESMA língua de
 * movimento:
 *
 *  1. os TEMPOS e CURVAS (rápido 140, médio 220, lento 320; emphasized e
 *     standard do Material 3);
 *  2. [MotionItem] — o item de lista com vida: anima entrada, mudança de
 *     posição, saída, cascata de chegada e afundamento no toque, tudo de uma
 *     vez, sem repetir cinco linhas em cada tela;
 *  3. [pressScale] — o card afunda um tico (0.97) no dedo e volta com mola.
 *
 * Regra de ouro: NADA aqui engole gesto. O pointerInput de [pressScale] lê o
 * toque no passe INITIAL e não consome nada — o clickable do card e o scroll da
 * lista continuam funcionando exatamente como antes.
 */
object Motion {

    /** Ripple, troca de estado pequena. */
    const val FAST = 140

    /** Entrada de item, troca de conteúdo, feedback de toque. */
    const val MEDIUM = 220

    /** Movimento de tela cheia (player, sheets) — reservado para a fase 2. */
    const val SLOW = 320

    /** Atraso cumulativo da cascata de itens. */
    const val STAGGER = 28

    /** Acima disso a cascata vira espera: o resto entra junto. */
    const val STAGGER_MAX_ITEMS = 9

    /** Altura da subida na entrada do item. */
    const val RISE_DP = 12f

    /** Quanto o card afunda ao ser tocado. */
    const val PRESS_SCALE = 0.97f

    const val PRESS_IN = 90

    /** Curva 'emphasized' do M3: sai rápido, chega devagar. */
    val emphasized = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

    /** Curva 'standard' do M3: entrada e saída simétricas. */
    val standard = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** Afundar é firme e curto (nada de mola na descida). */
    val pressDown = tween<Float>(durationMillis = PRESS_IN, easing = standard)

    /** Soltar é mola: passa de 1.0 e volta — é o que dá o 'tato'. */
    val pressRelease = spring<Float>(dampingRatio = 0.35f, stiffness = Spring.StiffnessMediumLow)
}

/**
 * Item de lista com movimento completo:
 *  - [animateItem] do LazyList: entrada, saída e reordenação animadas;
 *  - [staggerIn]: a cascata de chegada (só na primeira composição);
 *  - [pressScale]: o afundamento no toque.
 *
 * Uso: `items(...) { item -> MotionItem(index) { CardDeItem(item) } }`
 */
@Composable
fun LazyItemScope.MotionItem(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier
            .fillMaxWidth()
            .animateItem()
            .staggerIn(index)
            .pressScale()
    ) {
        content()
    }
}

/**
 * Cascata de chegada: o item sobe [Motion.RISE_DP] e aparece, com atraso
 * cumulativo por posição. Da 10ª posição em diante entra tudo junto — cascata
 * longa deixa de ser charme e vira lentidão.
 */
fun Modifier.staggerIn(index: Int): Modifier = composed {
    val visible = index < Motion.STAGGER_MAX_ITEMS
    val progress = remember { Animatable(if (visible) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (visible) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = Motion.MEDIUM,
                    delayMillis = index * Motion.STAGGER,
                    easing = Motion.emphasized
                )
            )
        }
    }
    val rise = Motion.RISE_DP.dp
    graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * rise.toPx()
    }
}

/**
 * Feedback de toque: aperta para [target] em [Motion.PRESS_IN]ms e solta com
 * mola. Lê o ponteiro no passe INITIAL sem consumir — clique e scroll seguem
 * intactos; se o dedo vira scroll, a escala volta ao soltar.
 */
fun Modifier.pressScale(target: Float = Motion.PRESS_SCALE): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) target else 1f,
        animationSpec = if (pressed) Motion.pressDown else Motion.pressRelease,
        label = "pressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                pressed = true
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) break
                }
                pressed = false
            }
        }
}