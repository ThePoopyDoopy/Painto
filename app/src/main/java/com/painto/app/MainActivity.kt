package com.painto.app

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var paintView: PaintoCanvasView
    private lateinit var sizeLabel: TextView
    private val openRequest = 1001
    private val saveRequest = 1002

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(23, 32, 51)
        window.navigationBarColor = Color.rgb(23, 32, 51)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(238, 241, 246))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setBackgroundColor(Color.rgb(23, 32, 51))
        }
        val brand = TextView(this).apply {
            text = "Painto"
            textSize = 22f
            setTextColor(Color.WHITE)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        header.addView(brand, LinearLayout.LayoutParams(0, dp(48), 1f))
        header.addView(actionButton("Open") { chooseImage() })
        header.addView(actionButton("Save PNG") { saveImage() })
        root.addView(header)

        val tools = horizontalBar(root)
        tools.addView(toolButton("Pencil") { paintView.tool = PaintoCanvasView.Tool.PENCIL })
        tools.addView(toolButton("Eraser") { paintView.tool = PaintoCanvasView.Tool.ERASER })
        tools.addView(toolButton("Line") { paintView.tool = PaintoCanvasView.Tool.LINE })
        tools.addView(toolButton("Rectangle") { paintView.tool = PaintoCanvasView.Tool.RECT })
        tools.addView(toolButton("Oval") { paintView.tool = PaintoCanvasView.Tool.OVAL })
        tools.addView(toolButton("Undo") { paintView.undo() })
        tools.addView(toolButton("Redo") { paintView.redo() })

        val colors = horizontalBar(root)
        listOf(Color.BLACK, Color.WHITE, Color.RED, Color.rgb(255, 145, 0), Color.YELLOW,
            Color.GREEN, Color.CYAN, Color.BLUE, Color.MAGENTA).forEach { color ->
            val swatch = Button(this).apply {
                text = "●"
                textSize = 20f
                setTextColor(color)
                setBackgroundColor(Color.rgb(225, 229, 236))
                setOnClickListener { paintView.brushColor = color }
                contentDescription = "Select color"
            }
            colors.addView(swatch, LinearLayout.LayoutParams(dp(48), dp(48)).apply { setMargins(dp(3), 0, dp(3), 0) })
        }

        val brushRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), 0, dp(12), 0)
        }
        brushRow.addView(TextView(this).apply { text = "Brush size"; setTextColor(Color.DKGRAY) })
        val brush = SeekBar(this).apply {
            max = 99
            progress = 9
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    paintView.brushSize = (progress + 1).toFloat()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        brushRow.addView(brush, LinearLayout.LayoutParams(0, dp(44), 1f))
        root.addView(brushRow)

        paintView = PaintoCanvasView(this)
        paintView.setBackgroundColor(Color.WHITE)
        root.addView(paintView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        sizeLabel = TextView(this).apply {
            text = "New canvas · 1600 × 1200 px"
            textSize = 12f
            setTextColor(Color.DKGRAY)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setBackgroundColor(Color.rgb(225, 229, 236))
        }
        root.addView(sizeLabel)
        setContentView(root)
        paintView.onDocumentChanged = { width, height -> sizeLabel.text = "${width} × ${height} px" }
    }

    private fun horizontalBar(parent: LinearLayout): LinearLayout {
        val scroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(6), dp(5), dp(6), dp(5))
            setBackgroundColor(Color.rgb(225, 229, 236))
        }
        scroll.addView(row)
        parent.addView(scroll)
        return row
    }

    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 12f
        setOnClickListener { action() }
    }

    private fun toolButton(label: String, action: () -> Unit) = actionButton(label, action)

    private fun chooseImage() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
        }
        startActivityForResult(intent, openRequest)
    }

    private fun saveImage() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/png"
            putExtra(Intent.EXTRA_TITLE, "Painto-artwork.png")
        }
        startActivityForResult(intent, saveRequest)
    }

    @Deprecated("Uses the document picker result API for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || data?.data == null) return
        val uri = data.data!!
        try {
            when (requestCode) {
                openRequest -> {
                    contentResolver.openInputStream(uri).use { stream ->
                        val bitmap = BitmapFactory.decodeStream(stream)
                            ?: throw IllegalArgumentException("This image could not be decoded.")
                        paintView.loadBitmap(bitmap)
                    }
                    Toast.makeText(this, "Image opened at its original pixel dimensions", Toast.LENGTH_SHORT).show()
                }
                saveRequest -> {
                    contentResolver.openOutputStream(uri).use { stream ->
                        if (stream == null) throw IllegalStateException("Could not open the destination.")
                        paintView.exportBitmap().compress(Bitmap.CompressFormat.PNG, 100, stream)
                    }
                    Toast.makeText(this, "PNG saved", Toast.LENGTH_SHORT).show()
                }
            }
        } catch (error: Exception) {
            Toast.makeText(this, error.message ?: "File operation failed", Toast.LENGTH_LONG).show()
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
