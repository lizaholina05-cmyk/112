package com.example.agesignalsprompt

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.google.android.play.agesignals.AgeSignalsAccessRequest
import com.google.android.play.agesignals.AgeSignalsManagerFactory
import com.google.android.play.agesignals.AgeSignalsRequest
import com.google.android.play.agesignals.model.AgeSignalsStatus

class MainActivity : Activity() {
    private lateinit var output: TextView
    private lateinit var requestButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        output = TextView(this).apply {
            text = "Нажми кнопку, чтобы запросить настоящий экран Google Play, если он доступен для аккаунта."
            textSize = 16f
            setTextColor(Color.DKGRAY)
            setPadding(16, 20, 16, 20)
        }

        requestButton = Button(this).apply {
            text = "Показать запрос Google Play"
            setOnClickListener { requestAccess() }
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24, 24, 24, 24)
            addView(requestButton, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ))
            addView(ScrollView(this@MainActivity).apply {
                addView(output)
            }, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            ))
        }
        setContentView(content)
    }

    private fun requestAccess() {
        requestButton.isEnabled = false
        output.text = "Обращаемся к Google Play…"

        try {
            val manager = AgeSignalsManagerFactory.create(applicationContext)
            val request = AgeSignalsAccessRequest.builder()
                .setActivity(this)
                .build()

            manager.requestAgeSignalsAccess(request)
                .addOnSuccessListener { result ->
                    when (result.ageSignalsStatus()) {
                        AgeSignalsStatus.SHARED -> {
                            output.text = "Доступ разрешён. Получаем ответ Age Signals…"
                            manager.checkAgeSignals(AgeSignalsRequest.builder().build())
                                .addOnSuccessListener { signals ->
                                    output.text = buildString {
                                        appendLine("Статус доступа: SHARED")
                                        appendLine("Нижняя граница: ${signals.ageLower()}")
                                        appendLine("Верхняя граница: ${signals.ageUpper()}")
                                        appendLine("Источник: ${signals.ageRangeSource()}")
                                    }
                                    requestButton.isEnabled = true
                                }
                                .addOnFailureListener { error ->
                                    output.text = "Не удалось получить сигналы: ${error.message}"
                                    requestButton.isEnabled = true
                                }
                        }
                        AgeSignalsStatus.NOT_SHARED -> {
                            output.text = "Доступ не предоставлен или запрос не требуется (NOT_SHARED)."
                            requestButton.isEnabled = true
                        }
                        AgeSignalsStatus.VERIFICATION_REQUIRED -> {
                            output.text = "Google Play сообщает: требуется проверка возраста в приложении Play Store."
                            requestButton.isEnabled = true
                        }
                        else -> {
                            output.text = "Ответ Google Play: ${result.ageSignalsStatus()}"
                            requestButton.isEnabled = true
                        }
                    }
                }
                .addOnFailureListener { error ->
                    val message = error.message.orEmpty()
                    output.text = if (message.contains("-9") || message.contains("APP_NOT_OWNED")) {
                        "APP_NOT_OWNED (-9): приложение установлено не из Google Play. Чтобы проверить настоящий запрос Age Signals, приложение должно быть установлено через Google Play."
                    } else {
                        "Ошибка Age Signals: $message"
                    }
                    requestButton.isEnabled = true
                }
        } catch (error: Exception) {
            output.text = "Ошибка запуска API: ${error.message}"
            requestButton.isEnabled = true
        }
    }
}
