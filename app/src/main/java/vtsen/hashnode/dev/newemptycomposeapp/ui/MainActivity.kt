package vtsen.hashnode.dev.newemptycomposeapp

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.app.Activity
import android.content.Intent
import android.graphics.Path
import android.graphics.PixelFormat
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Button
import android.widget.FrameLayout
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val botao = Button(this).apply {
            text = "INICIAR"
            textSize = 20f
            setOnClickListener { iniciar() }
        }

        val tela = FrameLayout(this).apply {
            fitsSystemWindows = true
            addView(botao, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            ).apply { setMargins(48, 48, 48, 96) })
        }
        setContentView(tela)
    }

    private fun iniciar() {
        val servico = ScrollService.instancia
        if (servico == null) {
            Toast.makeText(this, "Ative o Auto Scroll em Acessibilidade", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        } else {
            servico.comecar()
            moveTaskToBack(true)
        }
    }
}

class ScrollService : AccessibilityService() {

    companion object {
        var instancia: ScrollService? = null
        private const val INTERVALO = 10_000L // 10 segundos
    }

    private val handler = Handler(Looper.getMainLooper())
    private var botaoParar: Button? = null

    private val rolar = object : Runnable {
        override fun run() {
            deslizar()
            handler.postDelayed(this, INTERVALO)
        }
    }

    override fun onServiceConnected() {
        instancia = this
    }

    fun comecar() {
        parar()
        mostrarBotaoParar()
        handler.postDelayed(rolar, INTERVALO)
    }

    fun parar() {
        handler.removeCallbacks(rolar)
        botaoParar?.let { getSystemService(WindowManager::class.java).removeView(it) }
        botaoParar = null
    }

    private fun deslizar() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val m = resources.displayMetrics
            val x = m.widthPixels / 2f
            val caminho = Path().apply {
                moveTo(x, m.heightPixels * 0.75f)
                lineTo(x, m.heightPixels * 0.25f)
            }
            val gesto = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(caminho, 0, 300))
                .build()
            dispatchGesture(gesto, null, null)
        }
    }

    private fun mostrarBotaoParar() {
        val botao = Button(this).apply {
            text = "PARAR"
            alpha = 0.7f
            setOnClickListener { parar() }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            y = 150
        }
        getSystemService(WindowManager::class.java).addView(botao, params)
        botaoParar = botao
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onUnbind(intent: Intent?): Boolean {
        parar()
        instancia = null
        return super.onUnbind(intent)
    }
}
