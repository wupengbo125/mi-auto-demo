package com.demo.miauto

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var statusView: TextView
    private lateinit var targetBtn: Button
    private lateinit var testInput: EditText
    private lateinit var testScrollView: ScrollView
    private lateinit var logView: TextView
    private var clickCount = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "自动操作测试"

        val rootScroll = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(24))
        }
        rootScroll.addView(root)
        setContentView(rootScroll)

        // 1. Status & permission buttons
        statusView = TextView(this).apply {
            textSize = 16f
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setBackgroundColor(Color.parseColor("#F3F4F6"))
        }
        root.addView(statusView, matchWrap(bottom = dp(10)))

        val permRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        permRow.addView(
            Button(this).apply {
                text = "1. 应用信息(受限设置)"
                textSize = 13f
                setOnClickListener { openAppSettings() }
            },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(6)
            }
        )
        permRow.addView(
            Button(this).apply {
                text = "2. 开启无障碍"
                textSize = 13f
                setOnClickListener {
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }
            },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        root.addView(permRow, matchWrap(bottom = dp(14)))

        // 2. Built-in test playground
        root.addView(sectionLabel("内置测试区（观察自动操作效果）"), matchWrap(bottom = dp(6)))

        targetBtn = Button(this).apply {
            text = "测试靶点按钮（已被点 0 次）"
            setOnClickListener {
                clickCount++
                text = "测试靶点按钮（已被点 $clickCount 次）"
                appendLog("靶点按钮收到点击 #$clickCount")
            }
        }
        root.addView(targetBtn, matchWrap(bottom = dp(8)))

        testInput = EditText(this).apply {
            hint = "这里会由无障碍服务自动输入文字"
            setSingleLine(true)
        }
        root.addView(testInput, matchWrap(bottom = dp(8)))

        testScrollView = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#EEF2FF"))
            setPadding(dp(10), dp(6), dp(10), dp(6))
        }
        val listContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        for (i in 1..20) {
            listContainer.addView(
                TextView(this).apply {
                    text = "滑动测试行 #$i —— 观察这里上下滚动"
                    textSize = 14f
                    setPadding(dp(4), dp(8), dp(4), dp(8))
                }
            )
        }
        testScrollView.addView(listContainer)
        root.addView(
            testScrollView,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(130)).apply {
                bottomMargin = dp(14)
            }
        )

        // 3. Action buttons
        root.addView(sectionLabel("触发自动动作"), matchWrap(bottom = dp(6)))

        val actionRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actionRow.addView(
            Button(this).apply {
                text = "测试点击"
                setOnClickListener { runTapTest() }
            },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(4)
            }
        )
        actionRow.addView(
            Button(this).apply {
                text = "测试滑动"
                setOnClickListener { runSwipeTest() }
            },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(4)
            }
        )
        actionRow.addView(
            Button(this).apply {
                text = "测试输入"
                setOnClickListener { runInputTest() }
            },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        root.addView(actionRow, matchWrap(bottom = dp(8)))

        root.addView(
            Button(this).apply {
                text = "一键全套演示（点击 → 上下滑 → 输入）"
                setOnClickListener { runFullDemoInApp() }
            },
            matchWrap(bottom = dp(8))
        )

        root.addView(
            Button(this).apply {
                text = "3秒后在任意界面执行（可切到桌面/其他App测）"
                setOnClickListener { runCrossAppDemo() }
            },
            matchWrap(bottom = dp(14))
        )

        // 4. Logs
        root.addView(sectionLabel("执行日志"), matchWrap(bottom = dp(4)))
        logView = TextView(this).apply {
            textSize = 12f
            setBackgroundColor(Color.parseColor("#111827"))
            setTextColor(Color.parseColor("#E5E7EB"))
            setPadding(dp(10), dp(10), dp(10), dp(10))
            text = "等待测试..."
            gravity = Gravity.TOP
        }
        root.addView(logView, matchWrap())
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun refreshStatus() {
        val running = DemoAccessibilityService.isRunning
        statusView.text = if (running) {
            "无障碍服务：已开启 ✓"
        } else {
            "无障碍服务：未开启（请先点下方按钮授权）"
        }
        statusView.setTextColor(
            if (running) Color.parseColor("#059669") else Color.parseColor("#DC2626")
        )
    }

    private fun requireService(): DemoAccessibilityService? {
        val service = DemoAccessibilityService.instance
        if (service == null) {
            Toast.makeText(this, "请先开启无障碍服务", Toast.LENGTH_SHORT).show()
            appendLog("失败：无障碍服务未开启")
        }
        return service
    }

    private fun runTapTest() {
        val service = requireService() ?: return
        val (cx, cy) = viewCenterOnScreen(targetBtn)
        appendLog("执行点击 (${cx.toInt()}, ${cy.toInt()})")
        service.tap(cx, cy) { ok ->
            appendLog(if (ok) "✓ 点击手势完成" else "✗ 点击手势被取消")
        }
    }

    private fun runSwipeTest() {
        val service = requireService() ?: return
        val loc = IntArray(2)
        testScrollView.getLocationOnScreen(loc)
        val cx = loc[0] + testScrollView.width / 2f
        val topY = loc[1] + testScrollView.height * 0.25f
        val bottomY = loc[1] + testScrollView.height * 0.80f

        appendLog("向上滑动列表...")
        service.swipe(cx, bottomY, cx, topY, 350L) { ok1 ->
            appendLog(if (ok1) "✓ 向上滑动完成" else "✗ 向上滑动失败")
            handler.postDelayed({
                appendLog("向下滑动列表...")
                service.swipe(cx, topY, cx, bottomY, 350L) { ok2 ->
                    appendLog(if (ok2) "✓ 向下滑动完成" else "✗ 向下滑动失败")
                }
            }, 600L)
        }
    }

    private fun runInputTest() {
        val service = requireService() ?: return
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        val content = "自动输入测试 $time"
        appendLog("尝试向输入框写入：$content")
        service.inputText(content) { ok ->
            appendLog(if (ok) "✓ 输入文字成功" else "✗ 未找到输入框或写入失败")
        }
    }

    private fun runFullDemoInApp() {
        if (requireService() == null) return
        appendLog("=== 开始本页全套演示 ===")
        runTapTest()
        handler.postDelayed({ runTapTest() }, 500L)
        handler.postDelayed({ runSwipeTest() }, 1000L)
        handler.postDelayed({ runInputTest() }, 2500L)
    }

    private fun runCrossAppDemo() {
        val service = requireService() ?: return
        val metrics = resources.displayMetrics
        val cx = metrics.widthPixels * 0.5f
        val midY = metrics.heightPixels * 0.5f
        val bottomY = metrics.heightPixels * 0.72f
        val topY = metrics.heightPixels * 0.28f

        Toast.makeText(this, "3秒后自动操作，现在可以切到桌面或备忘录", Toast.LENGTH_LONG).show()
        appendLog("=== 3秒后跨App演示：滑动 + 点击 + 尝试输入 ===")

        handler.postDelayed({
            service.swipe(cx, bottomY, cx, topY, 400L) { ok ->
                appendLog(if (ok) "跨App：✓ 屏幕向上滑完成" else "跨App：✗ 滑动失败")
            }
        }, 3000L)

        handler.postDelayed({
            service.tap(cx, midY) { ok ->
                appendLog(if (ok) "跨App：✓ 点击屏幕中心完成" else "跨App：✗ 点击失败")
            }
        }, 4000L)

        handler.postDelayed({
            service.inputText("来自自动测试的文字") { ok ->
                appendLog(if (ok) "跨App：✓ 当前界面输入成功" else "跨App：当前界面无输入框（跳过）")
            }
        }, 4800L)
    }

    private fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        startActivity(intent)
    }

    private fun viewCenterOnScreen(view: View): Pair<Float, Float> {
        val loc = IntArray(2)
        view.getLocationOnScreen(loc)
        return (loc[0] + view.width / 2f) to (loc[1] + view.height / 2f)
    }

    private fun sectionLabel(text: String) = TextView(this).apply {
        this.text = text
        textSize = 14f
        setTextColor(Color.parseColor("#374151"))
    }

    private fun appendLog(msg: String) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        val line = "[$time] $msg"
        val current = logView.text.toString()
        logView.text = if (current == "等待测试...") line else "$line\n$current"
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun matchWrap(bottom: Int = 0) =
        LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = bottom }
}
