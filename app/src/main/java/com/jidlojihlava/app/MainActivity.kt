package com.jidlojihlava.app

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.*
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.sunmi.peripheral.printer.*

class MainActivity : AppCompatActivity() {

    lateinit var webView: WebView
    var printer: SunmiPrinterService? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = FrameLayout(this)
        webView = WebView(this)

        webView.settings.javaScriptEnabled = true
        webView.webViewClient = WebViewClient()

        webView.loadUrl("https://www.jidlo-jihlava.cz")

        val button = Button(this)
        button.text = "TISK"
        button.setOnClickListener {
            extractAndPrint()
        }

        layout.addView(webView)
        layout.addView(button)

        setContentView(layout)

        InnerPrinterManager.getInstance().bindService(this) {
            printer = it
        }
    }

    fun extractAndPrint() {
        val js = """
            (function() {
              let text = document.body.innerText;

              let id = text.match(/#\d+/)?.[0] || "";
              let phone = text.match(/\d{3}\s?\d{3}\s?\d{3}/)?.[0] || "";

              let items = [];
              document.querySelectorAll("div").forEach(el => {
                let t = el.innerText;
                if (t.match(/^\d+\s/) && t.includes("Kč") && t.length < 100) {
                  items.push(t.trim());
                }
                if (t.includes("Navíc")) {
                  items.push("  + " + t.replace("Navíc:", "").trim());
                }
              });

              let total = text.match(/Celková cena\s+([\d\s,]+ Kč)/)?.[1] || "";
              let payment = text.includes("Hotově") ? "HOTOVĚ" : "KARTOU";

              return JSON.stringify({
                id, phone, items, total, payment
              });
            })();
        """

        webView.evaluateJavascript(js) {
            printReceipt(it)
        }
    }

    fun printReceipt(data: String) {
        val clean = data.replace("\\", "").replace("\"{", "{").replace("}\"", "}")

        val receipt = """
JÍDLO JIHLAVA
----------------------
$clean
----------------------
        """.trimIndent()

        printer?.printText(receipt, null)
    }
}
