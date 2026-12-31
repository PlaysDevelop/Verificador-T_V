package vtsen.hashnode.dev.newemptycomposeapp

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import kotlin.math.abs
import kotlin.random.Random

class MainActivity : Activity() {

    private lateinit var txtStatus: TextView
    private lateinit var edtMin: EditText
    private lateinit var edtMax: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("auto_scroll_prefs", Context.MODE_PRIVATE)
        val minSalvo = prefs.getInt("min_seg", 10)
        val maxSalvo = prefs.getInt("max_seg", 30)

        val dp = resources.displayMetrics.density
        fun Int.dp() = (this * dp).toInt()

        val rootScroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0F172A"))
            isFillViewport = true
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24.dp(), 40.dp(), 24.dp(), 32.dp())
        }

        // Título
        val titulo = TextView(this).apply {
            text = "Auto Scroll Pro"
            textSize = 26f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        }
        val subtitulo = TextView(this).apply {
            text = "Rolagem humanizada, pausas e skip de anúncios"
            textSize = 14f
            setTextColor(Color.parseColor("#94A3B8"))
            setPadding(0, 4.dp(), 0, 24.dp())
        }
        container.addView(titulo)
        container.addView(subtitulo)

        // Card de Status
        val cardStatus = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = criarCard(Color.parseColor("#1E293B"), 16.dp().toFloat())
            setPadding(20.dp(), 18.dp(), 20.dp(), 18.dp())
        }
        txtStatus = TextView(this).apply {
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
        }
        cardStatus.addView(txtStatus)
        container.addView(cardStatus, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = 16.dp() })

        // Card de Configuração de Tempo
        val cardConfig = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = criarCard(Color.parseColor("#1E293B"), 16.dp().toFloat())
            setPadding(20.dp(), 20.dp(), 20.dp(), 20.dp())
        }

        val lblTempo = TextView(this).apply {
            text = "Intervalo aleatório entre vídeos (segundos)"
            textSize = 15f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, 14.dp())
        }
        cardConfig.addView(lblTempo)

        val linhaInputs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        edtMin = criarCampoNumero(minSalvo.toString(), "Mín", 12.dp())
        edtMax = criarCampoNumero(maxSalvo.toString(), "Máx", 12.dp())

        val txtAte = TextView(this).apply {
            text = "até"
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 15f
            setPadding(12.dp(), 0, 12.dp(), 0)
        }

        linhaInputs.addView(edtMin, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        linhaInputs.addView(txtAte)
        linhaInputs.addView(edtMax, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        cardConfig.addView(linhaInputs)

        val infoExtra = TextView(this).apply {
            text = "• Pausa automática de 1 min a cada 10–20 vídeos\n• Pula anúncios automaticamente\n• Botão PARAR arrastável na tela"
            textSize = 13f
            setTextColor(Color.parseColor("#94A3B8"))
            setPadding(0, 16.dp(), 0, 0)
            setLineSpacing(4.dp().toFloat(), 1f)
        }
        cardConfig.addView(infoExtra)

        container.addView(cardConfig, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = 28.dp() })

        // Botão Iniciar
        val btnIniciar = Button(this).apply {
            text = "INICIAR AUTOMAÇÃO"
            textSize = 16f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            background = criarCard(Color.parseColor("#10B981"), 14.dp().toFloat())
            setPadding(16.dp(), 16.dp(), 16.dp(), 16.dp())
            setOnClickListener { salvarEIniciar() }
        }
        container.addView(btnIniciar, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        rootScroll.addView(container)
        setContentView(rootScroll)
    }

    override fun onResume() {
        super.onResume()
        atualizarStatus()
    }

    private fun atualizarStatus() {
        if (ScrollService.instancia != null) {
            txtStatus.text = "● Serviço de Acessibilidade: ATIVO"
            txtStatus.setTextColor(Color.parseColor("#34D399"))
        } else {
            txtStatus.text = "● Serviço de Acessibilidade: DESATIVADO"
            txtStatus.setTextColor(Color.parseColor("#F87171"))
        }
    }

    private fun salvarEIniciar() {
        val minVal = (edtMin.text.toString().toIntOrNull() ?: 10).coerceAtLeast(3)
        val maxVal = (edtMax.text.toString().toIntOrNull() ?: 30).coerceAtLeast(minVal)

        edtMin.setText(minVal.toString())
        edtMax.setText(maxVal.toString())

        getSharedPreferences("auto_scroll_prefs", Context.MODE_PRIVATE).edit()
            .putInt("min_seg", minVal)
            .putInt("max_seg", maxVal)
            .apply()

        val servico = ScrollService.instancia
        if (servico == null) {
            Toast.makeText(this, "Ative o Auto Scroll em Serviços Instalados", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        } else {
            servico.comecar(minVal, maxVal)
            moveTaskToBack(true)
        }
    }

    private fun criarCard(cor: Int, raio: Float): GradientDrawable {
        return GradientDrawable().apply {
            setColor(cor)
            cornerRadius = raio
        }
    }

    private fun criarCampoNumero(valor: String, dica: String, pad: Int): EditText {
        return EditText(this).apply {
            setText(valor)
            hint = dica
            inputType = InputType.TYPE_CLASS_NUMBER
            gravity = Gravity.CENTER
            textSize = 18f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#64748B"))
            background = criarCard(Color.parseColor("#0F172A"), pad.toFloat())
            setPadding(pad, pad, pad, pad)
        }
    }
}

class ScrollService : AccessibilityService() {

    companion object {
        var instancia: ScrollService? = null
    }

    private val handler = Handler(Looper.getMainLooper())
    private var botaoParar: TextView? = null
    private var rodando = false

    private var minSeg = 10
    private var maxSeg = 30
    private var videosAssistidos = 0
    private var metaParaPausa = 15
    private var ultimoSkipAd = 0L

    private val tarefaRolar = object : Runnable {
        override fun run() {
            if (!rodando) return

            videosAssistidos++
            deslizarHumano()

            if (videosAssistidos >= metaParaPausa) {
                videosAssistidos = 0
                metaParaPausa = Random.nextInt(10, 21) // próximo ciclo entre 10 e 20 vídeos
                botaoParar?.text = "PAUSA 1m"
                handler.postDelayed({
                    if (rodando) {
                        botaoParar?.text = "PARAR"
                        agendarProximo()
                    }
                }, 60_000L) // pausa de 1 minuto
            } else {
                agendarProximo()
            }
        }
    }

    override fun onServiceConnected() {
        instancia = this
    }

    fun comecar(min: Int, max: Int) {
        parar()
        minSeg = min
        maxSeg = max
        videosAssistidos = 0
        metaParaPausa = Random.nextInt(10, 21)
        rodando = true
        mostrarBotaoArrastavel()
        agendarProximo()
    }

    fun parar() {
        rodando = false
        handler.removeCallbacksAndMessages(null)
        botaoParar?.let {
            try {
                getSystemService(WindowManager::class.java).removeView(it)
            } catch (_: Exception) {}
        }
        botaoParar = null
    }

    private fun agendarProximo() {
        if (!rodando) return
        val esperaMs = Random.nextLong(minSeg * 1000L, (maxSeg * 1000L) + 1L)
        handler.postDelayed(tarefaRolar, esperaMs)
    }

    private fun deslizarHumano() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return
        val m = resources.displayMetrics
        val w = m.widthPixels.toFloat()
        val h = m.heightPixels.toFloat()

        // Variação natural de posição horizontal e vertical
        val xInicio = w * Random.nextDouble(0.35, 0.65).toFloat()
        val xMeio = xInicio + w * Random.nextDouble(-0.08, 0.08).toFloat()
        val xFim = xInicio + w * Random.nextDouble(-0.06, 0.06).toFloat()

        val yInicio = h * Random.nextDouble(0.70, 0.82).toFloat()
        val yFim = h * Random.nextDouble(0.18, 0.30).toFloat()
        val duracao = Random.nextLong(250L, 480L)

        val caminho = Path().apply {
            moveTo(xInicio, yInicio)
            quadTo(xMeio, (yInicio + yFim) / 2f, xFim, yFim)
        }

        val gesto = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(caminho, 0, duracao))
            .build()
        dispatchGesture(gesto, null, null)
    }

    private fun tocarPonto(x: Float, y: Float) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return
        val caminho = Path().apply { moveTo(x, y) }
        val gesto = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(caminho, 0, Random.nextLong(50L, 110L)))
            .build()
        dispatchGesture(gesto, null, null)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun mostrarBotaoArrastavel() {
        val wm = getSystemService(WindowManager::class.java)
        val dp = resources.displayMetrics.density

        val fundo = GradientDrawable().apply {
            setColor(Color.parseColor("#DC2626"))
            cornerRadius = 24 * dp
            setStroke((1.5f * dp).toInt(), Color.parseColor("#FCA5A5"))
        }

        val botao = TextView(this).apply {
            text = "PARAR"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            alpha = 0.85f
            background = fundo
            setPadding((16 * dp).toInt(), (10 * dp).toInt(), (16 * dp).toInt(), (10 * dp).toInt())
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (16 * dp).toInt()
            y = (140 * dp).toInt()
        }

        var inicialX = 0
        var inicialY = 0
        var toqueX = 0f
        var toqueY = 0f
        var moveu = false

        botao.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    inicialX = params.x
                    inicialY = params.y
                    toqueX = event.rawX
                    toqueY = event.rawY
                    moveu = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - toqueX).toInt()
                    val dy = (event.rawY - toqueY).toInt()
                    if (abs(dx) > 10 || abs(dy) > 10) moveu = true
                    params.x = inicialX + dx
                    params.y = inicialY + dy
                    wm.updateViewLayout(botao, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moveu) parar()
                    true
                }
                else -> false
            }
        }

        wm.addView(botao, params)
        botaoParar = botao
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!rodando) return
        val agora = System.currentTimeMillis()
        if (agora - ultimoSkipAd < 2500L) return

        val raiz = rootInActiveWindow ?: return
        if (procurarEPularAnuncio(raiz)) {
            ultimoSkipAd = agora
        }
    }

    private fun procurarEPularAnuncio(no: AccessibilityNodeInfo?): Boolean {
        if (no == null) return false

        val texto = (no.text?.toString() ?: "").trim().lowercase()
        val desc = (no.contentDescription?.toString() ?: "").trim().lowercase()

        val termosSkip = listOf("pular", "skip", "pular anúncio", "pular anuncio", "skip ad", "fechar anúncio", "close ad")
        val ehBotaoSkip = termosSkip.any { termo ->
            texto == termo || desc == termo || texto.startsWith("pular ") || texto.startsWith("skip ")
        }

        if (ehBotaoSkip) {
            if (no.isClickable && no.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                return true
            }
            val area = Rect()
            no.getBoundsInScreen(area)
            if (!area.isEmpty) {
                tocarPonto(area.exactCenterX(), area.exactCenterY())
                return true
            }
        }

        for (i in 0 until no.childCount) {
            if (procurarEPularAnuncio(no.getChild(i))) return true
        }
        return false
    }

    override fun onInterrupt() {}

    override fun onUnbind(intent: Intent?): Boolean {
        parar()
        instancia = null
        return super.onUnbind(intent)
    }
}
