package com.tunegrab.app.ui.motion

import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import android.view.animation.PathInterpolator

/**
 * CAMADA DE MOVIMENTO — lado Views (v0.24.0).
 *
 * O [Motion] (Compose) cobre as abas migradas; este arquivo cobre o que ainda
 * é View: o player, os sheets e o que mais vier. Mesmos tempos, mesmas curvas —
 * o app inteiro fala a MESMA língua de movimento, em qualquer tecnologia.
 */

/** Curva 'emphasized' do M3: sai rápido, chega devagar. */
private val emphasized = PathInterpolator(0.05f, 0.7f, 0.1f, 1f)

/** Curva 'standard' do M3: entrada e saída simétricas. */
private val standard = PathInterpolator(0.2f, 0f, 0f, 1f)

/** Respiro final do toque: passa de 1.0 e volta — é o que dá o 'tato'. */
private val release = OvershootInterpolator(1.4f)

/**
 * Entrada em cascata: o View sobe [Motion.RISE_DP] e aparece, com atraso
 * cumulativo por posição. Da 10ª posição em diante entra tudo junto — cascata
 * longa deixa de ser charme e vira lentidão.
 */
fun View.staggerIn(position: Int) {
    if (position >= Motion.STAGGER_MAX_ITEMS) {
        alpha = 1f
        translationY = 0f
        return
    }
    val rise = Motion.RISE_DP * resources.displayMetrics.density
    animate().cancel()
    alpha = 0f
    translationY = rise
    animate()
        .alpha(1f)
        .translationY(0f)
        .setStartDelay((position * Motion.STAGGER).toLong())
        .setDuration(Motion.MEDIUM.toLong())
        .setInterpolator(emphasized)
        .start()
}

/**
 * Cascata em todos os filhos de um ViewGroup (chips dos sheets, linhas de
 * menu). Chamado depois de popular o grupo — quem monta a lista não precisa
 * saber que existe animação.
 */
fun ViewGroup.staggerChildren() {
    for (i in 0 until childCount) getChildAt(i).staggerIn(i)
}

/**
 * Feedback de toque: aperta para [Motion.PRESS_SCALE] em [Motion.PRESS_IN]ms
 * e solta com mola. Instalado UMA vez por botão; devolve `false` no toque para
 * o clique normal continuar chegando no OnClickListener.
 */
fun View.pressFeedback() {
    setOnTouchListener { v, event ->
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> v.animate()
                .scaleX(Motion.PRESS_SCALE)
                .scaleY(Motion.PRESS_SCALE)
                .setDuration(Motion.PRESS_IN.toLong())
                .setInterpolator(standard)
                .start()

            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> v.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(Motion.MEDIUM.toLong())
                .setInterpolator(release)
                .start()
        }
        false
    }
}