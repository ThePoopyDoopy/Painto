package com.painto.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.min

/** A full-resolution document bitmap with a fit-to-view display transform. */
class PaintoCanvasView(context: Context) : View(context) {
    enum class Tool { PENCIL, ERASER, LINE, RECT, OVAL }
    private data class Operation(
        val tool: Tool, val path: Path, val startX: Float, val startY: Float,
        val endX: Float, val endY: Float, val color: Int, val width: Float
    )

    var tool = Tool.PENCIL
    var brushColor = Color.BLACK
    var brushSize = 10f
    var onDocumentChanged: ((Int, Int) -> Unit)? = null

    private var document = Bitmap.createBitmap(1600, 1200, Bitmap.Config.ARGB_8888)
    private val operations = mutableListOf<Operation>()
    private val undone = mutableListOf<Operation>()
    private var activePath: Path? = null
    private var startX = 0f
    private var startY = 0f
    private var currentX = 0f
    private var currentY = 0f
    private var scale = 1f
    private var offsetX = 0f
    private var offsetY = 0f

    init { document.eraseColor(Color.TRANSPARENT); isFocusable = true }

    fun loadBitmap(bitmap: Bitmap) {
        // Keep the decoded bitmap at its native dimensions; no sampling or resizing occurs here.
        document = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        operations.clear(); undone.clear(); activePath = null
        onDocumentChanged?.invoke(document.width, document.height)
        invalidate()
    }

    fun exportBitmap(): Bitmap = renderDocument()

    fun undo() {
        if (operations.isNotEmpty()) { undone.add(operations.removeAt(operations.lastIndex)); invalidate() }
    }
    fun redo() {
        if (undone.isNotEmpty()) { operations.add(undone.removeAt(undone.lastIndex)); invalidate() }
    }

    private fun renderDocument(): Bitmap {
        val result = document.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(result)
        operations.forEach { drawOperation(canvas, it) }
        return result
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val availableW = width.toFloat().coerceAtLeast(1f)
        val availableH = height.toFloat().coerceAtLeast(1f)
        scale = min(availableW / document.width, availableH / document.height)
        offsetX = (availableW - document.width * scale) / 2f
        offsetY = (availableH - document.height * scale) / 2f
        canvas.drawColor(Color.rgb(210, 215, 224))
        canvas.save()
        canvas.translate(offsetX, offsetY)
        canvas.scale(scale, scale)
        canvas.drawBitmap(document, 0f, 0f, null)
        operations.forEach { drawOperation(canvas, it) }
        activePath?.let { path ->
            val preview = Operation(tool, path, startX, startY, currentX, currentY, brushColor, brushSize)
            drawOperation(canvas, preview)
        }
        canvas.restore()
    }

    private fun drawOperation(canvas: Canvas, op: Operation) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = op.color
            strokeWidth = op.width
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            if (op.tool == Tool.ERASER) xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
        }
        when (op.tool) {
            Tool.PENCIL, Tool.ERASER -> canvas.drawPath(op.path, paint)
            Tool.LINE -> canvas.drawLine(op.startX, op.startY, op.endX, op.endY, paint)
            Tool.RECT -> canvas.drawRect(RectF(op.startX, op.startY, op.endX, op.endY), paint)
            Tool.OVAL -> canvas.drawOval(RectF(op.startX, op.startY, op.endX, op.endY), paint)
        }
    }

    private fun documentPoint(x: Float, y: Float): Pair<Float, Float> =
        ((x - offsetX) / scale).coerceIn(0f, document.width.toFloat()) to
            ((y - offsetY) / scale).coerceIn(0f, document.height.toFloat())

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val (x, y) = documentPoint(event.x, event.y)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                startX = x; startY = y; currentX = x; currentY = y
                activePath = Path().apply { moveTo(x, y) }
                invalidate(); return true
            }
            MotionEvent.ACTION_MOVE -> {
                currentX = x; currentY = y
                if (tool == Tool.PENCIL || tool == Tool.ERASER) activePath?.lineTo(x, y)
                invalidate(); return true
            }
            MotionEvent.ACTION_UP -> {
                currentX = x; currentY = y
                val path = activePath ?: Path()
                if (tool == Tool.PENCIL || tool == Tool.ERASER) path.lineTo(x, y)
                operations.add(Operation(tool, Path(path), startX, startY, x, y, brushColor, brushSize))
                undone.clear(); activePath = null
                performClick(); invalidate(); return true
            }
            MotionEvent.ACTION_CANCEL -> { activePath = null; invalidate(); return true }
        }
        return true
    }

    override fun performClick(): Boolean { super.performClick(); return true }
}
