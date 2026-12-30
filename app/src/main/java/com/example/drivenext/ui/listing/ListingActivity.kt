package com.example.drivenext.ui.listing

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.drivenext.R
import com.example.drivenext.di.appContainer
import com.example.drivenext.ui.auth.register.PhotoUtils
import com.example.drivenext.ui.common.BaseRequestActivity
import com.example.drivenext.ui.main.MainActivity
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ListingActivity : BaseRequestActivity() {
    override val baseViewModel: ListingViewModel by viewModels {
        viewModelFactory { initializer { ListingViewModel(createSavedStateHandle(), appContainer.listingRepository) } }
    }
    private val vm get() = baseViewModel
    private lateinit var body: LinearLayout
    private lateinit var action: MaterialButton
    private val gallery = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { items ->
        val fresh = items.distinct().filter { it.toString() !in vm.photos }
        val allowed = fresh.take(5 - vm.photos.size)
        if (allowed.size < fresh.size) Toast.makeText(this, "Можно выбрать до пяти фотографий", Toast.LENGTH_SHORT).show()
        allowed.forEach { runCatching { contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION) } }
        vm.addPhotos(allowed.map { it.toString() })
        render()
    }
    private val camera = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val uri = vm.state.remove<String>("camera")
        if (success && uri != null) vm.addPhotos(listOf(uri))
        render()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = back()
        })
        lifecycleScope.launch { vm.step.collect { render() } }
        observeRequests()
    }

    private fun back() {
        if (vm.isLoading.value) return
        when (vm.step.value) {
            0 -> finish()
            4 -> home()
            else -> vm.state["step"] = vm.step.value - 1
        }
    }

    private fun home() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
        finish()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun label(text: String, size: Float = 16f) = TextView(this).apply {
        this.text = text
        textSize = size
        setPadding(0, dp(10), 0, dp(6))
    }

    private fun render() {
        val step = vm.step.value
        val root = column().apply { setPadding(dp(20), dp(12), dp(20), dp(16)); isFocusableInTouchMode = true }
        setContentView(root)
        if (step < 4) {
            val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
            header.addView(ImageButton(this).apply {
                setImageResource(R.drawable.ic_arrow_back)
                contentDescription = "Назад"
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                setOnClickListener { back() }
            }, dp(48), dp(48))
            header.addView(label(when (step) {
                0 -> "Стать арендодателем"
                3 -> "Добавление фотографий"
                else -> "Добавление автомобиля"
            }, 20f))
            root.addView(header)
        }
        body = column()
        val scroll = ScrollView(this).apply { addView(body) }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        action = MaterialButton(this).apply {
            text = when (step) { 0 -> "Начать"; 2 -> "Отправить"; 4 -> "На главную"; else -> "Далее" }
            setOnClickListener { if (step == 4) home() else vm.next() }
        }
        root.addView(action)
        when (step) {
            0 -> {
                body.addView(label("Сдавайте свой автомобиль в аренду через DriveNext."))
                for ((title, text) in listOf(
                    "Как это работает" to "Укажите адрес, добавьте характеристики автомобиля и фотографии.",
                    "Политика страхования" to "Перед передачей автомобиля ознакомьтесь с условиями страхования.",
                    "Мы поддержим вас" to "Если появятся вопросы по аренде, обратитесь в службу поддержки."
                )) {
                    val card = column().apply {
                        setBackgroundResource(R.drawable.bg_summary)
                        setPadding(dp(16), dp(8), dp(16), dp(12))
                        addView(label(title, 18f))
                        addView(label(text))
                    }
                    body.addView(card, LinearLayout.LayoutParams(-1,-2).apply { topMargin = dp(12) })
                }
            }
            1 -> field("address", "Где расположен ваш автомобиль?", "Улица, дом")
            2 -> {
                field("year", "Год выпуска", "Год", true)
                field("brand", "Марка автомобиля", "Марка")
                field("model", "Модель", "Модель")
                val choices = listOf("Выберите трансмиссию", "Автоматическая", "Механическая", "Робот", "Вариатор")
                body.addView(label("Трансмиссия"))
                body.addView(Spinner(this).apply {
                    adapter = ArrayAdapter(this@ListingActivity, android.R.layout.simple_spinner_dropdown_item, choices)
                    setSelection(choices.indexOf(vm.value("transmission")).coerceAtLeast(0))
                    onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                        override fun onNothingSelected(parent: AdapterView<*>?) = Unit
                        override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                            vm.state["transmission"] = if (position == 0) "" else choices[position]
                            action.isEnabled = vm.valid() && !vm.isLoading.value
                        }
                    }
                }, -1, dp(48))
                field("mileage", "Пробег, км", "Пробег", true)
                field("description", "Описание", "Расскажите об особенностях автомобиля")
            }
            3 -> photos()
            4 -> {
                val cover = ImageView(this).apply { scaleType = ImageView.ScaleType.FIT_CENTER }
                body.addView(cover, -1, dp(240))
                vm.photos.firstOrNull()?.let { loadPreview(cover, it) }
                body.addView(label("Ваш автомобиль добавлен", 24f))
                body.addView(label("Поздравляем! Ваш автомобиль одобрен."))
            }
        }
        renderLoading(vm.isLoading.value)
    }

    private fun field(key: String, title: String, hintText: String, numeric: Boolean = false) {
        val caption = label(title)
        body.addView(caption)
        body.addView(EditText(this).apply {
            id = View.generateViewId()
            caption.labelFor = id
            hint = hintText
            inputType = when {
                numeric -> InputType.TYPE_CLASS_NUMBER
                key == "description" -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
                else -> InputType.TYPE_CLASS_TEXT
            }
            if (key == "description") minLines = 3
            setText(vm.state.get<String>(key))
            doAfterTextChanged { vm.state[key] = it.toString(); action.isEnabled = vm.valid() }
        })
    }

    private fun loadPreview(view: ImageView, uri: String) {
        lifecycleScope.launch {
            val bitmap = withContext(Dispatchers.IO) { PhotoUtils.loadPreview(this@ListingActivity, uri, 640) }
            view.setImageBitmap(bitmap)
        }
    }

    private fun photos() {
        body.addView(label("Фотографии автомобиля · ${vm.photos.size} из 5"))
        var row = LinearLayout(this)
        for ((index, uri) in vm.photos.withIndex()) {
            if (index == 0 || index % 2 == 1) {
                row = LinearLayout(this)
                body.addView(row)
            }
            val preview = ImageView(this).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                contentDescription = "Фото ${index + 1}. Удалить"
                setPadding(dp(2),dp(2),dp(2),dp(2))
                setOnClickListener {
                    AlertDialog.Builder(this@ListingActivity).setMessage("Удалить фотографию?")
                        .setNegativeButton("Отмена", null).setPositiveButton("Удалить") { _, _ ->
                            vm.removePhoto(uri); render()
                        }.show()
                }
            }
            row.addView(preview, LinearLayout.LayoutParams(0, dp(if (index == 0) 210 else 110), 1f))
            loadPreview(preview, uri)
        }
        if (vm.photos.size < 5) body.addView(MaterialButton(this).apply {
            text = "Добавить фотографии"
            setOnClickListener {
                AlertDialog.Builder(this@ListingActivity).setItems(arrayOf("Галерея или файлы", "Камера")) { _, choice ->
                    try {
                        if (choice == 0) gallery.launch(arrayOf("image/*")) else {
                            val uri = PhotoUtils.createCameraUri(this@ListingActivity)
                            vm.state["camera"] = uri.toString()
                            camera.launch(uri)
                        }
                    } catch (e: Exception) { showErrorDialog("Не удалось открыть приложение для выбора фотографии.") }
                }.show()
            }
        })
    }

    override fun renderLoading(isLoading: Boolean) {
        if (!::action.isInitialized) return
        action.isEnabled = !isLoading && vm.valid()
        if (isLoading) {
            action.text = "Сохранение…"
            window.setFlags(android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)
        } else {
            window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)
            action.text = when (vm.step.value) { 0 -> "Начать"; 2 -> "Отправить"; 4 -> "На главную"; else -> "Далее" }
        }
    }
}
